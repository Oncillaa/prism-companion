package com.toha.prismcompanion;
import android.content.Context;
import android.graphics.*;
import android.view.View;
// Decorative orbit never substitutes for live data, and uses no perpetual animation.
final class StudioViews {
 static final class Orbit extends View{
  final Paint p=new Paint(1); Orbit(Context c){super(c);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
  protected void onDraw(Canvas c){float w=getWidth(),h=getHeight(),r=Math.min(w*.49f,h*.43f);if(r<=0)return;float x=w*.5f,y=h*.49f;
   p.setStyle(Paint.Style.FILL);p.setShader(new RadialGradient(x,y,r,new int[]{0x3879b7d1,0x2232536c,0x000a1119},null,Shader.TileMode.CLAMP));c.drawCircle(x,y,r,p);p.setShader(null);
   p.setStrokeWidth(Math.max(1,w*.0045f));p.setStyle(Paint.Style.STROKE);p.setColor(0x7779b7d1);c.drawArc(x-r,y-r,x+r,y+r,227,71,false,p);p.setColor(0x66a4d6e0);c.drawArc(x-r*.85f,y-r*.85f,x+r*.85f,y+r*.85f,9,101,false,p);p.setColor(0x299ec2d4);c.drawCircle(x,y,r*.85f,p);
   p.setStyle(Paint.Style.FILL);p.setColor(0xffa4d6e0);c.drawCircle(x+r*.75f,y-r*.64f,w*.014f,p);p.setColor(0xffe8bc83);c.drawCircle(x-r*.83f,y+r*.37f,w*.01f,p);
  }
 }
 static final class Trace extends View {
  final Paint p=new Paint(1); final float[] values=new float[32];int n;Trace(Context c){super(c);setContentDescription("График последних измерений FPS");setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
  void clear(){n=0;invalidate();}
  void push(float f){if(n==32){System.arraycopy(values,1,values,0,31);n--;}values[n++]=f;invalidate();}
  protected void onDraw(Canvas c){float w=getWidth(),h=getHeight();p.setStrokeWidth(Math.max(1,getResources().getDisplayMetrics().density));p.setColor(0x389ec2d4);for(int i=1;i<=3;i++)c.drawLine(1,h*i/4,w-1,h*i/4,p);
   float high=30;for(int i=0;i<n;i++)if(Float.isFinite(values[i]))high=Math.max(high,values[i]);boolean active=false;Path path=new Path();float lastX=0,lastY=0;
   for(int i=0;i<n;i++){float v=values[i];if(!Float.isFinite(v)){active=false;continue;}float x=2+(w-4)*(32-n+i)/31f,y=3+(h-6)*(1-Math.max(0,v)/high);if(active)path.lineTo(x,y);else path.moveTo(x,y);lastX=x;lastY=y;active=true;}
   p.setColor(0xffa4d6e0);p.setStrokeWidth(1.7f*getResources().getDisplayMetrics().density);p.setStyle(Paint.Style.STROKE);p.setStrokeJoin(Paint.Join.ROUND);c.drawPath(path,p);p.setStyle(Paint.Style.FILL);if(n>0&&Float.isFinite(values[n-1]))c.drawCircle(lastX,lastY,p.getStrokeWidth()*1.4f,p);
  }
 }
}
