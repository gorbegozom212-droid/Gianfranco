package com.seman.reportquality;

import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.print.*;
import android.speech.RecognizerIntent;
import android.webkit.*;
import android.view.View;
import android.widget.Toast;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;

public class MainActivity extends Activity {
  WebView web; ValueCallback<Uri[]> chooser;
  static final int PICK=11, SPEECH=12;
  @Override public void onCreate(Bundle b){
    super.onCreate(b); getWindow().setStatusBarColor(0xff173a55); getWindow().setNavigationBarColor(0xff102b40);
    web=new WebView(this); setContentView(web);
    WebSettings s=web.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setAllowFileAccess(true); s.setAllowContentAccess(true);
    web.addJavascriptInterface(new Bridge(),"AndroidApp"); web.setOverScrollMode(View.OVER_SCROLL_NEVER);
    web.setWebViewClient(new WebViewClient());
    web.setWebChromeClient(new WebChromeClient(){@Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams p){chooser=cb; Intent i=new Intent(Intent.ACTION_GET_CONTENT);i.setType("image/*");i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);startActivityForResult(Intent.createChooser(i,"Seleccionar fotografías"),PICK);return true;}});
    web.loadUrl("file:///android_asset/index.html");
  }
  class Bridge {
    @JavascriptInterface public void startSpeech(){runOnUiThread(()->{if(ContextCompat.checkSelfPermission(MainActivity.this,Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){ActivityCompat.requestPermissions(MainActivity.this,new String[]{Manifest.permission.RECORD_AUDIO},22);return;} Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,"es-PE");try{startActivityForResult(i,SPEECH);}catch(Exception e){web.evaluateJavascript("onNativeSpeechError('Dictado no disponible')",null);}});}
    @JavascriptInterface public void printPdf(){runOnUiThread(()->{PrintManager pm=(PrintManager)getSystemService(PRINT_SERVICE);PrintAttributes a=pdfAttributes();pm.print("REPORT QUALITY",web.createPrintDocumentAdapter("REPORT_QUALITY"),a);});}
    @JavascriptInterface public void sharePdf(){runOnUiThread(()->createAndSharePdf());}
  }
  private PrintAttributes pdfAttributes(){return new PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).setResolution(new PrintAttributes.Resolution("rqa","REPORT QUALITY",300,300)).setMinMargins(PrintAttributes.Margins.NO_MARGINS).build();}
  private void createAndSharePdf(){
    File out=new File(getCacheDir(),"REPORT_QUALITY_"+System.currentTimeMillis()+".pdf");
    PrintDocumentAdapter adapter=web.createPrintDocumentAdapter("REPORT_QUALITY");
    PrintAttributes attrs=pdfAttributes();
    adapter.onLayout(null,attrs,new CancellationSignal(),new PrintDocumentAdapter.LayoutResultCallback(){
      @Override public void onLayoutFinished(PrintDocumentInfo info,boolean changed){
        try{
          ParcelFileDescriptor pfd=ParcelFileDescriptor.open(out,ParcelFileDescriptor.MODE_CREATE|ParcelFileDescriptor.MODE_TRUNCATE|ParcelFileDescriptor.MODE_READ_WRITE);
          adapter.onWrite(new PageRange[]{PageRange.ALL_PAGES},pfd,new CancellationSignal(),new PrintDocumentAdapter.WriteResultCallback(){
            @Override public void onWriteFinished(PageRange[] pages){
              try{pfd.close();shareFile(out);}catch(IOException e){showError("No se pudo preparar el PDF.");}
            }
            @Override public void onWriteFailed(CharSequence error){try{pfd.close();}catch(IOException ignored){}showError("No se pudo generar el PDF.");}
            @Override public void onWriteCancelled(){try{pfd.close();}catch(IOException ignored){}showError("Generación cancelada.");}
          });
        }catch(IOException e){showError("No se pudo crear el archivo PDF.");}
      }
      @Override public void onLayoutFailed(CharSequence error){showError("No se pudo preparar el documento.");}
      @Override public void onLayoutCancelled(){showError("Preparación del PDF cancelada.");}
    },null);
  }
  private void shareFile(File file){
    try{
      Uri uri=FileProvider.getUriForFile(this,getPackageName()+".fileprovider",file);
      Intent send=new Intent(Intent.ACTION_SEND);send.setType("application/pdf");send.putExtra(Intent.EXTRA_STREAM,uri);send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
      startActivity(Intent.createChooser(send,"Compartir reporte PDF"));
    }catch(Exception e){showError("No se pudo abrir el menú para compartir.");}
  }
  private void showError(String msg){runOnUiThread(()->Toast.makeText(MainActivity.this,msg,Toast.LENGTH_LONG).show());}
  @Override protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);
    if(req==PICK){Uri[] u=null;if(res==RESULT_OK&&data!=null){if(data.getClipData()!=null){int n=data.getClipData().getItemCount();u=new Uri[n];for(int x=0;x<n;x++)u[x]=data.getClipData().getItemAt(x).getUri();}else if(data.getData()!=null)u=new Uri[]{data.getData()};}if(chooser!=null)chooser.onReceiveValue(u);chooser=null;}
    if(req==SPEECH){if(res==RESULT_OK&&data!=null){ArrayList<String> r=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);String t=r==null||r.isEmpty()?"":r.get(0);web.evaluateJavascript("onNativeSpeechResult("+org.json.JSONObject.quote(t)+")",null);}else web.evaluateJavascript("onNativeSpeechError('Dictado cancelado')",null);}
  }
  @Override public void onBackPressed(){if(web.canGoBack())web.goBack();else super.onBackPressed();}
}