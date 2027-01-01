package star;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.zip.*;
import java.net.*;
import java.net.http.*;
import java.nio.file.*;
import java.security.*;
import java.time.Duration;
import org.json.*;
import static java.nio.charset.StandardCharsets.UTF_8;

final class Game {
    static final Path BASE=Desktop.HOME.resolve("minecraft");
    static final Path CACHE=Path.of(System.getenv("APPDATA"),".minecraft");
    static final HttpClient HTTP=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(18)).followRedirects(HttpClient.Redirect.NORMAL).build();
    static final ExecutorService pool=Executors.newFixedThreadPool(10,Thread.ofVirtual().factory());
    static volatile boolean working;
    static volatile String status="";
    static volatile Process game;
    static JSONObject catalog()throws Exception{
        try(var in=Game.class.getResourceAsStream("/releases.json")){return new JSONObject(new String(in.readAllBytes(),UTF_8));}
    }
    static Path folder(String v){return BASE.resolve("instances").resolve(Packs.version(v));}
    static Path checkPath(Path root,String item){
        Path path=root.resolve(item).normalize();
        Profiles.ensure(path.startsWith(root)&&!path.equals(root),"Недопустимый путь файла.");
        return path;
    }
    static boolean verified(Path f,String expected)throws Exception{
        if(!Files.isRegularFile(f))return false;
        MessageDigest md=MessageDigest.getInstance(expected.length()==40?"SHA-1":"SHA-256");
        try(var in=new DigestInputStream(Files.newInputStream(f),md)){in.transferTo(OutputStream.nullOutputStream());}
        return Profiles.hex(md.digest()).equalsIgnoreCase(expected);
    }
    static Path get(Path dest,JSONObject data,Path cached)throws Exception{
        String expected=data.has("sha1")?data.getString("sha1"):data.getString("sha256");
        if(verified(dest,expected))return dest;
        URI uri=URI.create(data.getString("url"));
        Profiles.ensure(uri.getScheme().equals("https")&&Set.of("github.com","libraries.minecraft.net","piston-meta.mojang.com",
            "piston-data.mojang.com","resources.download.minecraft.net","launchermeta.mojang.com","launcher.mojang.com").contains(uri.getHost()),"Неизвестный источник файла.");
        Files.createDirectories(dest.getParent());
        Path tmp=Files.createTempFile(dest.getParent(),"star",".part");
        try{
            if(cached!=null&&verified(cached,expected)){
                Files.copy(cached,tmp,StandardCopyOption.REPLACE_EXISTING);
            }else{
                for(int i=1;i<=3;i++){
                    try{
                        var res=HTTP.send(HttpRequest.newBuilder(uri).timeout(Duration.ofMinutes(4)).header("User-Agent","StarLauncher/1.0").build(),
                            HttpResponse.BodyHandlers.ofFile(tmp,StandardOpenOption.WRITE,StandardOpenOption.TRUNCATE_EXISTING));
                        if(res.statusCode()!=200||!verified(tmp,expected))throw new IOException();
                        break;
                    }catch(IOException e){if(i==3)throw new IOException("Не удалось загрузить "+dest.getFileName()+" с "+uri.getHost());Thread.sleep(500L*i);}
                }
            }
            if(!verified(tmp,expected))throw new IOException("Ошибка проверки "+dest.getFileName());
            Files.move(tmp,dest,StandardCopyOption.REPLACE_EXISTING);
        }finally{Files.deleteIfExists(tmp);}
        return dest;
    }
    static Path runtime(int major)throws Exception{
        if(major==16)major=17; // Vanilla 1.17.1 runs on the Java 17 runtime bundled on Android as well.
        if(major==21)return Path.of(System.getProperty("java.home"),"bin","javaw.exe");
        Path own=Desktop.HOME.resolve("java"+major);
        Path local=CACHE.resolve("runtime").resolve(major==25?"java-runtime-epsilon":major==17?"java-runtime-gamma":"jre-legacy").resolve("windows-x64");
        for(var dir:List.of(own,local)){
            Path found=findJava(dir,major);if(found!=null)return found;
        }
        status="Установка Java "+major;
        Path zip=get(Desktop.HOME.resolve("java"+major+".zip"),catalog().getJSONObject("java"+major),null);
        extract(zip,own,false);Files.deleteIfExists(zip);
        return Objects.requireNonNull(findJava(own,major));
    }
    static Path findJava(Path dir,int major)throws Exception{
        if(!Files.isDirectory(dir))return null;
        try(var list=Files.find(dir,5,(p,a)->p.getFileName().toString().equals("release"))){
            for(var release:list.toList()){
                String meta=Files.readString(release);
                Path exe=release.resolveSibling("bin").resolve("javaw.exe");
                if(meta.contains("JAVA_VERSION=\""+(major==8?"1.8.":major+"."))&&Files.isRegularFile(exe))return exe;
            }
        }
        return null;
    }
    static void extract(Path zip,Path dir,boolean dllOnly)throws Exception{
        try(var in=new ZipInputStream(Files.newInputStream(zip))){
            for(ZipEntry e;(e=in.getNextEntry())!=null;){
                if(e.isDirectory()||dllOnly&&!e.getName().endsWith(".dll"))continue;
                Path dest=checkPath(dir,e.getName());Files.createDirectories(dest.getParent());
                Files.copy(in,dest,StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }
    static boolean allowed(JSONObject item){
        JSONArray rules=item.optJSONArray("rules");
        if(rules==null)return true;
        boolean allowed=false;
        for(int i=0;i<rules.length();i++){
            JSONObject rule=rules.getJSONObject(i),os=rule.optJSONObject("os");
            if(rule.has("features"))continue;
            if(os!=null&&(!"windows".equals(os.optString("name","windows"))||
                !Set.of("amd64","x86_64").contains(os.optString("arch","amd64"))||
                (os.has("version")&&!System.getProperty("os.version").matches(os.getString("version")+".*"))))continue;
            allowed="allow".equals(rule.getString("action"));
        }
        return allowed;
    }
    record Part(Path path,JSONObject download,Path cache){}
    static void batch(String label,List<Part> jobs)throws Exception{
        var done=new AtomicInteger();
        status=label+" 0 / "+jobs.size();
        List<Future<?>> work=new ArrayList<>();
        try{
            for(var job:jobs)work.add(pool.submit(()->{
                get(job.path,job.download,job.cache);
                status=label+" "+done.incrementAndGet()+" / "+jobs.size();return null;
            }));
            for(var task:work)task.get();
        }finally{for(var f:work)f.cancel(true);}
    }
    static String replace(String arg,Map<String,String> values){
        for(var pair:values.entrySet())arg=arg.replace("$"+"{"+pair.getKey()+"}",pair.getValue());
        Profiles.ensure(!arg.contains("$"+"{"),"Неизвестный параметр запуска.");
        return arg;
    }
    static void arguments(List<String> cmd,JSONArray array,Map<String,String> values){
        for(Object arg:array){
            if(arg instanceof JSONObject rule){
                if(!allowed(rule))continue;
                arg=rule.get("value");
            }
            if(arg instanceof JSONArray items)arguments(cmd,items,values);
            else cmd.add(replace((String)arg,values));
        }
    }
    static JSONArray gameArgs(JSONObject m){
        if(m.has("arguments"))return m.getJSONObject("arguments").getJSONArray("game");
        return new JSONArray(m.getString("minecraftArguments").split(" "));
    }
    static JSONObject manifest(String version)throws Exception{
        var data=catalog().getJSONObject(Packs.version(version));
        Path file=get(BASE.resolve("versions/"+version+"/"+version+".json"),data,null);
        var meta=new JSONObject(Files.readString(file));
        Profiles.ensure(meta.getString("id").equals(version),"Ошибка каталога версий.");
        return meta;
    }
    static void install(String v,boolean play)throws Exception{
        status="Проверка Minecraft "+v;
        JSONObject m=manifest(v);
        int major=m.getJSONObject("javaVersion").getInt("majorVersion");
        Path java=runtime(major);
        Path dir=Files.createDirectories(folder(v)),assets=BASE.resolve("assets"),libs=BASE.resolve("libraries");
        Path natives=Files.createDirectories(dir.resolve("natives"));
        for(String sub:List.of("java","lwjgl","netty","jna"))Files.createDirectories(natives.resolve(sub));
        List<Part> jobs=new ArrayList<>();
        List<Path> unzip=new ArrayList<>();StringJoiner cp=new StringJoiner(File.pathSeparator);
        for(Object obj:m.getJSONArray("libraries")){
            var lib=(JSONObject)obj;
            if(!allowed(lib))continue;
            String name=lib.getString("name");
            if(name.endsWith("natives-windows-arm64")||name.endsWith("natives-windows-x86"))continue;
            JSONObject downloads=lib.getJSONObject("downloads");
            if(downloads.has("artifact")){
                JSONObject d=downloads.getJSONObject("artifact");
                Path file=checkPath(libs,d.getString("path"));
                jobs.add(new Part(file,d,CACHE.resolve("libraries").resolve(d.getString("path"))));
                cp.add(file.toString());
            }
            if(lib.has("natives")&&lib.getJSONObject("natives").has("windows")){
                String classifier=lib.getJSONObject("natives").getString("windows").replace("$"+"{arch}","64");
                var d=downloads.getJSONObject("classifiers").getJSONObject(classifier);
                Path file=checkPath(libs,d.getString("path"));jobs.add(new Part(file,d,null));unzip.add(file);
            }
        }
        String clientPath="versions/"+v+"/"+v+".jar";
        jobs.add(new Part(BASE.resolve(clientPath),m.getJSONObject("downloads").getJSONObject("client"),CACHE.resolve(clientPath)));
        cp.add(BASE.resolve(clientPath).toString());
        var log=m.getJSONObject("logging").getJSONObject("client");
        var logFile=log.getJSONObject("file");
        Path xml=checkPath(assets.resolve("log_configs"),logFile.getString("id"));
        jobs.add(new Part(xml,logFile,null));
        batch("Игра и библиотеки",jobs);
        for(Path file:unzip)extract(file,natives,true);
        var index=m.getJSONObject("assetIndex");String key=index.getString("id");
        Path list=get(assets.resolve("indexes/"+key+".json"),index,null);
        var objects=new JSONObject(Files.readString(list)).getJSONObject("objects");
        var hashes=new HashSet<String>();jobs.clear();
        for(String item:objects.keySet()){
            String hash=objects.getJSONObject(item).getString("hash");
            if(!hashes.add(hash))continue;
            String p=hash.substring(0,2)+"/"+hash;
            var data=new JSONObject().put("url","https://resources.download.minecraft.net/"+p).put("sha1",hash);
            jobs.add(new Part(assets.resolve("objects/"+p),data,CACHE.resolve("assets/objects/"+p)));
        }
        batch("Ресурсы",jobs);Files.writeString(dir.resolve(".installed"),v);
        if(!play){status="Версия "+v+" установлена";return;}
        var p=Microsoft.current();Profiles.ensure(p!=null,"Выполни вход Microsoft для игры.");
        Map<String,String> args=new HashMap<>();
        args.put("launcher_name","STAR");args.put("launcher_version","1.0");args.put("version_name",v);
        args.put("classpath",cp.toString());args.put("natives_directory",natives.toString());args.put("auth_player_name",p.name());
        args.put("auth_uuid",p.uuid());args.put("auth_access_token",p.token());args.put("clientid",p.client());
        args.put("auth_xuid",p.xuid());args.put("version_type","release");args.put("user_type","msa");
        args.put("game_directory",dir.toString());args.put("assets_root",assets.toString());args.put("assets_index_name",key);
        args.put("path",xml.toString());
        List<String> cmd=new ArrayList<>(List.of(java.toString(),major==8?"-Xmx2G":"-Xmx4G",replace(log.getString("argument"),args)));
        if(m.has("arguments"))arguments(cmd,m.getJSONObject("arguments").getJSONArray("jvm"),args);
        else Collections.addAll(cmd,"-Djava.library.path="+natives,"-cp",cp.toString());
        cmd.add(m.getString("mainClass"));
        arguments(cmd,gameArgs(m),args);
        game=new ProcessBuilder(cmd).directory(dir.toFile()).redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        status="Minecraft "+v+" запущен";
        game.onExit().thenAccept(proc->{if(game==proc)status=proc.exitValue()==0?"Игра закрыта":"Игра закрылась с ошибкой. Открой папку logs.";});
    }
    static synchronized void start(String v,boolean play){
        Packs.version(v);
        Profiles.ensure(!working&&(game==null||!game.isAlive()),"Дождись завершения текущего запуска.");
        Profiles.ensure(!play||Microsoft.current()!=null,"Выполни вход Microsoft для игры.");
        working=true;status="Подготовка "+v;
        Thread.startVirtualThread(()->{
            try{install(v,play);}
            catch(Exception e){
                if(e instanceof ExecutionException&&e.getCause() instanceof Exception inner)e=inner;
                status=e instanceof IllegalArgumentException||e instanceof IOException?"Ошибка. "+e.getMessage():"Не получилось подготовить игру.";
                e.printStackTrace();
            }finally{working=false;}
        });
    }
}
