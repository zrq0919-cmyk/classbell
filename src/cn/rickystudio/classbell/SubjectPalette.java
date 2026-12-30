package cn.rickystudio.classbell;
import java.util.*;
/** Subject identity, never duration/order of the currently visible chart, determines its colour. */
final class SubjectPalette {
 static final int[] COLORS={0xff00a6f0,0xffffb000,0xffec5270,0xff25bf87,0xff9665e6,0xffff7936,0xff397dde,0xffb6ce43,0xffdb4cac,0xff22c5c9,0xffb37b50,0xffe6d65a,0xff6754c8,0xffdb443c,0xff4d9752,0xffef9cbd,0xff42a8a8,0xffd186db,0xff82bbfa,0xffeb9e69,0xffc2a4ef,0xff86cb89,0xffbf8640,0xff3776a5};
 static final int UNASSIGNED=0xff959ba5;
 /** Stable catalogue insertion order (including archived IDs), then sorted unknown historic IDs. */
 static Map<String,Integer> assignStable(Collection<String> catalogue,Collection<String> historical){
  LinkedHashSet<String> ids=new LinkedHashSet<>(catalogue);ids.addAll(new TreeSet<>(historical));
  Map<String,Integer> result=new LinkedHashMap<>();Set<Integer> used=new HashSet<>();used.add(UNASSIGNED);
  result.put("",UNASSIGNED);
  for(String id:ids){
   if(id==null||id.isEmpty())continue;
   int start=Math.floorMod(id.hashCode(),COLORS.length),best=0;double bestScore=-1;
   for(int offset=0;offset<COLORS.length;offset++){
    int c=COLORS[(start+offset)%COLORS.length];if(used.contains(c))continue;
    double distance=Double.MAX_VALUE;
    for(int existing:used)distance=Math.min(distance,distance(c,existing));
    // Keep a deterministic pseudo-random preference without sacrificing separation.
    double score=distance*(1.0-offset*.006);
    if(score>bestScore){best=c;bestScore=score;}
   }
   if(best==0)for(int n=0;;n++){
    int h=Math.floorMod(id.hashCode()+n*137,360);int sat=62+Math.floorMod((id.hashCode()>>>8)+n,24);
    int light=47+Math.floorMod((id.hashCode()>>>16)+n*3,19);int candidate=hsl(h,sat/100f,light/100f);
    if(!used.contains(candidate)){best=candidate;break;}
   }
   result.put(id,best);used.add(best);
  }
  return result;
 }
 static Map<String,Integer> assign(Collection<String> ids){Map<String,Integer> all=assignStable(new TreeSet<>(ids),Collections.emptySet());all.keySet().retainAll(ids);return all;}
 static double distance(int a,int b){
  double dr=((a>>16)&255)-((b>>16)&255),dg=((a>>8)&255)-((b>>8)&255),db=(a&255)-(b&255);
  return Math.sqrt(2*dr*dr+4*dg*dg+3*db*db);
 }
 static int hsl(int h,float s,float l){
  float c=(1-Math.abs(2*l-1))*s,x=c*(1-Math.abs((h/60f)%2-1)),m=l-c/2,r=0,g=0,b=0;
  switch(h/60){case 0:r=c;g=x;break;case 1:r=x;g=c;break;case 2:g=c;b=x;break;case 3:g=x;b=c;break;case 4:r=x;b=c;break;default:r=c;b=x;}
  return 0xff000000|Math.round(255*(r+m))<<16|Math.round(255*(g+m))<<8|Math.round(255*(b+m));
 }
}
