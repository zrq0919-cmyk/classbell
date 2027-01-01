package cn.rickystudio.classbell;

import android.graphics.*;
import android.os.Build;
import android.view.*;
import android.widget.*;

/**
 * Ordinary sheets only. One viewport, one accessible fixed heading; the original footer
 * remains a sibling outside this view. A narrow blur has a hard lower edge, not a fade.
 */
final class SheetScrollSurface extends FrameLayout {
 final Main owner;
 final ScrollView scroll;
 final TextView title;
 final LinearLayout content;
 final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
 final int insetTop,gap,fadeDepth;
 int fadeColor,fadeSpan;
 LinearGradient fade,headerBevel;
 int headerBevelDepth;boolean headerBevelNight;
 HeaderNode node;
 TinyBlur legacy;
 boolean headerGesture;

 SheetScrollSurface(Main c,ScrollView s,TextView t,View rows,int top){
  super(c);owner=c;scroll=s;title=t;insetTop=top;gap=c.dp(SheetGeometry.HEADER_GAP);fadeDepth=c.dp(16);
  setClipChildren(true);setClipToPadding(true);
  content=new LinearLayout(c);content.setOrientation(LinearLayout.VERTICAL);
  // The spacer reserves exactly the same geometry as the visible heading, even with
  // wrapped text or large system fonts, without a duplicate accessibility node.
  View spacer=new View(c){
   @Override protected void onMeasure(int w,int h){
    title.measure(w,MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED));
    setMeasuredDimension(MeasureSpec.getSize(w),bandHeight());
   }
  };
  spacer.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  content.addView(spacer,new LinearLayout.LayoutParams(-1,-2));content.addView(rows,new LinearLayout.LayoutParams(-1,-2));
  scroll.addView(content,new ScrollView.LayoutParams(-1,-2));addView(scroll,new FrameLayout.LayoutParams(-1,-2));
  LayoutParams tp=new LayoutParams(-1,-2);tp.topMargin=insetTop;addView(title,tp);
  scroll.setOnScrollChangeListener((v,x,y,ox,oy)->invalidate());
 }
 int bandHeight(){return insetTop+title.getMeasuredHeight()+gap;}
 void gutters(int l,int r){
  for(View v:new View[]{scroll,title}){
   LayoutParams p=(LayoutParams)v.getLayoutParams();p.leftMargin=l;p.rightMargin=r;v.setLayoutParams(p);
  }
 }
 @Override public boolean dispatchTouchEvent(MotionEvent e){
  int a=e.getActionMasked();
  if(a==MotionEvent.ACTION_DOWN)headerGesture=e.getY()<bandHeight();
  if(!headerGesture)return super.dispatchTouchEvent(e);
  // A drag starting on the chrome should still scroll, but must never activate a hidden row.
  MotionEvent copy=MotionEvent.obtain(e);copy.offsetLocation(-scroll.getLeft(),-scroll.getTop());
  scroll.onTouchEvent(copy);copy.recycle();
  if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL)headerGesture=false;
  return true;
 }
 @Override public void onDescendantInvalidated(View child,View target){
  super.onDescendantInvalidated(child,target);
  if(child==scroll&&scroll.getScrollY()>0)invalidate();
 }
 @Override protected boolean drawChild(Canvas c,View child,long drawingTime){
  if(child==title){paintEdges(c,drawingTime);}
  return super.drawChild(c,child,drawingTime);
 }
 private void paintEdges(Canvas c,long drawingTime){
  int w=getWidth(),h=getHeight(),band=Math.min(h,bandHeight());
  if(w<1||band<1)return;
  int clip=c.save();c.clipRect(0,0,w,band);c.drawColor(owner.cardColor);
  if(scroll.getScrollY()>0){
   // API31+ references the ScrollView's existing display list, not a window screenshot.
   // The RenderEffect output, including its extra source padding, is only header-sized.
   if(Build.VERSION.SDK_INT>=31&&c.isHardwareAccelerated()){
    if(node==null)node=new HeaderNode(owner.dp(9));node.draw(c,this,w,band,drawingTime);
   }else{
    if(legacy==null)legacy=new TinyBlur();legacy.draw(c,this,w,band);
   }
   paint.setColor((owner.night?0x78000000:0x6e000000)|(owner.cardColor&0xffffff));c.drawRect(0,0,w,band,paint);
  }
  c.restoreToCount(clip);
  // Static glass bevel only. A narrow recessed dark shoulder, broad soft
  // highlight and fine outer lip give depth without fading the content into
  // the header. The frosted safe zone still ends abruptly at its lower edge.
  if(scroll.getScrollY()>0){
  int depth=Math.min(band,Math.max(1,owner.dp(4)));
  if(headerBevel==null||headerBevelDepth!=depth||headerBevelNight!=owner.night){
   headerBevelDepth=depth;headerBevelNight=owner.night;
   int[] stops=owner.night?new int[]{0x00000000,0x21000000,0x25ffffff,0x50ffffff,0x15ffffff,0x2e000000}:
     new int[]{0x00000000,0x13000000,0x2cc9d1dc,0x9effffff,0x40ffffff,0x24000000};
   headerBevel=new LinearGradient(0,0,0,depth,stops,new float[]{0f,.25f,.48f,.65f,.84f,1f},Shader.TileMode.CLAMP);
  }
  int edgeSave=c.save();c.translate(0,band-depth);paint.setColor(Color.WHITE);
  float reveal=SheetGeometry.edgeReveal(scroll.getScrollY(),owner.dp(SheetGeometry.EDGE_REVEAL));paint.setAlpha(Math.round(255*reveal));paint.setShader(headerBevel);
  c.drawRect(0,0,w,depth,paint);paint.setShader(null);paint.setAlpha(255);c.restoreToCount(edgeSave);
  }
  // Only the lower scroll boundary fades; release the fade at the last item.
  int span=SheetGeometry.bottomFadeSpan(h,band,content.getHeight(),scroll.getScrollY(),fadeDepth);
  if(span>0){
   int card=owner.cardColor;
   if(span!=fadeSpan||fade==null||card!=fadeColor){
    fadeSpan=span;fadeColor=card;int rgb=card&0xffffff;
    // Soft endpoints, a gentle midtone slope; identical anchored viewport.
    fade=new LinearGradient(0,0,0,span,new int[]{rgb,0x07000000|rgb,0x1b000000|rgb,0x37000000|rgb,0x5a000000|rgb,0x80000000|rgb,0xa5000000|rgb,0xc8000000|rgb,0xe4000000|rgb,0xf8000000|rgb,card},new float[]{0f,.1f,.2f,.3f,.4f,.5f,.6f,.7f,.8f,.9f,1f},Shader.TileMode.CLAMP);
   }
   int mark=c.save();c.translate(0,h-span);paint.setColor(Color.WHITE);paint.setShader(fade);
   c.drawRect(0,0,w,span,paint);paint.setShader(null);c.restoreToCount(mark);
  }
 }
 private void recordRows(Canvas canvas,long time){super.drawChild(canvas,scroll,time);}
 @Override protected void onDetachedFromWindow(){
  super.onDetachedFromWindow();if(node!=null){node.close();node=null;}legacy=null;
 }
 /** Kept separate so API 26–30 never resolve RenderEffect. */
 private static final class HeaderNode{
  final RenderNode strip=new RenderNode("ClassBell sheet header only");final int radius;
  HeaderNode(int r){radius=Math.max(1,r);strip.setRenderEffect(RenderEffect.createBlurEffect(radius,radius,Shader.TileMode.CLAMP));}
  void draw(Canvas canvas,SheetScrollSurface s,int w,int header,long time){
   int h=Math.min(s.getHeight(),header+3*radius);strip.setPosition(0,0,w,h);
   RecordingCanvas rec=strip.beginRecording(w,h);
   try{rec.drawColor(s.owner.cardColor);rec.clipRect(0,0,w,h);s.recordRows(rec,time);}
   finally{strip.endRecording();}
   canvas.drawRenderNode(strip);
  }
  void close(){strip.discardDisplayList();}
 }
 /** API 26–30/software only: tiny strip, no full-page bitmap or continuous frame callback. */
 private static final class TinyBlur{
  final HazeKernel kernel=new HazeKernel();final Paint bitmapPaint=new Paint(Paint.FILTER_BITMAP_FLAG);
  Bitmap image;final RectF bounds=new RectF();final Canvas target=new Canvas();
  void draw(Canvas c,SheetScrollSurface s,int w,int band){
   int h=Math.min(s.getHeight(),band+s.owner.dp(20));
   // More consistent blur radius across densities. Never exceed 128 pixels of sample width.
   int down=Math.max(Math.max(4,s.owner.dp(4)),(w+127)/128),bw=(w+down-1)/down,bh=(h+down-1)/down;
   if(image==null||image.getWidth()!=bw||image.getHeight()!=bh)image=Bitmap.createBitmap(bw,bh,Bitmap.Config.ARGB_8888);
   image.eraseColor(s.owner.cardColor);target.setBitmap(image);
   int save=target.save();
   try{
    target.scale(bw/(float)w,bh/(float)h);target.translate(s.scroll.getLeft(),-s.scroll.getScrollY());
    s.content.draw(target);
   }catch(IllegalArgumentException unsupportedHardwareBitmap){return;}
   finally{target.restoreToCount(save);target.setBitmap(null);}
   int radius=Math.max(1,Math.min(6,Math.round(s.owner.dp(8)/(float)down)));
   int[] a=kernel.prepare(bw,bh,radius);image.getPixels(a,0,bw,0,0,bw,bh);
   if(!HazeKernel.opaqueConstant(a)){kernel.filter(()->true);image.setPixels(a,0,bw,0,0,bw,bh);}
   bounds.set(0,0,w,h);c.drawBitmap(image,null,bounds,bitmapPaint);
  }
 }
}
