package cn.rickystudio.classbell;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.text.style.ReplacementSpan;

/** Equal optical height and center for the ordinal digits and neighboring CJK. */
final class LessonNumberSpan extends ReplacementSpan {
 private final Rect cjk=new Rect(),digits=new Rect();
 @Override public int getSize(Paint p,CharSequence text,int start,int end,Paint.FontMetricsInt fm){
  return LessonRowGeometry.ordinalWidth(p.getTextSize(),p.measureText("00"),p.measureText(text,start,end));
 }
 @Override public void draw(Canvas c,CharSequence text,int start,int end,float x,int top,int y,int bottom,Paint p){
  String n=text.subSequence(start,end).toString();
  p.getTextBounds("第节",0,2,cjk);p.getTextBounds(n,0,n.length(),digits);
  float scale=LessonRowGeometry.ordinalScale(cjk.height(),digits.height());
  float offset=LessonRowGeometry.ordinalOffset(cjk.top,cjk.bottom,digits.top,digits.bottom,scale);
  float left=x+(getSize(p,text,start,end,null)-p.measureText(n))/2f;
  c.save();c.translate(left,y+offset);c.scale(1,scale);c.drawText(n,0,0,p);c.restore();
 }
}
