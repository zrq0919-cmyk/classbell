package cn.rickystudio.classbell;
import java.time.LocalDate;
import java.util.*;
/** Sum actual persisted daily durations without the daily ceiling across multiple dates.
 * Legacy timer use and subject learning duration have different meanings and never merge.
 */
final class HistoryTotals {
 static final String DAY="usage.day.",SUBJECT="usage.subject.";
 private HistoryTotals(){}
 static long plus(long a,long b){a=Math.max(0,a);b=Math.max(0,b);return Long.MAX_VALUE-a<b?Long.MAX_VALUE:a+b;}
 static boolean day(String date){try{return date.length()==10&&LocalDate.parse(date).toString().equals(date);}catch(RuntimeException invalid){return false;}}
 static boolean id(String value){try{return value.isEmpty()||UUID.fromString(value).toString().equals(value);}catch(RuntimeException invalid){return false;}}
 static void add(Map<String,Long> result,String id,long amount){if(amount>0&&id(id))result.put(id,plus(result.getOrDefault(id,0L),amount));}
 static long amount(Object value){return value instanceof Long?Math.min(UsageLedger.DAY_MS,Math.max(0,(Long)value)):0;}
 static Map<String,Long> subjects(Map<String,?> data){
  Map<String,Long> result=new TreeMap<>();
  for(Map.Entry<String,?> entry:data.entrySet()){
   String key=entry.getKey();int split=SUBJECT.length()+10;
   if(!key.startsWith(SUBJECT)||key.length()<=split||key.charAt(split)!='.'||!day(key.substring(SUBJECT.length(),split)))continue;
   add(result,key.substring(split+1),amount(entry.getValue()));
  }
  return result;
 }
 static long timer(Map<String,?> data){
  long result=0;
  for(Map.Entry<String,?> entry:data.entrySet())if(entry.getKey().startsWith(DAY)&&day(entry.getKey().substring(DAY.length())))
   result=plus(result,amount(entry.getValue()));
  return result;
 }
}
