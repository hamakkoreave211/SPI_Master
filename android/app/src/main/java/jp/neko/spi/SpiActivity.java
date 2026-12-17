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
 private ValueCallback<Uri[]> chooser;
 private final com.google.mlkit.vision.text.TextRecognizer recognizer=TextRecognition.getClient(new JapaneseTextRecognizerOptions.Builder().build());
 @Override public void onCreate(Bundle state){
 super.onCreate(state);web=new WebView(this);
 WebViewAssetLoader loader=new WebViewAssetLoader.Builder().addPathHandler("/assets/",new WebViewAssetLoader.AssetsPathHandler(this)).build();
 WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
 web.setWebViewClient(new WebViewClient(){
 @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){return loader.shouldInterceptRequest(r.getUrl());}
 @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return !"appassets.androidplatform.net".equals(r.getUrl().getHost());}
 });
 web.setWebChromeClient(new WebChromeClient(){
 @Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams p){
 if(chooser!=null)chooser.onReceiveValue(null);chooser=cb;
 try{startActivityForResult(p.createIntent(),41);}catch(Exception e){chooser=null;cb.onReceiveValue(null);}return true;
 }});
 web.addJavascriptInterface(new Object(){@JavascriptInterface public void chooseOcrImage(){runOnUiThread(()->{try{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,42);}catch(Exception e){deliver("",e.toString());}});}},"SpiNative");
 setContentView(web);web.loadUrl("https://appassets.androidplatform.net/assets/index.html");
 }
 private void deliver(String text,String error){if(web!=null)web.evaluateJavascript("window.dispatchEvent(new CustomEvent('spi-native-ocr',{detail:{text:"+JSONObject.quote(text)+",error:"+JSONObject.quote(error)+"}}))",null);}
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);
 if(request==41){if(chooser!=null){chooser.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result,data));chooser=null;}return;}
 if(request!=42)return;
 if(result!=RESULT_OK||data==null||data.getData()==null){deliver("","cancelled");return;}
 try{recognizer.process(InputImage.fromFilePath(this,data.getData())).addOnSuccessListener(t->deliver(t.getText(),"")).addOnFailureListener(e->deliver("",e.toString()));}catch(Exception e){deliver("",e.toString());}
 }
 @Override protected void onDestroy(){if(chooser!=null)chooser.onReceiveValue(null);recognizer.close();if(web!=null){web.destroy();web=null;}super.onDestroy();}
}
