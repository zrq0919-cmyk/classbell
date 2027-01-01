package cn.rickystudio.classbell;
import android.graphics.*;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;

/** Static neutral optical buttons use the existing cached card material. */
final class SheetActionButton extends ElasticButton {
 static final int BACK=1,PLUS=2,MINUS=3;
 final Main owner;final Paint iconPaint=new Paint(Paint.ANTI_ALIAS_FLAG);final Path iconPath=new Path();
 int icon;
 SheetActionButton(Main c){super(c);owner=c;iconPaint.setStyle(Paint.Style.STROKE);iconPaint.setStrokeCap(Paint.Cap.ROUND);iconPaint.setStrokeJoin(Paint.Join.ROUND);}
 void setIcon(int icon,String label){this.icon=icon;setText("");setContentDescription(label);setPadding(0,0,0,0);invalidate();}
 void setLabel(String label){icon=0;setText(label);setContentDescription(label);owner.styleCapsuleText(this);invalidate();}
 void neutralGlass(boolean circle){
  SheetGlass glass=new SheetGlass(owner,owner.night,false,DockStyle.actionFill(false,owner.night),owner.cardColor,circle);
  // The directory's neutral center keeps the same optical density even when empty.
  // Button enabled state still governs input and accessibility.
  glass.keepMaterialWhenDisabled=!circle;
  setBackground(new RippleDrawable(ColorStateList.valueOf(owner.night?0x36ffffff:0x20000000),glass,new DockSilhouette.Chip(0xffffffff,circle)));
  setBackgroundTintList(null);setTextColor(owner.fg);setElevation(0);setStateListAnimator(null);if(circle)setPadding(0,0,0,0);
 }
 @Override protected void onDraw(Canvas c){super.onDraw(c);if(icon==0)return;
  float cx=getWidth()*.5f,cy=getHeight()*.5f,d=owner.getResources().getDisplayMetrics().density;
  iconPaint.setColor(owner.fg);iconPaint.setAlpha(isEnabled()?255:115);iconPaint.setStrokeWidth(2.4f*d);
  if(icon==BACK){iconPath.rewind();iconPath.moveTo(cx+4*d,cy-8*d);iconPath.lineTo(cx-4*d,cy);iconPath.lineTo(cx+4*d,cy+8*d);c.drawPath(iconPath,iconPaint);}
  else {c.drawLine(cx-8*d,cy,cx+8*d,cy,iconPaint);if(icon==PLUS)c.drawLine(cx,cy-8*d,cx,cy+8*d,iconPaint);}
 }
}
