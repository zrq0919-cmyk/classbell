package cn.rickystudio.classbell;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.Button;
import android.widget.ScrollView;

/** One bounded, immutable strip of the real scrolling content for a sheet's
 * footer. No screenshot of the dialog, no recursion through the footer.
 * The same strip is drawn behind both controls and sampled by their lenses. */
final class SheetBackdrop {
 final AppSheet sheet;
 final Paint image=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
 final RectF destination=new RectF();
 Bitmap frame; int lastScroll=Integer.MIN_VALUE,lastX,lastY,lastW,lastH;
 boolean dirty=true;
 ViewTreeObserver observer;
 final ViewTreeObserver.OnPreDrawListener pre=()->{refresh();return true;};
 SheetBackdrop(AppSheet sheet){
  this.sheet=sheet;
  sheet.panel.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
   public void onViewAttachedToWindow(View v){observer=v.getViewTreeObserver();observer.addOnPreDrawListener(pre);dirty=true;}
   public void onViewDetachedFromWindow(View v){if(observer!=null&&observer.isAlive())observer.removeOnPreDrawListener(pre);observer=null;clear();}
  });
 }
 void invalidate(){dirty=true;sheet.panel.invalidate();}
 static SheetGlass material(Button button){
  if(button==null)return null;
  Drawable bg=button.getBackground();
  if(bg instanceof RippleDrawable){
   Drawable child=((RippleDrawable)bg).getDrawable(0);
   if(child instanceof SheetGlass)return (SheetGlass)child;
  }
  return null;
 }
 void clear(){
  if(frame==null)return;
  frame=null;lastScroll=Integer.MIN_VALUE;dirty=true;
  bind(sheet.secondary);bind(sheet.primary);
 }
 void bind(Button button){
  SheetGlass glass=material(button);if(glass==null)return;
  if(frame==null)glass.setBackdrop(null,0,0,1,1);
  else glass.setBackdrop(frame,lastX-sheet.footer.getLeft()-button.getLeft(),
    lastY-sheet.footer.getTop()-button.getTop(),(float)lastW/frame.getWidth(),(float)lastH/frame.getHeight());
 }
 // Called once from the panel's drawChild, immediately before the footer.
 // The footer remains logically separate from the scroll view and never
 // participates in the source. Its ordinary measured viewport, hit testing,
 // IME clearance and final scroll position are unchanged.
 void refresh(){
  if(Build.VERSION.SDK_INT<33||!sheet.panel.isHardwareAccelerated()||sheet.wheelBody||
    sheet.error.getVisibility()==View.VISIBLE||sheet.scroll.getChildCount()!=1||
    sheet.footer.getHeight()<=0){clear();return;}
  ScrollView scroll=sheet.scroll;View content=scroll.getChildAt(0);
  if(content.getHeight()<=scroll.getHeight()){clear();return;}
  // A small footer strip plus refraction padding, clipped inside this sheet.
  int pad=sheet.owner.dp(28);
  int x=Math.max(0,sheet.footer.getLeft()-pad),y=Math.max(0,sheet.footer.getTop()-pad);
  int w=Math.min(sheet.panel.getWidth(),sheet.footer.getRight()+pad)-x;
  int h=Math.min(sheet.panel.getHeight(),sheet.footer.getBottom()+pad)-y;
  int sy=scroll.getScrollY();
  if(w<=0||h<=0){clear();return;}
  boolean moving=sheet.host!=null&&sheet.host.deck.to!=null;
  // Avoid a second content capture on each nested slide frame; retain the
  // last stable sample if geometry matches, then refresh upon settlement.
  if(!moving&&(frame==null||dirty||sy!=lastScroll||x!=lastX||y!=lastY||w!=lastW||h!=lastH)){
   try{
    // Half-resolution optical sampling limits each new frame to a narrow
    // fraction of a screen. Do not mutate a bitmap already in a GPU display list.
    Bitmap next=Bitmap.createBitmap(Math.max(1,(w+1)/2),Math.max(1,(h+1)/2),Bitmap.Config.ARGB_8888);
    Canvas c=new Canvas(next);c.drawColor(sheet.owner.cardColor);
    c.scale((float)next.getWidth()/w,(float)next.getHeight()/h);c.translate(-x,-y);
    // Actual content coordinates, including scroll and translated body.
    float left=scroll.getLeft()+content.getLeft()-scroll.getScrollX();
    float top=scroll.getTop()+scroll.getTranslationY()+content.getTop()-sy;
    c.save();c.clipRect(scroll.getLeft(),y,scroll.getRight(),y+h);
    c.translate(left,top);content.draw(c);c.restore();
    frame=next;lastX=x;lastY=y;lastW=w;lastH=h;lastScroll=sy;dirty=false;
    bind(sheet.secondary);bind(sheet.primary);sheet.panel.invalidate();
   }catch(RuntimeException|OutOfMemoryError e){clear();return;}
  }
 }
 void beforeFooter(Canvas target){
  if(frame==null||!target.isHardwareAccelerated())return;
  ScrollView scroll=sheet.scroll;
  int x=lastX,y=lastY,w=lastW,h=lastH;
  int pad=sheet.owner.dp(28);
  if(x!=Math.max(0,sheet.footer.getLeft()-pad)||y!=Math.max(0,sheet.footer.getTop()-pad))return;
  // Only the region below the real scroll viewport is extended behind the
  // fixed button row. Avoid painting over the already drawn sharp content.
  int extension=Math.max(y,scroll.getBottom()+Math.round(scroll.getTranslationY()));
  if(extension>=y+h)return;
  int save=target.save();target.clipRect(x,extension,x+w,y+h);
  destination.set(x,y,x+w,y+h);target.drawBitmap(frame,null,destination,image);target.restoreToCount(save);
 }
}
