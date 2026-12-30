package cn.rickystudio.classbell;
import android.content.Context;
import android.view.View;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
/** Two independent glass surfaces, same material/height/icon style. Right timer remains labeled. */
final class SplitDock extends LinearLayout {
 final GlassDock left,right;
 SplitDock(Context context,ScrollView source,boolean dark,int page,int previous,int accent,int fg,int muted,GlassDock.OnTab action){
  super(context);setOrientation(HORIZONTAL);setGravity(Gravity.CENTER_VERTICAL);setClipChildren(false);setClipToPadding(false);setElevation(0);setOutlineProvider(null);
  left=new GlassDock(context,source,dark,ImmersiveGeometry.leftIndex(page),ImmersiveGeometry.leftIndex(previous),accent,fg,muted,new String[]{"课表","设置","统计"},new int[]{0,1,3},i->action.select(ImmersiveGeometry.LEFT_PAGES[i]));
  right=new GlassDock(context,source,dark,ImmersiveGeometry.rightIndex(page),ImmersiveGeometry.rightIndex(previous),accent,fg,muted,new String[]{"计时"},new int[]{2},i->action.select(2));
  LayoutParams l=new LayoutParams(0,dp(ImmersiveGeometry.HEIGHT),1);l.rightMargin=dp(ImmersiveGeometry.GAP);addView(left,l);addView(right,new LayoutParams(dp(ImmersiveGeometry.HEIGHT),dp(ImmersiveGeometry.HEIGHT)));
 }
 int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 void pageContentChanged(View body,boolean dark,int page,int accent,int fg,int muted){left.pageContentChanged(body,dark,ImmersiveGeometry.leftIndex(page),accent,fg,muted);right.pageContentChanged(body,dark,ImmersiveGeometry.rightIndex(page),accent,fg,muted);}
 void requestBackdrop(){left.requestBackdrop();right.requestBackdrop();}
}
