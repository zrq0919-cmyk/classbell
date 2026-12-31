package cn.rickystudio.classbell;
import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Canvas counterpart of prism_split.agsl's shellEdge; sampled once, not per
 * frame. Press scales the finished outline; the timer remains a true circle. */
final class DockSilhouette {
 static final int N=32;
 static final float[] U=new float[N+1],V=new float[N+1];
 static {
  for(int i=0;i<=N;i++) {
   double u=Math.sin(i*Math.PI/(2*N));
   U[i]=(float)u;V[i]=(float)Math.sqrt(Math.max(0,1-u*u*(1-Math.pow(1-u,8))));
  }
 }
 static void add(Path p,float x,float y,float w,float h,float sx,float sy,boolean circle){
  if(w<=0||h<=0)return;
  float cx=x+w*.5f,cy=y+h*.5f,hw=w*.5f*sx,b=h*.5f*sy;
  if(circle){p.addOval(cx-hw,cy-b,cx+hw,cy+b,Path.Direction.CW);return;}
  float a=Math.min(w*.5f,h*.55f)*sx,left=cx-hw+a,right=cx+hw-a;
  p.moveTo(left,cy-b);p.lineTo(right,cy-b);
  for(int i=1;i<=N;i++)p.lineTo(right+a*U[i],cy-b*V[i]);
  for(int i=N-1;i>=0;i--)p.lineTo(right+a*U[i],cy+b*V[i]);
  p.lineTo(left,cy+b);
  for(int i=1;i<=N;i++)p.lineTo(left-a*U[i],cy+b*V[i]);
  for(int i=N-1;i>=0;i--)p.lineTo(left-a*U[i],cy-b*V[i]);
  p.close();
 }
 static final class Chip extends Drawable {
  final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);final Path path=new Path();final boolean circle;
  Chip(int color,boolean circle){paint.setColor(color);this.circle=circle;}
  @Override protected void onBoundsChange(Rect b){path.rewind();add(path,b.left,b.top,b.width(),b.height(),1,1,circle);}
  @Override public void draw(Canvas c){c.drawPath(path,paint);}
  @Override public void setAlpha(int a){paint.setAlpha(a);invalidateSelf();}
  @Override public void setColorFilter(ColorFilter f){paint.setColorFilter(f);invalidateSelf();}
  @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
 }
}
