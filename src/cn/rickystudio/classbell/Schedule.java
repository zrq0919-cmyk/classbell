package cn.rickystudio.classbell;

import java.time.*;
import java.util.Arrays;

final class Schedule {
 static final int IMMINENT=10,DEFAULT_LESSON=45,DEFAULT_BREAK=15;
 static int[] defaultPlan(){return generate(540,3,DEFAULT_LESSON,DEFAULT_BREAK);}
 static final int WAIT=-1, BEFORE=0, IN=1, BREAK=2, DONE=3;
 static final String[] NAMES={"即将上课","上课中","下课中","今日课程已结束"};
 static int[] parse(String line) {
  if(line==null||line.isEmpty())throw new IllegalArgumentException("至少一节课");
  String[] items=line.split(",",-1);if(items.length<2||items.length>48||items.length%2!=0)throw new IllegalArgumentException("一至二十四节课");
  int[] result=new int[items.length];
  for(int i=0;i<items.length;i++){
   result[i]=Integer.parseInt(items[i]);
   if(result[i]<1||result[i]>=1440||i>0&&(result[i]<result[i-1]||i%2==1&&result[i]==result[i-1]))throw new IllegalArgumentException("时间须按顺序，每节下课晚于上课，不能重叠");
  }
  return result;
 }
 static int[] generate(int first,int count,int lessonMinutes,int breakMinutes){
  if(first<1||first>1439||count<1||count>24||lessonMinutes<1||lessonMinutes>1439||breakMinutes<0||breakMinutes>1439)throw new IllegalArgumentException("时间或节数无效");
  long last=(long)first+(long)count*lessonMinutes+(long)(count-1)*breakMinutes;
  if(last>1439)throw new IllegalArgumentException("最后一节超过今日 23:59");
  int[] result=new int[count*2];int cursor=first;for(int i=0;i<count;i++){result[2*i]=cursor;result[2*i+1]=cursor+lessonMinutes;cursor+=lessonMinutes+breakMinutes;}
  return parse(serialize(result));
 }
 static final String[] BLOCK_NAMES={"上午","下午","晚间"};
 static final int[] DEFAULT_STARTS={540,840,1140};
 static int block(int minute){return minute<720?0:minute<1080?1:2;}
 static int[] blockCounts(int[] plan){int[] count=new int[3];for(int i=0;i<plan.length;i+=2)count[block(plan[i])]++;return count;}
 static int[] blockStarts(int[] plan){int[] starts=DEFAULT_STARTS.clone();boolean[] found=new boolean[3];for(int i=0;i<plan.length;i+=2){int b=block(plan[i]);if(!found[b]){starts[b]=plan[i];found[b]=true;}}return starts;}
 static int[] generateBlocks(int[] starts,int[] counts,int lessonMinutes,int breakMinutes){
  if(starts==null||counts==null||starts.length!=3||counts.length!=3||lessonMinutes<1||lessonMinutes>1439||breakMinutes<0||breakMinutes>1439)throw new IllegalArgumentException("时间或节数无效");
  int total=0;for(int count:counts){if(count<0||count>24)throw new IllegalArgumentException("每段课数须为 0–24");total+=count;}
  if(total<1||total>24)throw new IllegalArgumentException("全天总课数须为 1–24");
  int[] result=new int[total*2];int cursor=0;
  for(int b=0;b<3;b++){
   if(counts[b]==0)continue;
   if(starts[b]<1||starts[b]>1439||block(starts[b])!=b)throw new IllegalArgumentException(BLOCK_NAMES[b]+"首节时间不在对应时段");
   int[] section=generate(starts[b],counts[b],lessonMinutes,breakMinutes);
   for(int i=0;i<section.length;i+=2)if(block(section[i])!=b)throw new IllegalArgumentException(BLOCK_NAMES[b]+"第 "+(i/2+1)+" 节开始时间已进入下一时段");
   if(cursor>0&&section[0]<result[cursor-1])throw new IllegalArgumentException(BLOCK_NAMES[b]+"与前一时段存在冲突");
   System.arraycopy(section,0,result,cursor,section.length);cursor+=section.length;
  }
  return parse(serialize(result));
 }
 static String serialize(int[] plan){StringBuilder s=new StringBuilder();for(int m:plan){if(s.length()>0)s.append(',');s.append(m);}return s.toString();}
 static long at(LocalDate day,int minute,ZoneId zone){return day.atTime(minute/60,minute%60).atZone(zone).toInstant().toEpochMilli();}
 static class State {
  final int phase, lesson; final long end,next,edge; final boolean ring;
  final String restLabel;
  State(int phase,int lesson,long end,long next,long edge,boolean ring){this(phase,lesson,end,next,edge,ring,NAMES[BREAK]);}
  State(int phase,int lesson,long end,long next,long edge,boolean ring,String restLabel){this.phase=phase;this.lesson=lesson;this.end=end;this.next=next;this.edge=edge;this.ring=ring;this.restLabel=restLabel;}
  String label(){return phase==WAIT?"等待上课":phase==BREAK?restLabel:NAMES[phase];}
  String alertTitle(){return phase==DONE?NAMES[DONE]:phase==IN?"上课时间到了":phase==BREAK&&!NAMES[BREAK].equals(restLabel)?restLabel:"下课时间到了";}
  String countdownText(){return phase==IN?"距离下课":"距离上课";}
  boolean showCard(){return phase>=BEFORE&&phase<=BREAK;}
 }
 static State state(int[] p,long now,ZoneId z) {
  LocalDate d=Instant.ofEpochMilli(now).atZone(z).toLocalDate();int n=p.length/2;
  long first=at(d,p[0],z),wake=first-1000L*IMMINENT;
  if(now<wake)return new State(WAIT,0,first,wake,0,false);
  for(int i=0;i<n;i++){
   long a=at(d,p[i*2],z),b=at(d,p[i*2+1],z);
   if(now<a){
    long ready=a-1000L*IMMINENT;
    if(now>=ready)return new State(BEFORE,i,a,a,ready,false);
    long oldEnd=at(d,p[i*2-1],z);
    // Only a real gap between different existing plan groups gets a long-rest label.
    // Skipped groups use the destination group; no hard-coded midday alarm or shifted boundary.
    int previousBlock=block(p[(i-1)*2]),nextBlock=block(p[i*2]);
    String rest=previousBlock==nextBlock?NAMES[BREAK]:nextBlock==2?"晚间休息":"午间休息";
    return new State(BREAK,i,a,ready,oldEnd,true,rest);
   }
   if(now<b)return new State(IN,i,b,b,a,true);
  }
  long finish=at(d,p[p.length-1],z);
  long tomorrow=at(d.plusDays(1),p[0],z);
  long next=Math.max(finish+1,tomorrow-1000L*IMMINENT);
  // At midnight, refresh calendar state even when the next class isn't imminent.
  next=Math.min(next,d.plusDays(1).atStartOfDay(z).toInstant().toEpochMilli());
  return new State(DONE,n,0,next,finish,true);
 }
}
