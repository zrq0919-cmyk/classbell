package cn.rickystudio.classbell;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.text.style.ReplacementSpan;

/** Keep the original monospace digits, centered vertically on neighboring CJK ink. */
final class LessonNumberSpan extends ReplacementSpan {
 private final Rect cjk=new Rect(),digits=new Rect();
 private final Paint numberPaint=new Paint();
 private Paint number(Paint p){numberPaint.set(p);numberPaint.setTypeface(Typeface.MONOSPACE);return numberPaint;}
 @Override public int getSize(Paint p,CharSequence text,int start,int end,Paint.FontMetricsInt fm){
  Paint np=number(p);return LessonRowGeometry.ordinalWidth(p.getTextSize(),np.measureText("00"),np.measureText(text,start,end));
 }
 @Override public void draw(Canvas c,CharSequence text,int start,int end,float x,int top,int y,int bottom,Paint p){
  String n=text.subSequence(start,end).toString();
  p.getTextBounds("第节",0,2,cjk);Paint np=number(p);np.getTextBounds(n,0,n.length(),digits);
  float offset=LessonRowGeometry.ordinalOffset(cjk.top,cjk.bottom,digits.top,digits.bottom);
  float left=x+(getSize(p,text,start,end,null)-np.measureText(n))/2f;
  c.drawText(n,left,y+offset,np);
 }
}
