package star;
import java.io.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.nio.file.*;
import java.security.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import org.json.*;
import static java.nio.charset.StandardCharsets.UTF_8;

/** Same profile database on a standalone Android phone and on the Windows host. */
final class Profiles {
    static final List<String> VERSIONS=Arrays.asList("26.4.1","26.3","26.2","26.1","1.21.11","1.21.8","1.21.5","1.21.4","1.21.1","1.20.6","1.20.4","1.20.1","1.19.4","1.19.2","1.18.2","1.17.1","1.16.5","1.16.1","1.14.4","1.12.2");
    private static final SecureRandom rng=new SecureRandom();
    private static final int ROUNDS=600000;
    private final Path file;
    private final Map<String,Long> limits=new LinkedHashMap<>();
    private JSONObject users;

    Profiles(Path folder) throws Exception {
        file=Files.createDirectories(folder).resolve("profiles.json");
        users=Files.exists(file)?new JSONObject(new String(Files.readAllBytes(file),UTF_8)):new JSONObject();
    }
    static String hex(byte[] b){
        StringBuilder s=new StringBuilder();
        for(byte v:b)s.append(Integer.toHexString(256+(v&255)).substring(1));
        return s.toString();
    }
    static String random(int n){
        byte[] b=new byte[n]; rng.nextBytes(b); return hex(b);
    }
    static String digest(byte[] a)throws Exception {
        return hex(MessageDigest.getInstance("SHA-256").digest(a));
    }
    static String key(String pass,String salt) throws Exception {
        PBEKeySpec p=new PBEKeySpec(pass.toCharArray(),salt.getBytes(UTF_8),ROUNDS,256);
        try{return hex(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(p).getEncoded());}
        finally{p.clearPassword();}
    }
    static void ensure(boolean ok,String msg){if(!ok) throw new IllegalArgumentException(msg);}
    static JSONObject error(String message)throws JSONException {return new JSONObject().put("error",message);}

    static byte[] skinData(String text){
        ensure(text.length()<=30000,"Слишком большой скин.");
        byte[] png=Base64.getDecoder().decode(text);
        ensure(png.length>32&&hex(Arrays.copyOf(png,24)).equals("89504e470d0a1a0a0000000d494844520000004000000040"),"Ожидается PNG 64×64.");
        return png;
    }
    static JSONObject settings(JSONObject src)throws Exception {
        String v=src.optString("version","");
        ensure(VERSIONS.contains(v),"Выбери версию из списка.");
        JSONObject out=new JSONObject().put("version",v);
        JSONArray p=src.getJSONArray("buttons");
        ensure(p.length()==13,"Нужна полная раскладка.");
        for(int i=0;i<p.length();i++){
            JSONArray pair=p.getJSONArray(i);
            ensure(pair.length()==2,"Проверь координаты.");
            for(int j=0;j<2;j++){
                int coord=pair.getInt(j);
                ensure(coord>=0&&coord<=10000,"Кнопка вне экрана.");
                pair.put(j,coord);
            }
        }
        if(src.has("skin")){
            String image=src.getString("skin");
            skinData(image);
            out.put("skin",image).put("slim",src.optBoolean("slim",false));
        }
        int size=src.getInt("size");
        ensure(size>=9&&size<=18,"Недопустимый размер кнопки.");
        return out.put("buttons",p).put("size",size);
    }

    private void save(String id,JSONObject user)throws Exception {
        JSONObject next=new JSONObject(users.toString()).put(id,user);
        Path tmp=Files.createTempFile(file.getParent(),"account-",".tmp");
        try{
            Files.write(tmp,next.toString().getBytes(UTF_8));
            Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            users=next;
        }finally{Files.deleteIfExists(tmp);}
    }

    synchronized JSONObject call(JSONObject req,String client,boolean local)throws Exception {
        String action=req.getString("action");
        String name=req.optString("name","").trim();
        String id=name.toLowerCase(Locale.ROOT);
        long now=System.currentTimeMillis();
        boolean create=action.equals("register");
        boolean login=create||action.equals("login");
        String token=req.optString("token","");
        if(login){
            ensure(local||!create,"Создай общий профиль на ПК.");
            ensure(name.matches("[a-zA-Zа-яА-ЯёЁ0-9_]{3,20}"),"Ник должен содержать 3–20 букв, цифр или знаков _.");
            ensure(limits.getOrDefault(client,0L)<=now,"Подожди несколько секунд перед следующей попыткой.");
            if(limits.size()>=256)limits.remove(limits.keySet().iterator().next());
            limits.put(client,now+1200);
            String pass=req.optString("password","");
            ensure(pass.length()>=8 && pass.length()<=128 && !pass.trim().isEmpty(),"Длина пароля от 8 до 128 символов.");
            if(create){
                ensure(!users.has(id),"Этот ник уже занят.");
                String salt=random(16);
                JSONObject account=new JSONObject().put("name",name).put("salt",salt).put("key",key(pass,salt))
                    .put("sessions",new JSONObject()).put("revision",1).put("prefs",settings(req.getJSONObject("prefs")));
                return signIn(id,account,local,now);
            }
            JSONObject user=users.optJSONObject(id);
            String test=key(pass,user==null?random(16):user.getString("salt"));
            ensure(user!=null && MessageDigest.isEqual(test.getBytes(UTF_8),user.getString("key").getBytes(UTF_8)),"Неверный ник или пароль.");
            return signIn(id,new JSONObject(user.toString()),local,now);
        }
        String k=digest(token.getBytes(UTF_8));
        if(!users.has(id)||token.length()!=64)return error("SESSION");
        JSONObject user=new JSONObject(users.getJSONObject(id).toString());
        JSONObject sessions=user.getJSONObject("sessions");
        JSONObject session=sessions.optJSONObject(k);
        if(session==null||session.getLong("expires")<now||session.getBoolean("local")!=local)return error("SESSION");
        if("logout".equals(action)){
            sessions.remove(k); save(id,user); return new JSONObject();
        }
        if("save".equals(action)){
            if(user.getLong("revision")!=req.optLong("revision",-1)) return response(user,now).put("conflict",true);
            user.put("prefs",settings(req.getJSONObject("prefs"))).put("revision",user.getLong("revision")+1);
            save(id,user);
        }else ensure("load".equals(action),"Неизвестный запрос.");
        return response(user,now);
    }
    private JSONObject signIn(String id,JSONObject user,boolean local,long now)throws Exception{
        String token=random(32);
        JSONObject s=user.getJSONObject("sessions");
        List<String> old=new ArrayList<>();
        long oldest=Long.MAX_VALUE; String first="";
        for(Iterator<String> it=s.keys();it.hasNext();){
            String key=it.next(); long exp=s.getJSONObject(key).getLong("expires");
            if(exp<=now)old.add(key);
            else if(exp<oldest){oldest=exp;first=key;}
        }
        for(String k:old)s.remove(k);
        if(s.length()>=16)s.remove(first);
        s.put(digest(token.getBytes(UTF_8)),new JSONObject().put("local",local).put("expires",now+TimeUnit.DAYS.toMillis(30)));
        save(id,user);
        return response(user,now).put("token",token);
    }
    private JSONObject response(JSONObject user,long now)throws Exception{
        JSONObject s=user.getJSONObject("sessions");
        int n=0;
        for(Iterator<String> it=s.keys();it.hasNext();)if(s.getJSONObject(it.next()).getLong("expires")>now)n++;
        return new JSONObject().put("name",user.getString("name")).put("prefs",user.getJSONObject("prefs"))
                .put("revision",user.getLong("revision")).put("sessions",n);
    }
}
