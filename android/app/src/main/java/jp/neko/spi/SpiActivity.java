package jp.neko.spi;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.*;
import androidx.webkit.WebViewAssetLoader;
import org.json.JSONObject;
public final class SpiActivity extends Activity {
 private WebView web;
 private String pendingBackup;
 private final java.util.concurrent.ExecutorService decoder=java.util.concurrent.Executors.newSingleThreadExecutor();
 private ValueCallback<Uri[]> chooser;
 private final java.util.concurrent.ExecutorService materialWorker=java.util.concurrent.Executors.newSingleThreadExecutor();
 private static final String MATERIAL_URL="https://raw.githubusercontent.com/hamakkoreave211/SPI_Master/spi-materials/catalog.json";
 private static final int MATERIAL_LIMIT=4*1024*1024;

 @Override public void onCreate(Bundle state){
 super.onCreate(state);pruneSharedAnswers();web=new WebView(this);
 WebViewAssetLoader loader=new WebViewAssetLoader.Builder().addPathHandler("/assets/",new WebViewAssetLoader.AssetsPathHandler(this)).build();
 WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
 web.setWebViewClient(new WebViewClient(){
 @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){Uri u=r.getUrl();if(!"https".equals(u.getScheme())||!"appassets.androidplatform.net".equals(u.getHost()))return new WebResourceResponse("text/plain","UTF-8",new java.io.ByteArrayInputStream(new byte[0]));return loader.shouldInterceptRequest(u);}
 @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){
 Uri u=r.getUrl();
 if("https://appassets.androidplatform.net/assets/index.html".equals(u.toString()))return false;
 String path=u.getPath();
 if(r.isForMainFrame()&&"https".equals(u.getScheme())&&"chatgpt.com".equalsIgnoreCase(u.getHost())&&u.getUserInfo()==null&&(u.getPort()==-1||u.getPort()==443)&&path!=null&&path.matches("^/(?:c/[^/]+|g/[^/]+/c/[^/]+)(?:/.*)?$")){
  try{startActivity(new Intent(Intent.ACTION_VIEW,u));}catch(Exception e){android.widget.Toast.makeText(SpiActivity.this,"採点チャットを開けませんでした",android.widget.Toast.LENGTH_LONG).show();}
 }
 return true;
 }
 });
 web.setWebChromeClient(new WebChromeClient(){
 @Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams p){
 if(chooser!=null)chooser.onReceiveValue(null);chooser=cb;
 try{startActivityForResult(p.createIntent(),41);}catch(Exception e){chooser=null;cb.onReceiveValue(null);}return true;
 }});
 if(androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.WEB_MESSAGE_LISTENER)){androidx.webkit.WebViewCompat.addWebMessageListener(web,"SpiNativePort",java.util.Collections.singleton("https://appassets.androidplatform.net"),(view,message,origin,mainFrame,reply)->{if(!mainFrame||message.getType()!=androidx.webkit.WebMessageCompat.TYPE_STRING)return;try{JSONObject request=new JSONObject(message.getData());switch(request.getString("type")){case "fetchMaterial":fetchMaterial(request.getInt("requestId"),reply);break;case "saveBackup":saveBackup(request.getString("data"),request.getString("name"));break;case "shareAnswer":shareAnswer(request.getString("encoded"));break;}}catch(Exception e){android.util.Log.w("SPI","Invalid native request",e);}});}

 setContentView(web);web.loadUrl("https://appassets.androidplatform.net/assets/index.html");
 }
 private void fetchMaterial(int requestId,androidx.webkit.JavaScriptReplyProxy reply){
  materialWorker.execute(()->{
   String body=null,error=null;
   javax.net.ssl.HttpsURLConnection connection=null;
   try{
    connection=(javax.net.ssl.HttpsURLConnection)new java.net.URL(MATERIAL_URL).openConnection();
    connection.setConnectTimeout(7000);connection.setReadTimeout(7000);connection.setInstanceFollowRedirects(false);
    connection.setUseCaches(false);connection.setRequestProperty("Accept","application/json");
    if(connection.getResponseCode()!=200)throw new java.io.IOException("教材を取得できません");
    if(connection.getContentLengthLong()>MATERIAL_LIMIT)throw new java.io.IOException("教材データが大きすぎます");
    long deadline=android.os.SystemClock.elapsedRealtime()+14000;
    try(java.io.InputStream in=connection.getInputStream();java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){
     byte[] buf=new byte[8192];int n;
     while((n=in.read(buf))!=-1){if(android.os.SystemClock.elapsedRealtime()>deadline||out.size()+n>MATERIAL_LIMIT)throw new java.io.IOException("教材取得の制限を超えました");out.write(buf,0,n);}
     body=java.nio.charset.StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(out.toByteArray())).toString();
    }
   }catch(Exception e){error="教材更新を確認できませんでした";}finally{if(connection!=null)connection.disconnect();}
   final String result=body,problem=error;
   runOnUiThread(()->{if(web==null||isDestroyed())return;try{JSONObject message=new JSONObject();message.put("type","materialResult");message.put("requestId",requestId);if(problem!=null)message.put("error",problem);else message.put("body",result);reply.postMessage(message.toString());}catch(Exception ignored){}});
  });
 }
 private void saveBackup(String data,String name){runOnUiThread(()->{if(pendingBackup!=null){backupResult("別の保存処理が実行中です");return;}try{pendingBackup=data;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("application/json");i.putExtra(Intent.EXTRA_TITLE,name);startActivityForResult(i,45);}catch(Exception e){pendingBackup=null;backupResult(e.toString());}});} private void shareAnswer(String encoded){runOnUiThread(()->{try{pruneSharedAnswers();if(encoded.length()>24000000)throw new IllegalArgumentException("画像が大きすぎます");java.io.File dir=new java.io.File(getCacheDir(),"answers");if(!dir.exists()&&!dir.mkdirs())throw new java.io.IOException("共有フォルダ作成失敗");java.io.File file=java.io.File.createTempFile("spi-answer-",".png",dir);try(java.io.FileOutputStream out=new java.io.FileOutputStream(file)){out.write(android.util.Base64.decode(encoded,android.util.Base64.DEFAULT));}Uri uri=androidx.core.content.FileProvider.getUriForFile(SpiActivity.this,getPackageName()+".files",file);Intent i=new Intent(Intent.ACTION_SEND);i.setType("image/png");i.putExtra(Intent.EXTRA_STREAM,uri);i.setClipData(android.content.ClipData.newRawUri("SPI answer",uri));i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(i,"採点画像を共有"));}catch(Exception e){android.widget.Toast.makeText(SpiActivity.this,e.toString(),android.widget.Toast.LENGTH_LONG).show();}});}
 private void backupResult(String error){if(web!=null)web.evaluateJavascript("window.dispatchEvent(new CustomEvent('spi-backup-result',{detail:{error:"+JSONObject.quote(error)+"}}))",null);}

 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);
 if(request==45){final String dataToSave=pendingBackup;pendingBackup=null;if(result!=RESULT_OK||data==null||data.getData()==null||dataToSave==null){backupResult("保存を中止しました");return;}final Uri uri=data.getData();decoder.execute(()->{String error="";try(java.io.OutputStream out=getContentResolver().openOutputStream(uri,"wt")){if(out==null)throw new java.io.IOException("保存先を開けません");out.write(dataToSave.getBytes(java.nio.charset.StandardCharsets.UTF_8));}catch(Exception e){error=e.toString();}final String message=error;runOnUiThread(()->backupResult(message));});return;}
 if(request==41){if(chooser!=null){chooser.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result,data));chooser=null;}return;}

 }
 private void pruneSharedAnswers(){java.io.File dir=new java.io.File(getCacheDir(),"answers");java.io.File[] files=dir.listFiles();if(files==null)return;long cutoff=System.currentTimeMillis()-24L*60*60*1000;for(java.io.File file:files)if(file.isFile()&&file.getName().startsWith("spi-answer-")&&file.lastModified()<cutoff)file.delete();}
 @Override protected void onDestroy(){materialWorker.shutdownNow();decoder.shutdown();if(chooser!=null)chooser.onReceiveValue(null);if(web!=null){web.destroy();web=null;}super.onDestroy();}
}
