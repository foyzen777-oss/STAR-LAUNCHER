package star;
import com.sun.net.httpserver.*;

import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;
import javax.net.ssl.*;
import javax.swing.JOptionPane;
import org.json.*;
import static java.nio.charset.StandardCharsets.UTF_8;

public final class Desktop {
    static final int PORT=Integer.getInteger("star.port",39741);
    static final int SYNC=39742;
    static final String ORIGIN="http://127.0.0.1:"+PORT;
    static final Path HOME=Path.of(System.getProperty("star.home",System.getenv("LOCALAPPDATA")+"/StarLauncher"));
    static final Map<String,String> ASSETS=Map.of("index.html","text/html; charset=utf-8","style.css","text/css","app.js","text/javascript","studio.js","text/javascript","sky.png","image/png","icon.png","image/png");
    static final ExecutorService pool=Executors.newFixedThreadPool(8);
    static volatile long last=System.currentTimeMillis();
    static Profiles profiles;
    static HttpsServer remote;
    static JSONObject sharing=new JSONObject();
    static List<String> addresses()throws Exception{
        List<String> list=new ArrayList<>();
        for(NetworkInterface ni:Collections.list(NetworkInterface.getNetworkInterfaces())){
            if(!ni.isUp()||ni.isLoopback())continue;
            for(InetAddress ip:Collections.list(ni.getInetAddresses()))
                if(ip instanceof Inet4Address && ip.isSiteLocalAddress())list.add(ip.getHostAddress());
        }
        list.sort(Comparator.comparing(s->!s.startsWith("192.168.")));
        if(Boolean.getBoolean("star.test"))list.add(0,"127.0.0.1");
        return list;
    }
    static synchronized JSONObject share(String host)throws Exception{
        if(remote!=null){remote.stop(0);remote=null;sharing=new JSONObject();}
        if(!host.isEmpty()){
            Profiles.ensure(addresses().contains(host),"Подключи ПК к домашней сети.");
            Path ks=HOME.resolve("star.p12"),secret=HOME.resolve("local.key");
            if(!Files.exists(secret))Files.writeString(secret,Profiles.random(24),StandardOpenOption.CREATE_NEW);
            char[] password=Files.readString(secret).trim().toCharArray();
            if(!Files.exists(ks)){
                Path tool=Path.of(System.getProperty("java.home"),"bin","keytool.exe");
                var process=new ProcessBuilder(tool.toString(),"-genkeypair","-noprompt","-alias","star","-dname","CN=STAR LAUNCHER",
                    "-keyalg","EC","-groupname","secp256r1","-validity","3650","-storetype","PKCS12","-keystore",ks.toString(),
                    "-storepass:file",secret.toString()).redirectErrorStream(true).start();
                String output=new String(process.getInputStream().readAllBytes(),UTF_8);
                if(process.waitFor()!=0)throw new IOException(output);
            }
            KeyStore store=KeyStore.getInstance(ks.toFile(),password);
            var km=KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            km.init(store,password);
            SSLContext ctx=SSLContext.getInstance("TLS");
            ctx.init(km.getKeyManagers(),null,null);
            String pin=Profiles.digest(store.getCertificate("star").getEncoded());
            HttpsServer server=HttpsServer.create(new InetSocketAddress(host,SYNC),8);
            server.setHttpsConfigurator(new HttpsConfigurator(ctx));
            server.createContext("/api",x->handle(x,false));
            server.setExecutor(pool);server.start();remote=server;
            sharing=new JSONObject().put("host",host).put("pin",pin.substring(0,20));
        }
        return sharing;
    }
    static synchronized JSONObject info()throws Exception{
        JSONArray ready=new JSONArray();
        for(String v:Profiles.VERSIONS)if(Files.isRegularFile(Game.folder(v).resolve(".installed")))ready.put(v);
        return Microsoft.info().put("platform","windows").put("engine",true)
            .put("working",Game.working).put("status",Game.status)
            .put("addresses",new JSONArray(addresses())).put("share",sharing).put("ready",ready);
    }
    static JSONObject api(JSONObject req,String client,boolean local)throws Exception{
        String action=req.getString("action");
        if(local)switch(action){
            case "info":return info();
            case "heartbeat":return new JSONObject();
            case "share":share(req.getString("host"));return info();
            case "play":case "install":Game.start(req.getString("version"),"play".equals(action));return info();
            case "ms":return Microsoft.begin(req.getString("client"));
            case "msout":Microsoft.out();return info();
            case "msopen":java.awt.Desktop.getDesktop().browse(URI.create("https://www.microsoft.com/link"));return info();
            case "folder":java.awt.Desktop.getDesktop().open(Files.createDirectories(Game.folder(req.getString("version"))).toFile());return info();
        }
        return profiles.call(req,client,local);
    }
    static void respond(HttpExchange x,int status,String type,byte[] b)throws IOException{
        Headers h=x.getResponseHeaders();
        h.set("Content-Type",type);
        h.set("X-Content-Type-Options","nosniff");
        h.set("Cache-Control",type.equals("image/png")?"private, max-age=3600":"no-store");
        h.set("Content-Security-Policy","default-src 'self'; img-src 'self' data: blob:; style-src 'self' 'unsafe-inline'; frame-ancestors 'none'; object-src 'none'; base-uri 'none'");
        x.sendResponseHeaders(status,b.length);x.getResponseBody().write(b);
    }
    static void handle(HttpExchange x,boolean local)throws IOException{
        try(x){
            String path=x.getRequestURI().getPath();
            String origin=x.getRequestHeaders().getFirst("Origin");
            if(local&&!x.getRequestHeaders().getFirst("Host").equals("127.0.0.1:"+PORT) ||
                origin!=null&&(!local||!ORIGIN.equals(origin))){x.sendResponseHeaders(403,-1);return;}
            if(local&&x.getRequestMethod().equals("GET")){
                String file=path.equals("/")?"index.html":path.substring(1);
                if(ASSETS.containsKey(file)){
                    try(var in=Desktop.class.getResourceAsStream("/"+file)){respond(x,200,ASSETS.get(file),in.readAllBytes());}
                    return;
                }
            }
            if(!path.equals("/api")||!"POST".equals(x.getRequestMethod())||!"1".equals(x.getRequestHeaders().getFirst("X-Star"))||
                (local&&!ORIGIN.equals(origin))){x.sendResponseHeaders(403,-1);return;}
            byte[] data=x.getRequestBody().readNBytes(65537);
            if(data.length>65536){x.sendResponseHeaders(413,-1);return;}
            if(local)last=System.currentTimeMillis();
            JSONObject result;
            try{
                result=api(new JSONObject(new String(data,UTF_8)),x.getRemoteAddress().getAddress().getHostAddress(),local);
            }catch(IllegalArgumentException ex){result=Profiles.error(ex.getMessage());}
            catch(Exception e){
                if(local)System.err.println(e.getClass().getName()+": "+e.getMessage());
                result=Profiles.error(local?"Не удалось выполнить действие. Проверь подключение и доступ к папкам.":"Не удалось выполнить запрос.");
            }
            respond(x,200,"application/json; charset=utf-8",result.toString().getBytes(UTF_8));
        }
    }
    static void open()throws Exception{
        if(Boolean.getBoolean("star.test"))return;
        for(String base:List.of(System.getenv("ProgramFiles")+"",System.getenv("ProgramFiles(x86)")+"",System.getenv("LOCALAPPDATA")+"")){
            for(String rel:List.of("Google/Chrome/Application/chrome.exe","Microsoft/Edge/Application/msedge.exe")){
                Path exe=Path.of(base,rel);
                if(Files.isRegularFile(exe)){new ProcessBuilder(exe.toString(),"--app="+ORIGIN+"/","--window-size=1170,830").start();return;}
            }
        }
        java.awt.Desktop.getDesktop().browse(URI.create(ORIGIN+"/"));
    }
    public static void main(String[] args){
        try{
            HttpServer http;
            try{http=HttpServer.create(new InetSocketAddress("127.0.0.1",PORT),12);}
            catch(BindException e){open();return;}
            profiles=new Profiles(HOME);
            http.createContext("/",x->handle(x,true)); http.setExecutor(pool);http.start();
            open();
            if(!Boolean.getBoolean("star.test")){
                while(Game.working||System.currentTimeMillis()-last<180000)Thread.sleep(15000);
                System.exit(0);
            }
        }catch(Exception e){
            if(!Boolean.getBoolean("star.test"))JOptionPane.showMessageDialog(null,e.getMessage(),"STAR LAUNCHER",JOptionPane.ERROR_MESSAGE);
            e.printStackTrace(); System.exit(1);
        }
    }
}
