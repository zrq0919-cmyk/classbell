package cn.rickystudio.classbell;
import android.graphics.*;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;

/** Static neutral optical buttons use the existing cached card material. */
final class SheetActionButton extends ElasticButton {
 static final int BACK=1,PLUS=2,MINUS=3;
 final Main owner;final Paint iconPaint=new Paint(Paint.ANTI_ALIAS_FLAG);final Path iconPath=new Path();
 int icon;
 static final android.animation.ArgbEvaluator COMMIT_TEXT=new android.animation.ArgbEvaluator();
 CommitMaterial commitMaterial;android.animation.ValueAnimator commitAnimator;float commitProgress;boolean dirty;
 SheetActionButton(Main c){super(c);owner=c;iconPaint.setStyle(Paint.Style.STROKE);iconPaint.setStrokeCap(Paint.Cap.ROUND);iconPaint.setStrokeJoin(Paint.Join.ROUND);}
 void setIcon(int icon,String label){this.icon=icon;setText("");setContentDescription(label);setPadding(0,0,0,0);invalidate();}
 void setLabel(String label){icon=0;setText(label);setContentDescription(label);owner.styleCapsuleText(this);invalidate();}
 void enableCommitColor(){
  SheetGlass gray=new SheetGlass(owner,owner.night,false,DockStyle.actionFill(false,owner.night),owner.cardColor);
  SheetGlass blue=new SheetGlass(owner,owner.night,true,DockStyle.actionFill(true,owner.night),owner.cardColor);
  commitMaterial=new CommitMaterial(gray,blue);
  setBackground(new RippleDrawable(ColorStateList.valueOf(owner.night?0x36ffffff:0x20000000),commitMaterial,new DockSilhouette.Chip(0xffffffff,false)));
  setBackgroundTintList(null);owner.styleCapsuleText(this);showCommitProgress(0);
 }
 void showCommitProgress(float p){
  commitProgress=p;if(commitMaterial!=null){commitMaterial.progress(p);setTextColor((Integer)COMMIT_TEXT.evaluate(p,DockStyle.actionText(false,owner.night),DockStyle.actionText(true,owner.night)));}
 }
 void setDirty(boolean changed){
  if(commitMaterial==null||dirty==changed)return;dirty=changed;
  if(commitAnimator!=null){commitAnimator.cancel();commitAnimator=null;}
  float target=changed?1:0;
  if(!isAttachedToWindow()||!android.animation.ValueAnimator.areAnimatorsEnabled()){showCommitProgress(target);return;}
  commitAnimator=android.animation.ValueAnimator.ofFloat(commitProgress,target);commitAnimator.setDuration(180);commitAnimator.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
  commitAnimator.addUpdateListener(a->showCommitProgress((Float)a.getAnimatedValue()));commitAnimator.start();
 }
 @Override protected void onDetachedFromWindow(){if(commitAnimator!=null){commitAnimator.cancel();commitAnimator=null;}if(commitMaterial!=null)showCommitProgress(dirty?1:0);super.onDetachedFromWindow();}
 static final class CommitMaterial extends android.graphics.drawable.LayerDrawable{
  final SheetGlass gray,blue;float progress;
  CommitMaterial(SheetGlass g,SheetGlass b){super(new android.graphics.drawable.Drawable[]{g,b});gray=g;blue=b;progress(0);}
  void progress(float p){progress=p;blue.setAlpha(Math.round(p*255));invalidateSelf();}
  @Override public void draw(Canvas c){if(progress<1)gray.draw(c);if(progress>0)blue.draw(c);}
 }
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
