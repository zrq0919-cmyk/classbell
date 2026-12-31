package cn.rickystudio.classbell;

/** Minimal queue for the real inspect/postTabCapture code extracted by compare_dock_071.py. */
class QueueFixture {
 static final class SystemClock {static long uptimeMillis(){return 400;}}
 static final class View {
  boolean layout;
  boolean isLaidOut(){return true;}
  boolean isLayoutRequested(){return layout;}
  float getAlpha(){return 1;}
 }
 final QueueFixture source=this;
 View currentBody=new View();
 View getChildAt(int index){return currentBody;}
 int[] geometry(View v){return new int[]{1};}
 int[] prior;
 int revision,requestSerial,captures,retries;
 boolean held,queued,working,dirty=true;
 long attachedAt;
 Runnable pending,capture=()->{};
 boolean stable(){return true;}
 boolean post(Runnable r){if(pending!=null)throw new AssertionError("duplicate job");pending=r;return true;}
 void removeCallbacks(Runnable r){if(pending==r)pending=null;}
 void postDelayed(Runnable r,long ms){throw new AssertionError("warm tab timer");}
 void retryLatest(){retries++;}
 void postInvalidateOnAnimation(){retries++;}
 void refresh(){captures++;working=true;dirty=false;}
 void drain(){Runnable job=pending;pending=null;job.run();}
 static void check(boolean pass){if(!pass)throw new AssertionError("capture scheduling");}
 static void replay(){
  BaseQueue old=new BaseQueue();old.tab.begin(true);old.inspect();check(old.captures==1);
  StudyQueue next=new StudyQueue();next.tab.begin(true);next.inspect();next.inspect();
  check(next.captures==0&&next.pending!=null);next.drain();check(next.captures==1);
  StudyQueue scroll=new StudyQueue();scroll.inspect();check(scroll.captures==1&&scroll.pending==null);
  for(int i=0;i<4;i++){
   StudyQueue tab=new StudyQueue();tab.tab.begin(i!=0);tab.inspect();
   Runnable job=tab.pending;
   if(i==0){tab.cancelTabCapture();tab.inspect();job.run();check(tab.pending!=null);tab.drain();check(tab.captures==1);}
   else {
    if(i==1)tab.revision++;
    if(i==2)tab.currentBody=new View();
    if(i==3)tab.currentBody.layout=true;
    tab.drain();check(tab.retries==1&&tab.captures==0);
   }
  }
  System.out.println("Queue replay: first tab pre-draw calls 1 -> 0, one posted dispatch, immediate scroll, canceled job, revision, body and layout guards passed");
 }
}
