package jp.neko.spi;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.*;
import androidx.webkit.WebViewAssetLoader;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions;
import org.json.JSONObject;
public final class SpiActivity extends Activity {
 private WebView web;
 private String pendingBackup;
 private final java.util.concurrent.ExecutorService decoder=java.util.concurrent.Executors.newSingleThreadExecutor();
 private volatile boolean disposed;
 private PermissionRequest cameraRequest;
 private ValueCallback<Uri[]> chooser;
 private final com.google.mlkit.vision.text.TextRecognizer recognizer=TextRecognition.getClient(new JapaneseTextRecognizerOptions.Builder().build());
 @Override public void onCreate(Bundle state){
 super.onCreate(state);pruneSharedAnswers();web=new WebView(this);
 WebViewAssetLoader loader=new WebViewAssetLoader.Builder().addPathHandler("/assets/",new WebViewAssetLoader.AssetsPathHandler(this)).build();
 WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
 web.setWebViewClient(new WebViewClient(){
 @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){Uri u=r.getUrl();if(!"https".equals(u.getScheme())||!"appassets.androidplatform.net".equals(u.getHost()))return new WebResourceResponse("text/plain","UTF-8",new java.io.ByteArrayInputStream(new byte[0]));return loader.shouldInterceptRequest(u);}
 @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return !"https://appassets.androidplatform.net/assets/index.html".equals(r.getUrl().toString());}
 });
 web.setWebChromeClient(new WebChromeClient(){
 @Override public void onPermissionRequest(PermissionRequest request){runOnUiThread(()->{if(!("https".equals(request.getOrigin().getScheme())&&"appassets.androidplatform.net".equals(request.getOrigin().getHost())&&(request.getOrigin().getPort()==-1||request.getOrigin().getPort()==443))||!java.util.Arrays.asList(request.getResources()).contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE)){request.deny();return;}if(checkSelfPermission(android.Manifest.permission.CAMERA)==android.content.pm.PackageManager.PERMISSION_GRANTED){request.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});return;}if(cameraRequest!=null)cameraRequest.deny();cameraRequest=request;requestPermissions(new String[]{android.Manifest.permission.CAMERA},44);});}
 @Override public void onPermissionRequestCanceled(PermissionRequest request){if(cameraRequest==request)cameraRequest=null;}
 @Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams p){
 if(chooser!=null)chooser.onReceiveValue(null);chooser=cb;
 try{startActivityForResult(p.createIntent(),41);}catch(Exception e){chooser=null;cb.onReceiveValue(null);}return true;
 }});
 if(androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.WEB_MESSAGE_LISTENER)){androidx.webkit.WebViewCompat.addWebMessageListener(web,"SpiNativePort",java.util.Collections.singleton("https://appassets.androidplatform.net"),(view,message,origin,mainFrame,reply)->{if(!mainFrame||message.getType()!=androidx.webkit.WebMessageCompat.TYPE_STRING)return;try{JSONObject request=new JSONObject(message.getData());switch(request.getString("type")){case "saveBackup":saveBackup(request.getString("data"),request.getString("name"));break;case "shareAnswer":shareAnswer(request.getString("encoded"));break;case "recognizeImage":recognizeImage(request.getString("id"),request.getString("encoded"));break;}}catch(Exception e){android.util.Log.w("SPI","Invalid native request",e);}});}

 if(androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.WEB_MESSAGE_LISTENER)&&androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.WEB_MESSAGE_ARRAY_BUFFER)){androidx.webkit.WebViewCompat.addWebMessageListener(web,"SpiBinaryOCR",java.util.Collections.singleton("https://appassets.androidplatform.net"),(view,message,origin,mainFrame,reply)->{if(!mainFrame||message.getType()!=androidx.webkit.WebMessageCompat.TYPE_ARRAY_BUFFER)return;byte[] packet=message.getArrayBuffer();if(packet==null||packet.length<5||packet.length>18000004)return;java.nio.ByteBuffer buf=java.nio.ByteBuffer.wrap(packet);String id=Integer.toString(buf.getInt());byte[] bytes=new byte[buf.remaining()];buf.get(bytes);recognizeBytes(id,bytes);});}
 setContentView(web);web.loadUrl("https://appassets.androidplatform.net/assets/index.html");
 }
 private void saveBackup(String data,String name){runOnUiThread(()->{if(pendingBackup!=null){backupResult("別の保存処理が実行中です");return;}try{pendingBackup=data;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("application/json");i.putExtra(Intent.EXTRA_TITLE,name);startActivityForResult(i,45);}catch(Exception e){pendingBackup=null;backupResult(e.toString());}});} private void shareAnswer(String encoded){runOnUiThread(()->{try{pruneSharedAnswers();if(encoded.length()>24000000)throw new IllegalArgumentException("画像が大きすぎます");java.io.File dir=new java.io.File(getCacheDir(),"answers");if(!dir.exists()&&!dir.mkdirs())throw new java.io.IOException("共有フォルダ作成失敗");java.io.File file=java.io.File.createTempFile("spi-answer-",".png",dir);try(java.io.FileOutputStream out=new java.io.FileOutputStream(file)){out.write(android.util.Base64.decode(encoded,android.util.Base64.DEFAULT));}Uri uri=androidx.core.content.FileProvider.getUriForFile(SpiActivity.this,getPackageName()+".files",file);Intent i=new Intent(Intent.ACTION_SEND);i.setType("image/png");i.putExtra(Intent.EXTRA_STREAM,uri);i.setClipData(android.content.ClipData.newRawUri("SPI answer",uri));i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(i,"採点画像を共有"));}catch(Exception e){android.widget.Toast.makeText(SpiActivity.this,e.toString(),android.widget.Toast.LENGTH_LONG).show();}});} private void recognizeImage(String id,String encoded){try{if(encoded.length()>24000000)throw new IllegalArgumentException("画像が大きすぎます");recognizeBytes(id,android.util.Base64.decode(encoded,android.util.Base64.DEFAULT));}catch(Exception e){runOnUiThread(()->deliverJob(id,"",e.toString()));}}
 private void recognizeBytes(String id,byte[] bytes){if(bytes.length>18000000){runOnUiThread(()->deliverJob(id,"","画像が大きすぎます"));return;}try{decoder.execute(()->{long start=android.os.SystemClock.elapsedRealtime();android.graphics.Bitmap bitmap=null;try{android.graphics.BitmapFactory.Options bounds=new android.graphics.BitmapFactory.Options();bounds.inJustDecodeBounds=true;android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.length,bounds);if(bounds.outWidth<=0||bounds.outHeight<=0||bounds.outWidth>16384||bounds.outHeight>16384||(long)bounds.outWidth*bounds.outHeight>12500000L)throw new IllegalArgumentException("OCR画像の寸法が上限を超えています");bitmap=android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.length);if(bitmap==null)throw new IllegalArgumentException("画像を開けません");final android.graphics.Bitmap image=bitmap;runOnUiThread(()->{if(disposed){image.recycle();return;}try{recognizer.process(InputImage.fromBitmap(image,0)).addOnCompleteListener(t->{try{if(disposed)return;if(!t.isSuccessful())throw new IllegalStateException(String.valueOf(t.getException()));JSONObject result=new JSONObject(OcrResultJson.encode(id,t.getResult(),image.getWidth(),image.getHeight()));result.put("seconds",(android.os.SystemClock.elapsedRealtime()-start)/1000.0);if(web!=null)web.evaluateJavascript("window.dispatchEvent(new CustomEvent('spi-ocr-job',{detail:"+result.toString()+"}))",null);}catch(Exception e){deliverJob(id,"",e.toString());}finally{image.recycle();}});}catch(Exception e){image.recycle();deliverJob(id,"",e.toString());}});}catch(Exception e){if(bitmap!=null)bitmap.recycle();runOnUiThread(()->deliverJob(id,"",e.toString()));}});}catch(Exception e){runOnUiThread(()->deliverJob(id,"",e.toString()));}} 
 private void backupResult(String error){if(web!=null)web.evaluateJavascript("window.dispatchEvent(new CustomEvent('spi-backup-result',{detail:{error:"+JSONObject.quote(error)+"}}))",null);}
 private void deliverJob(String id,String text,String error){if(web!=null)web.evaluateJavascript("window.dispatchEvent(new CustomEvent('spi-ocr-job',{detail:{id:"+JSONObject.quote(id)+",text:"+JSONObject.quote(text)+",error:"+JSONObject.quote(error)+"}}))",null);}

 @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] grants){super.onRequestPermissionsResult(request,permissions,grants);if(request==44&&cameraRequest!=null){PermissionRequest p=cameraRequest;cameraRequest=null;if(grants.length>0&&grants[0]==android.content.pm.PackageManager.PERMISSION_GRANTED)p.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});else p.deny();}}
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);
 if(request==45){final String dataToSave=pendingBackup;pendingBackup=null;if(result!=RESULT_OK||data==null||data.getData()==null||dataToSave==null){backupResult("保存を中止しました");return;}final Uri uri=data.getData();decoder.execute(()->{String error="";try(java.io.OutputStream out=getContentResolver().openOutputStream(uri,"wt")){if(out==null)throw new java.io.IOException("保存先を開けません");out.write(dataToSave.getBytes(java.nio.charset.StandardCharsets.UTF_8));}catch(Exception e){error=e.toString();}final String message=error;runOnUiThread(()->backupResult(message));});return;}
 if(request==41){if(chooser!=null){chooser.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result,data));chooser=null;}return;}

 }
 private void pruneSharedAnswers(){java.io.File dir=new java.io.File(getCacheDir(),"answers");java.io.File[] files=dir.listFiles();if(files==null)return;long cutoff=System.currentTimeMillis()-24L*60*60*1000;for(java.io.File file:files)if(file.isFile()&&file.getName().startsWith("spi-answer-")&&file.lastModified()<cutoff)file.delete();}
 @Override protected void onDestroy(){disposed=true;decoder.shutdown();if(cameraRequest!=null){cameraRequest.deny();cameraRequest=null;}if(chooser!=null)chooser.onReceiveValue(null);recognizer.close();if(web!=null){web.destroy();web=null;}super.onDestroy();}
}
