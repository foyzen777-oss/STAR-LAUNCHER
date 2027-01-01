package star;
import java.net.*;
import java.net.http.*;
import java.time.Duration;
import java.util.UUID;
import org.json.*;
import static java.nio.charset.StandardCharsets.UTF_8;

/** Microsoft device flow. Active Microsoft/Minecraft tokens stay in the local JVM. */
final class Microsoft {
    static final String AUTH="https://login.microsoftonline.com/consumers/oauth2/v2.0/";
    static final HttpClient HTTP=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(14)).build();
    record Player(String name,String uuid,String token,String client,String xuid,long until){}
    private static volatile Player player;
    private static volatile String status="";
    private static volatile boolean pending=false;
    static Player current(){return player!=null&&player.until()>System.currentTimeMillis()?player:null;}
    static JSONObject info(){
        var p=current();
        return new JSONObject().put("user",p==null?"":p.name()).put("authStatus",status).put("pending",pending);
    }
    static JSONObject send(String url,String body,String bearer)throws Exception{
        var builder=HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(25)).header("Accept","application/json");
        if(bearer!=null)builder.header("Authorization","Bearer "+bearer);
        if(body!=null)builder.header("Content-Type",body.startsWith("{")?"application/json":"application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(body));
        var answer=HTTP.send(builder.build(),HttpResponse.BodyHandlers.ofString());
        if(answer.statusCode()/100!=2&&!url.equals(AUTH+"token"))throw new IllegalArgumentException(
            url.contains("minecraft/profile")?"Нет доступного профиля Minecraft Java. Проверь лицензию.":"Сервис входа отклонил запрос ("+answer.statusCode()+"). Проверь регистрацию приложения и профиль Xbox.");
        return new JSONObject(answer.body());
    }
    static synchronized JSONObject begin(String client)throws Exception{
        Profiles.ensure(!pending,"Вход уже выполняется.");
        String id=UUID.fromString(client).toString();
        var response=send(AUTH+"devicecode","client_id="+id+"&scope=XboxLive.signin",null);
        int wait=response.optInt("interval",5);
        long end=System.currentTimeMillis()+1000L*response.getInt("expires_in");
        status="Подтверди вход в браузере.";pending=true;
        Thread.startVirtualThread(()->{
            try{
                int delay=wait;
                String body="grant_type=urn%3Aietf%3Aparams%3Aoauth%3Agrant-type%3Adevice_code&client_id="+id+"&device_code="+URLEncoder.encode(response.getString("device_code"),UTF_8);
                while(System.currentTimeMillis()<end){
                    Thread.sleep(delay*1000L);
                    var result=send(AUTH+"token",body,null);
                    String error=result.optString("error");
                    if("authorization_pending".equals(error))continue;
                    if("slow_down".equals(error)){delay+=5;continue;}
                    Profiles.ensure(!result.has("error"),"Вход отменён или срок кода истёк.");
                    player=exchange(id,result.getString("access_token"));
                    status="Вход Minecraft выполнен.";return;
                }
                status="Срок кода истёк.";
            }catch(IllegalArgumentException ex){status=ex.getMessage();}
            catch(Exception e){status="Ошибка соединения с Microsoft или Xbox.";}
            finally{pending=false;}
        });
        return new JSONObject().put("code",response.getString("user_code"));
    }
    private static Player exchange(String client,String token)throws Exception{
        var xbox=send("https://user.auth.xboxlive.com/user/authenticate",
            new JSONObject().put("Properties",new JSONObject().put("AuthMethod","RPS").put("SiteName","user.auth.xboxlive.com").put("RpsTicket","d="+token))
            .put("RelyingParty","http://auth.xboxlive.com").put("TokenType","JWT").toString(),null);
        var xsts=send("https://xsts.auth.xboxlive.com/xsts/authorize",
            new JSONObject().put("Properties",new JSONObject().put("SandboxId","RETAIL").put("UserTokens",new JSONArray().put(xbox.getString("Token"))))
            .put("RelyingParty","rp://api.minecraftservices.com/").put("TokenType","JWT").toString(),null);
        var claims=xsts.getJSONObject("DisplayClaims").getJSONArray("xui").getJSONObject(0);
        var auth=send("https://api.minecraftservices.com/authentication/login_with_xbox",
            new JSONObject().put("identityToken","XBL3.0 x="+claims.getString("uhs")+";"+xsts.getString("Token")).toString(),null);
        var access=auth.getString("access_token");
        var profile=send("https://api.minecraftservices.com/minecraft/profile",null,access);
        return new Player(profile.getString("name"),profile.getString("id"),access,client,claims.optString("xid","0"),
            System.currentTimeMillis()+(auth.optInt("expires_in",3600)-60)*1000L);
    }
    static void out(){player=null;status="";}
}
