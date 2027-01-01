package star;
import java.io.*;
import java.util.zip.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import org.json.*;

final class Packs {
    static String version(String v){
        Profiles.ensure(Profiles.VERSIONS.contains(v),"Неверная версия.");
        return v;
    }
    static byte[] androidPack(String v)throws Exception{
        JSONObject manifest=new JSONObject().put("game","minecraft").put("formatVersion",1).put("name","STAR "+version(v))
            .put("versionId",v).put("summary","STAR LAUNCHER / Vanilla "+v).put("files",new JSONArray())
            .put("dependencies",new JSONObject().put("minecraft",v));
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        try(ZipOutputStream zip=new ZipOutputStream(bytes)){
            zip.putNextEntry(new ZipEntry("modrinth.index.json"));
            zip.write(manifest.toString().getBytes(UTF_8));
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry("overrides/"));zip.closeEntry();
        }
        return bytes.toByteArray();
    }
    static JSONObject prism(String v)throws Exception{
        JSONArray items=new JSONArray();
        items.put(new JSONObject().put("uid","net.minecraft").put("version",version(v)).put("important",true));
        return new JSONObject().put("formatVersion",1).put("components",items);
    }
    static final String[] KEYS={"KEY_W","KEY_A","KEY_S","KEY_D","KEY_LEFT_SHIFT","KEY_SPACE","MOUSE_BUTTON_LEFT",
        "MOUSE_BUTTON_RIGHT","KEY_E","KEY_ESCAPE","KEY_LEFT_CONTROL","KEY_T","KEY_F5"};
    static final String[] TEXT={"W","A","S","D","Shift","↑","ЛКМ","ПКМ","E","Esc","Ctrl","T","F5"};
    private static JSONObject label(String value)throws Exception{
        return new JSONObject().put("default",value).put("matchQueue",new JSONArray());
    }
    static JSONObject controls(JSONObject prefs)throws Exception {
        JSONObject config=Profiles.settings(prefs);
        JSONArray points=config.getJSONArray("buttons");
        int size=config.getInt("size")*100;
        JSONObject info=new JSONObject().put("name",label("STAR "+config.getString("version")))
            .put("author",label("STAR LAUNCHER")).put("description",label("Настраиваемая раскладка для телефона"))
            .put("versionCode",1).put("versionName","1.0");
        JSONObject radius=new JSONObject().put("topStart",24).put("bottomStart",24).put("topEnd",24).put("bottomEnd",24);
        JSONObject appearance=new JSONObject().put("alpha",1).put("pressedAlpha",1)
            .put("backgroundColor",0xa6151928L).put("pressedBackgroundColor",0xffffcf63L)
            .put("contentColor",0xffffffffL).put("pressedContentColor",0xff101426L)
            .put("borderColor",0x80ffffffL).put("pressedBorderColor",0xffffffffL)
            .put("borderWidth",1).put("pressedBorderWidth",1).put("borderRadius",radius).put("pressedBorderRadius",radius);
        String styleId=Profiles.random(6);
        JSONObject style=new JSONObject().put("name","Star").put("uuid",styleId).put("animateSwap",false)
            .put("commonStyle",false).put("lightStyle",appearance).put("darkStyle",appearance);
        JSONObject dimensions=new JSONObject().put("type","percentage").put("widthDp",50).put("heightDp",50)
            .put("widthPercentage",size).put("heightPercentage",size)
            .put("widthReference","screen_height").put("heightReference","screen_height");
        JSONArray buttons=new JSONArray();
        for(int i=0;i<KEYS.length;i++){
            JSONArray point=points.getJSONArray(i);
            JSONObject pos=new JSONObject().put("x",point.getInt(0)).put("y",point.getInt(1));
            JSONObject key=new JSONObject().put("type","key").put("key","GLFW_"+KEYS[i]);
            buttons.put(new JSONObject().put("uuid",Profiles.random(9)).put("text",label(TEXT[i]))
                .put("position",pos).put("buttonSize",dimensions).put("buttonStyle",styleId)
                .put("visibilityType",i<5||i==10?"in_game":"always")
                .put("clickEvents",new JSONArray().put(key)).put("isSwipple",i<4)
                .put("isPenetrable",false).put("isToggleable",i==4||i==10));
        }
        JSONObject layer=new JSONObject().put("name","Star").put("uuid",Profiles.random(6)).put("hide",false)
            .put("visibilityType","always").put("normalButtons",buttons);
        return new JSONObject().put("info",info).put("layers",new JSONArray().put(layer))
            .put("styles",new JSONArray().put(style)).put("editorVersion",12);
    }
}
