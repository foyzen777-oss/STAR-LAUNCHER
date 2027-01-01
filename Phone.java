package star;
import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.webkit.*;
import android.widget.Toast;
import java.io.*;
import java.net.*;
import java.nio.file.Files;
import java.security.cert.*;
import java.util.*;
import java.util.concurrent.*;
import javax.net.ssl.*;
import org.json.*;
import static java.nio.charset.StandardCharsets.UTF_8;

public final class Phone extends Activity {
    private static final String ROOT="https://appassets.androidplatform.net/";
    private WebView web;
    private Profiles profiles;
    private SharedPreferences link;
    private ValueCallback<Uri[]> picker;
    private byte[] exportSkin;
    private final ExecutorService queue=Executors.newSingleThreadExecutor();
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        link=getSharedPreferences("computer",MODE_PRIVATE);
        try{profiles=new Profiles(getFilesDir().toPath().resolve("star"));}
        catch(Exception e){Toast.makeText(this,"Ошибка открытия профилей",Toast.LENGTH_LONG).show();finish();return;}
        web=new WebView(this);
        web.setBackgroundColor(0xff0c0e18);
        setContentView(web);
        web.setOnApplyWindowInsetsListener((v,insets)->{
            v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());
            return insets.consumeSystemWindowInsets();
        });
        WebSettings cfg=web.getSettings();
        cfg.setJavaScriptEnabled(true);
        cfg.setDomStorageEnabled(true);
        cfg.setAllowFileAccess(false);
        cfg.setAllowContentAccess(false);
        web.addJavascriptInterface(new Bridge(),"StarAndroid");
        web.setWebChromeClient(new WebChromeClient(){
            @Override public boolean onShowFileChooser(WebView w,ValueCallback<Uri[]> callback,FileChooserParams params){
                if(picker!=null)picker.onReceiveValue(null);
                picker=callback;
                Intent photo=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
                try{startActivityForResult(photo,208);return true;}
                catch(ActivityNotFoundException e){picker=null;return false;}
            }
        });
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){return true;}
            @Override public WebResourceResponse shouldInterceptRequest(WebView w,WebResourceRequest r){
                String url=r.getUrl().toString();
                if(url.startsWith(ROOT)){
                    String name=url.substring(ROOT.length());
                    String type=name.equals("index.html")?"text/html":name.equals("style.css")?"text/css":
                        (name.equals("app.js")||name.equals("studio.js"))?"text/javascript":name.equals("sky.png")||name.equals("icon.png")?"image/png":null;
                    if(type!=null)try{return new WebResourceResponse(type,"UTF-8",getAssets().open(name));}catch(IOException ignored){}
                }
                return new WebResourceResponse("text/plain","UTF-8",new ByteArrayInputStream(new byte[0]));
            }
        });
        web.loadUrl(ROOT+"index.html");
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==209){
            byte[] skin=exportSkin;exportSkin=null;
            Uri dest=resultCode==RESULT_OK&&data!=null?data.getData():null;
            if(skin!=null&&dest!=null&&"content".equals(dest.getScheme()))queue.execute(()->{
                try(OutputStream stream=getContentResolver().openOutputStream(dest)){
                    stream.write(skin);stream.flush();
                    runOnUiThread(()->Toast.makeText(this,"Скин сохранён",Toast.LENGTH_SHORT).show());
                }catch(Exception e){runOnUiThread(()->Toast.makeText(this,"Не удалось записать PNG",Toast.LENGTH_LONG).show());}
            });
        }
        if(requestCode==208&&picker!=null){
            Uri u=resultCode==RESULT_OK&&data!=null?data.getData():null;
            picker.onReceiveValue(u!=null&&"content".equals(u.getScheme())?new Uri[]{u}:null);picker=null;
        }
    }
    @Override public void onBackPressed(){web.evaluateJavascript("window.starBack ? starBack() : false",r->{if(!"true".equals(r))moveTaskToBack(true);});}
    @Override public void onDestroy(){queue.shutdownNow();if(web!=null)web.destroy();super.onDestroy();}
    JSONObject info()throws Exception{
        return new JSONObject().put("platform","android").put("engine",true)
            .put("host",link.getString("host","")).put("ready",new JSONArray());
    }
    void sendFile(boolean controls,JSONObject data)throws Exception{
        String id=getPackageName();
        String v=Packs.version(data.getString("version"));
        Uri uri=Uri.parse("content://"+getPackageName()+".star.files/STAR-"+v+(controls?".json":".mrpack"));
        Files.write(Exports.file(this,uri).toPath(),controls?Packs.controls(data).toString().getBytes(UTF_8):Packs.androidPack(v));
        Intent view=new Intent(Intent.ACTION_VIEW);
        view.setClassName(id,"com.movtery.activity."+(controls?"ImportControlsActivity":"ImportModpackActivity"));
        view.setDataAndType(uri,controls?"application/json":"application/zip");
        view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(view);
    }
    static String host(String ip)throws Exception{
        Profiles.ensure(ip.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}"),"Введи адрес ПК из раздела «Устройства».");
        InetAddress address=InetAddress.getByName(ip);
        Profiles.ensure(address.isSiteLocalAddress()&&address.getHostAddress().equals(ip),"Укажи адрес ПК в домашней сети.");
        return ip;
    }
    static SSLContext pinned(String pin)throws Exception{
        SSLContext ssl=SSLContext.getInstance("TLS");
        X509TrustManager trust=new X509TrustManager(){
            public X509Certificate[] getAcceptedIssuers(){return new X509Certificate[0];}
            public void checkClientTrusted(X509Certificate[] chain,String auth)throws CertificateException{throw new CertificateException();}
            public void checkServerTrusted(X509Certificate[] chain,String auth)throws CertificateException{
                try{
                    chain[0].checkValidity();
                    String digest=Profiles.digest(chain[0].getEncoded());
                    if(!(pin.length()==20||pin.length()==64)||!digest.startsWith(pin))throw new CertificateException("Pin mismatch");
                }catch(Exception e){throw new CertificateException(e);}
            }
        };
        ssl.init(null,new TrustManager[]{trust},null);return ssl;
    }
    static String pair(String ip,String code)throws Exception{
        Profiles.ensure(code.matches("[a-f0-9]{20}"),"Введи все 20 знаков кода.");
        try(Socket raw=new Socket()){
            raw.connect(new InetSocketAddress(host(ip),39742),4500);
            raw.setSoTimeout(4500);
            try(SSLSocket s=(SSLSocket)pinned(code).getSocketFactory().createSocket(raw,ip,39742,true)){
                s.startHandshake();
                return Profiles.digest(s.getSession().getPeerCertificates()[0].getEncoded());
            }
        }
    }
    JSONObject remote(JSONObject request)throws Exception{
        final String ip=host(link.getString("host","")),pin=link.getString("pin","");
        HttpsURLConnection c=(HttpsURLConnection)new URL("https://"+ip+":39742/api").openConnection(Proxy.NO_PROXY);
        try{
            c.setSSLSocketFactory(pinned(pin).getSocketFactory());
            c.setHostnameVerifier((name,session)->{
                try{return name.equals(ip)&&pin.equals(Profiles.digest(session.getPeerCertificates()[0].getEncoded()));}
                catch(Exception e){return false;}
            });
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(4000);c.setReadTimeout(8000);
            c.setRequestMethod("POST");c.setDoOutput(true);
            c.setRequestProperty("Content-Type","application/json");
            c.setRequestProperty("X-Star","1");
            try(OutputStream out=c.getOutputStream()){out.write(request.toString().getBytes(UTF_8));}
            ByteArrayOutputStream buf=new ByteArrayOutputStream();
            try(InputStream in=c.getInputStream()){
                byte[] b=new byte[2048];int n;
                while((n=in.read(b))!=-1){if(buf.size()>65536)throw new IOException();buf.write(b,0,n);}
            }
            return new JSONObject(buf.toString("UTF-8"));
        }finally{c.disconnect();}
    }
    JSONObject api(JSONObject r)throws Exception{
        switch(r.getString("action")){
            case "info":return info();
            case "engine":startActivity(new Intent().setClassName(getPackageName(),"com.movtery.zalithlauncher.ui.activities.SplashActivity"));return info();
            case "play":sendFile(false,r.getJSONObject("prefs"));return info();
            case "controls":sendFile(true,r.getJSONObject("prefs"));return info();
            case "png":
                byte[] skin=Profiles.skinData(r.getString("skin"));
                runOnUiThread(()->{
                    exportSkin=skin;
                    Intent target=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/png").putExtra(Intent.EXTRA_TITLE,"STAR-skin.png");
                    try{startActivityForResult(target,209);}catch(ActivityNotFoundException e){Toast.makeText(this,"Нет приложения для сохранения файла",Toast.LENGTH_LONG).show();}
                });return new JSONObject();
            case "pair":
                String ip=r.getString("host");
                String fp=pair(ip,r.getString("pin"));
                link.edit().putString("host",ip).putString("pin",fp).commit();return info();
            case "unpair":link.edit().clear().commit();return info();
            default:
                return link.contains("host")?remote(r):profiles.call(r,"phone",true);
        }
    }
    final class Bridge {
        @JavascriptInterface public void call(int id,String data){
            if(data.length()>65536)return;
            queue.execute(()->{
                String response;
                try{response=api(new JSONObject(data)).toString();}
                catch(Exception e){
                    String msg=e instanceof IllegalArgumentException?e.getMessage():
                        e instanceof SSLException?"Код ПК не совпал. Проверь подключение.":
                        e instanceof ActivityNotFoundException?"Модуль запуска недоступен.":
                        "Нет связи. Проверь Wi-Fi и синхронизацию на ПК.";
                    response="{\"error\":"+JSONObject.quote(msg)+"}";
                }
                String js="window.starReply("+id+","+JSONObject.quote(response)+")";
                runOnUiThread(()->{if(!isDestroyed()&&!isFinishing())web.evaluateJavascript(js,null);});
            });
        }
    }
}
