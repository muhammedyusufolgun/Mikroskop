package com.olgun.mikroskop;
import android.Manifest;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.os.*;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import androidx.activity.ComponentActivity;
import androidx.camera.view.*;
import androidx.camera.core.*;
import java.util.Locale;

public class MainActivity extends ComponentActivity {
 PreviewView preview; LifecycleCameraController camera; ImageView still; Bitmap frozen;
 LinearLayout controls; TextView zoomLabel; SeekBar zoom; boolean torch=false; int filter=0, contrast=100, brightness=100;
 Paint paint=new Paint(3);
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 TextView label(String s){TextView t=new TextView(this);t.setText(s);t.setTextColor(-1);t.setTextSize(15);return t;}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
 Button button(LinearLayout row,String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);row.addView(b,new LinearLayout.LayoutParams(0,dp(48),1));b.setOnClickListener(v->r.run());return b;}
 LinearLayout row(){LinearLayout r=new LinearLayout(this);controls.addView(r);return r;}
 @Override public void onCreate(Bundle b){super.onCreate(b);
 getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
 FrameLayout root=new FrameLayout(this);root.setBackgroundColor(0xff101820);
 preview=new PreviewView(this);preview.setImplementationMode(PreviewView.ImplementationMode.COMPATIBLE);root.addView(preview,new FrameLayout.LayoutParams(-1,-1));
 still=new ImageView(this);still.setScaleType(ImageView.ScaleType.FIT_CENTER);still.setBackgroundColor(0xff000000);still.setVisibility(View.GONE);root.addView(still,new FrameLayout.LayoutParams(-1,-1));
 TextView title=label("Cep Mikroskop");title.setTextSize(22);title.setPadding(dp(16),dp(8),dp(16),dp(8));title.setBackgroundColor(0xcc101820);root.addView(title,new FrameLayout.LayoutParams(-1,-2,Gravity.TOP));
 controls=new LinearLayout(this);controls.setOrientation(1);controls.setPadding(dp(8),dp(4),dp(8),dp(4));controls.setBackgroundColor(0xdd101820);root.addView(controls,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
 zoomLabel=label("1.0×");controls.addView(zoomLabel);zoom=new SeekBar(this);zoom.setMax(1000);controls.addView(zoom);
 zoom.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}public void onProgressChanged(SeekBar s,int p,boolean user){if(user&&camera!=null&&frozen==null)camera.setLinearZoom(p/1000f);}});
 LinearLayout r=row();button(r,"Flaş",()->{if(camera==null||camera.getCameraInfo()==null)return;if(!camera.getCameraInfo().hasFlashUnit()){toast("Flaş yok");return;}torch=!torch;camera.enableTorch(torch);});button(r,"Dondur",()->{if(frozen!=null){frozen=null;still.setImageDrawable(null);still.setVisibility(View.GONE);zoom.setEnabled(true);}else{frozen=preview.getBitmap();if(frozen==null){toast("Kamera hazır değil");return;}still.setImageBitmap(frozen);still.setVisibility(View.VISIBLE);zoom.setEnabled(false);}});button(r,"Kaydet",()->save());
 r=row();button(r,"Filtre",()->new android.app.AlertDialog.Builder(this).setTitle("Görüntü filtresi").setSingleChoiceItems(new String[]{"Normal","Siyah-beyaz","Negatif"},filter,(d,i)->{filter=i;apply();d.dismiss();}).show());button(r,"Ayar",()->settings());button(r,"Tam ekran",()->{controls.setVisibility(View.GONE);title.setText("Cep Mikroskop • Kontrolleri aç");});
 title.setOnClickListener(v->{controls.setVisibility(View.VISIBLE);title.setText("Cep Mikroskop");});
 setContentView(root);if(checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED)start();else requestPermissions(new String[]{Manifest.permission.CAMERA},1);
 }
 void start(){try{camera=new LifecycleCameraController(this);camera.setCameraSelector(CameraSelector.DEFAULT_BACK_CAMERA);camera.setEnabledUseCases(0);preview.setController(camera);camera.bindToLifecycle(this);camera.getZoomState().observe(this,z->{if(z!=null){zoomLabel.setText(String.format(Locale.US,"%.1f×  /  %.1f×",z.getZoomRatio(),z.getMaxZoomRatio()));zoom.setProgress(Math.round(z.getLinearZoom()*1000));}});}catch(Exception e){toast("Kamera açılamadı");}}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==1&&g.length>0&&g[0]==0)start();else toast("Kamera izni gerekli");}
 ColorMatrix matrix(){ColorMatrix m=new ColorMatrix();if(filter==1)m.setSaturation(0);if(filter==2)m.set(new float[]{-1,0,0,0,255,0,-1,0,0,255,0,0,-1,0,255,0,0,0,1,0});float c=contrast/100f;float offset=128*(1-c)+(brightness-100)*2; m.postConcat(new ColorMatrix(new float[]{c,0,0,0,offset,0,c,0,0,offset,0,0,c,0,offset,0,0,0,1,0}));return m;}
 void apply(){paint.setColorFilter(new ColorMatrixColorFilter(matrix()));preview.setLayerType(View.LAYER_TYPE_HARDWARE,paint);preview.setLayerPaint(paint);still.setColorFilter(new ColorMatrixColorFilter(matrix()));}
 void settings(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(dp(16),0,dp(16),0);for(int i=0;i<2;i++){final int k=i;l.addView(label(i==0?"Parlaklık":"Kontrast"));SeekBar s=new SeekBar(this);s.setMax(200);s.setProgress(i==0?brightness:contrast);l.addView(s);s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar x){}public void onStopTrackingTouch(SeekBar x){}public void onProgressChanged(SeekBar x,int p,boolean u){if(k==0)brightness=p;else contrast=p;apply();}});}new android.app.AlertDialog.Builder(this).setTitle("Görüntü ayarları").setView(l).setPositiveButton("Tamam",null).show();}
 void save(){Bitmap b=frozen!=null?frozen:preview.getBitmap();if(b==null){toast("Görüntü hazır değil");return;}ColorMatrix m=matrix();new Thread(()->{android.net.Uri uri=null;try{Bitmap out=Bitmap.createBitmap(b.getWidth(),b.getHeight(),Bitmap.Config.ARGB_8888);Paint p=new Paint(3);p.setColorFilter(new ColorMatrixColorFilter(m));new Canvas(out).drawBitmap(b,0,0,p);ContentValues v=new ContentValues();v.put(MediaStore.Images.Media.DISPLAY_NAME,"Mikroskop_"+System.currentTimeMillis()+".jpg");v.put(MediaStore.Images.Media.MIME_TYPE,"image/jpeg");v.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/Cep Mikroskop");v.put(MediaStore.Images.Media.IS_PENDING,1);uri=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v);try(java.io.OutputStream os=getContentResolver().openOutputStream(uri)){if(!out.compress(Bitmap.CompressFormat.JPEG,95,os))throw new java.io.IOException();}v.clear();v.put(MediaStore.Images.Media.IS_PENDING,0);getContentResolver().update(uri,v,null,null);out.recycle();runOnUiThread(()->toast("Galeriye kaydedildi"));}catch(Exception e){if(uri!=null)getContentResolver().delete(uri,null,null);runOnUiThread(()->toast("Kaydedilemedi"));}}).start();}
}
