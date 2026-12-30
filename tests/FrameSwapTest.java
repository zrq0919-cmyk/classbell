package cn.rickystudio.classbell;
public class FrameSwapTest{
 static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
 public static void main(String[] args){
  FrameSwap f=new FrameSwap();check(f.front==-1&&f.writable()==0,"first");
  f.publish(0,false);check(f.front==0&&f.writable()==1,"ready");
  int old=f.generation;f.contentChanged();check(f.front==0&&!f.accepts(old,1),"retain valid material and discard stale capture");
  check(f.accepts(f.generation,1)&&f.shouldFade(true),"new stable sheet blends");
  f.publish(1,true);check(f.front==0&&f.incoming==1&&f.writable()==-1,"do not touch either live plane");
  f.contentChanged();check(f.generation==old+2&&f.smoothNext,"rapid update queues latest only");
  check(f.finish()==0&&f.front==1&&f.writable()==0&&f.shouldFade(true),"finish and advance");
  f.publish(0,true);f.finish();check(f.front==0&&!f.smoothNext,"settle");
  f.contentChanged();check(!f.shouldFade(false),"reduce motion");f.publish(1,false);check(f.front==1,"atomic");
  System.out.println("Backdrop frame generation/double-buffer transition regression passed");
 }
}
