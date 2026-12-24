package com.toha.prismcompanion;
import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.ImageFormat;
import android.graphics.SurfaceTexture;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Camera;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.List;
import java.util.concurrent.*;
/** Private reader for the owner's Prism code. No gallery, URL launch, disk or network paths. */
@SuppressWarnings("deprecation") public final class ScanActivity extends Activity implements TextureView.SurfaceTextureListener {
 private static final int PAPER=0xffeeedf7, MINT=0xff9aefd0, INK=0xff11141f;
 private TextureView preview;private FrameLayout stage;private TextView tip;private Camera camera;private Handler main;private ExecutorService work;
 private boolean active,ended;private int generation,w,h,angle;
 int dp(float x){return Math.round(getResources().getDisplayMetrics().density*x);}
 TextView label(String s,int sp,int color){TextView v=new TextView(this);v.setText(s);v.setTextSize(sp);v.setTextColor(color);return v;}
 void line(LinearLayout root,View v,int top){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(top);root.addView(v,lp);}
 @Override protected void onCreate(Bundle b){super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);getWindow().setStatusBarColor(INK);getWindow().setNavigationBarColor(INK);main=new Handler(Looper.getMainLooper());work=Executors.newSingleThreadExecutor();
 LinearLayout shell=new LinearLayout(this);shell.setOrientation(1);shell.setBackgroundColor(INK);shell.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(dp(18)+i.getSystemWindowInsetLeft(),dp(12)+i.getSystemWindowInsetTop(),dp(18)+i.getSystemWindowInsetRight(),dp(12)+i.getSystemWindowInsetBottom());return i;});setContentView(shell);TextView k=label("PRISM   /   ЧАСТНАЯ КАМЕРА",12,MINT);k.setLetterSpacing(.08f);line(shell,k,0);TextView title=label("Сканировать QR",27,PAPER);title.setTypeface(Typeface.DEFAULT_BOLD);line(shell,title,7);tip=label("Наведи камеру на QR-код в окне Prism на компьютере.",15,0xffc2c8d8);tip.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);line(shell,tip,8);
 stage=new FrameLayout(this);stage.setClipChildren(true);stage.setBackgroundColor(0xff080c13);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,0,1);cp.topMargin=dp(12);shell.addView(stage,cp);preview=new TextureView(this);stage.addView(preview,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));preview.setSurfaceTextureListener(this);stage.addOnLayoutChangeListener((v,l,t,r,bt,ol,ot,orr,ob)->fit());
 Button cancel=new Button(this);cancel.setText("Закрыть и ввести код вручную");cancel.setTextColor(MINT);cancel.setAllCaps(false);cancel.setMinHeight(dp(48));GradientDrawable bg=new GradientDrawable();bg.setColor(0xff26293a);bg.setCornerRadius(dp(14));cancel.setBackground(bg);cancel.setOnClickListener(v->finish());line(shell,cancel,12);}
 void fit(){if(w<=0||h<=0||stage.getWidth()<=0||stage.getHeight()<=0)return;boolean sideways=angle==90||angle==270;int pw=sideways?h:w,ph=sideways?w:h;float scale=Math.min(stage.getWidth()/(float)pw,stage.getHeight()/(float)ph);int nw=Math.max(1,Math.round(pw*scale)),nh=Math.max(1,Math.round(ph*scale));FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)preview.getLayoutParams();if(nw!=lp.width||nh!=lp.height){lp.width=nw;lp.height=nh;lp.gravity=Gravity.CENTER;preview.setLayoutParams(lp);}}
 @Override protected void onResume(){super.onResume();active=true;if(preview.isAvailable())start();}
 @Override protected void onPause(){active=false;close();if(!isFinishing())finish();super.onPause();}
 @Override protected void onDestroy(){close();work.shutdownNow();super.onDestroy();}
 public void onSurfaceTextureAvailable(SurfaceTexture s,int w,int h){start();}public void onSurfaceTextureSizeChanged(SurfaceTexture s,int w,int h){}public boolean onSurfaceTextureDestroyed(SurfaceTexture s){close();return true;}public void onSurfaceTextureUpdated(SurfaceTexture s){}
 void close(){generation++;if(main!=null)main.removeCallbacksAndMessages(null);Camera c=camera;camera=null;if(c!=null){try{c.setOneShotPreviewCallback(null);}catch(RuntimeException ignored){}try{c.stopPreview();}catch(RuntimeException ignored){}try{c.release();}catch(RuntimeException ignored){}}}
 void fail(String s){close();ended=true;tip.setText(s);}
 void start(){if(!active||ended||camera!=null||isFinishing()||!preview.isAvailable())return;if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){fail("Нет доступа к камере. Можно ввести код вручную.");return;}try{
 int n=Camera.getNumberOfCameras();int id=-1;Camera.CameraInfo ci=new Camera.CameraInfo();for(int i=0;i<n;i++){Camera.getCameraInfo(i,ci);if(ci.facing==Camera.CameraInfo.CAMERA_FACING_BACK){id=i;break;}}if(id<0&&n>0)id=0;if(id<0){fail("Камера не найдена. Закрой сканер и вставь код вручную.");return;}Camera.getCameraInfo(id,ci);Camera c=Camera.open(id);camera=c;Camera.Parameters p=c.getParameters();List<Camera.Size> sizes=p.getSupportedPreviewSizes();Camera.Size chosen=null;double best=Double.MAX_VALUE;for(Camera.Size z:sizes){if(z.width>1920||z.height>1920)continue;double score=Math.abs(Math.max(z.width,z.height)-1280)+Math.abs(Math.min(z.width,z.height)-720)*.35;if(score<best){best=score;chosen=z;}}if(chosen!=null)p.setPreviewSize(chosen.width,chosen.height);
 p.setPreviewFormat(ImageFormat.NV21);List<String> focus=p.getSupportedFocusModes();if(focus!=null&&focus.contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE))p.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE);else if(focus!=null&&focus.contains(Camera.Parameters.FOCUS_MODE_CONTINUOUS_VIDEO))p.setFocusMode(Camera.Parameters.FOCUS_MODE_CONTINUOUS_VIDEO);
 c.setParameters(p);Camera.Size z=c.getParameters().getPreviewSize();w=z.width;h=z.height;int rotation=getWindowManager().getDefaultDisplay().getRotation()*90;angle=ci.facing==Camera.CameraInfo.CAMERA_FACING_FRONT?(360-(ci.orientation+rotation)%360)%360:(ci.orientation-rotation+360)%360;c.setDisplayOrientation(angle);fit();c.setPreviewTexture(preview.getSurfaceTexture());c.setErrorCallback((e,c0)->{if(camera==c0)fail("Камера отключилась. Закрой сканер и открой его снова.");});c.startPreview();if(Camera.Parameters.FOCUS_MODE_AUTO.equals(c.getParameters().getFocusMode())){preview.setOnClickListener(v->{try{if(camera==c)c.autoFocus(null);}catch(RuntimeException ignored){}});try{c.autoFocus(null);}catch(RuntimeException ignored){}}
 next(generation,c);
 }catch(Exception e){fail("Не удалось открыть камеру. Закрой другое приложение с камерой или вставь код вручную.");}}
 void next(final int g,final Camera c){if(!active||ended||generation!=g||camera!=c)return;try{c.setOneShotPreviewCallback((data,source)->{if(!active||generation!=g||camera!=source)return;final int width=w,height=h;try{work.execute(()->{String decoded=ScanCodec.readLuma(data,width,height);final boolean ok=ScanCodec.valid(decoded);main.post(()->{if(!active||ended||generation!=g||camera!=c)return;if(ok){ended=true;close();Intent result=new Intent();result.putExtra("passport",decoded);setResult(RESULT_OK,result);finish();}else{if(decoded!=null)tip.setText("Это не код подключения Prism. Покажи QR из раздела «Компаньон» на ПК.");main.postDelayed(()->next(g,c),160);}});});}catch(RejectedExecutionException ignored){}});}catch(RuntimeException e){fail("Камера недоступна. Закрой сканер и введи код вручную.");}}
}
