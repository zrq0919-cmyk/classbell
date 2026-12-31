package cn.rickystudio.classbell;
import android.graphics.*;
/** Soft outer shadow drawn inside a measured expanded area, never clipped by a glass shell's bounds. */
final class GlassShadow {
 Bitmap bitmap;int width,height,pad;
 void prepare(int w,int h,int p,boolean night,float density){
  if(w<=0||h<=0||p<=0)return;if(bitmap!=null&&width==w&&height==h&&pad==p)return;
  width=w;height=h;pad=p;bitmap=Bitmap.createBitmap(w+2*p,h+2*p,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(bitmap);Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG);
  // The blur radius and vertical offset leave a real transparent margin around all sides.
  float dy=Math.min(1.5f*ImmersiveGeometry.SCALE*density,p*.12f),blur=Math.min(4f*ImmersiveGeometry.SCALE*density,p*.30f);RectF shell=new RectF(p,p,p+w,p+h),shifted=new RectF(shell);shifted.offset(0,dy);
  brush.setColor(0x24000000);brush.setMaskFilter(new BlurMaskFilter(Math.max(1,blur),BlurMaskFilter.Blur.NORMAL));canvas.drawRoundRect(shifted,h/2f,h/2f,brush);
  brush.setMaskFilter(null);brush.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));canvas.drawRoundRect(shell,h/2f,h/2f,brush);brush.setXfermode(null);
 }
 void draw(Canvas c,float x,float y,float sx,float sy){if(bitmap==null)return;c.save();c.translate(x+width/2f,y+height/2f);c.scale(sx,sy);c.translate(-width/2f,-height/2f);c.drawBitmap(bitmap,-pad,-pad,null);c.restore();}
}
