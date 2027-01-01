package star;
import java.nio.file.*;
import java.util.zip.*;
import java.io.*;
import org.json.*;
public final class SelfTest {
    public static void main(String[] args)throws Exception{
        Path root=Path.of(args[0]);
        System.setProperty("star.prism",root.resolve("prism").toString());
        var db=new Profiles(root);
        JSONArray positions=new JSONArray();
        for(int i=0;i<13;i++)positions.put(new JSONArray().put(i*10).put(50));
        var prefs=new JSONObject().put("version","26.4").put("buttons",positions).put("size",12);
        String password=Profiles.random(16);
        JSONObject request=new JSONObject().put("name","TestStar").put("password",password).put("prefs",prefs);
        var pc=db.call(request.put("action","register"),"pc",true);
        var mob=db.call(request.put("action","login"),"phone",false);
        assert mob.getInt("sessions")==2;
        assert !pc.getString("token").equals(mob.getString("token"));
        assert !Files.readString(root.resolve("profiles.json")).contains(password);
        request.remove("password");
        prefs.put("version","1.16.5");
        var saved=db.call(request.put("action","save").put("token",pc.getString("token")).put("revision",1),"pc",true);
        assert saved.getInt("revision")==2;
        assert db.call(request.put("token",mob.getString("token")),"phone",false).getBoolean("conflict");
        db=new Profiles(root);
        assert db.call(request.put("action","load"),"phone",false).getJSONObject("prefs").getString("version").equals("1.16.5");
        db.call(request.put("action","logout"),"phone",false);
        assert db.call(request.put("action","load"),"phone",false).has("error");
        assert db.call(request.put("token",pc.getString("token")),"pc",true).getInt("sessions")==1;
        for(String v:Profiles.VERSIONS){
            Path instance=Desktop.instances().resolve(Desktop.instance(v));
            assert Desktop.instance(v).equals("STAR-"+v);
            assert new JSONObject(Files.readString(instance.resolve("mmc-pack.json"))).getJSONArray("components").getJSONObject(0).getString("version").equals(v);
            try(var in=new ZipInputStream(new ByteArrayInputStream(Packs.androidPack(v)))){
                assert in.getNextEntry().getName().equals("modrinth.index.json");
                assert new JSONObject(new String(in.readAllBytes())).getJSONObject("dependencies").getString("minecraft").equals(v);
            }
        }
        assert Packs.controls(prefs).getJSONArray("layers").getJSONObject(0).getJSONArray("normalButtons").length()==13;
        System.out.println("OK: 2 sessions, settings, 8 Prism profiles, 8 Android packs, 13 controls");
    }
}
