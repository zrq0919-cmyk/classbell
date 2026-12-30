package cn.rickystudio.classbell;
import java.time.*;
import java.util.*;
public class HistoryTotalsTest {
 static int n;
 static void eq(Object a,Object b){n++;if(!Objects.equals(a,b))throw new AssertionError(a+" != "+b);}
 public static void main(String[] args){
  String math=UUID.randomUUID().toString(),eng=UUID.randomUUID().toString();
  Map<String,Object> old=new HashMap<>();
  old.put("usage.subject.2026-10-01."+math,43200000L);
  old.put("usage.subject.2026-11-01."+math,43200000L);
  old.put("usage.subject.2026-12-01."+math,21600000L);
  old.put("usage.subject.2026-10-01."+eng,3600000L);
  old.put("usage.subject.2026-11-01.",60000L); // unassigned but real class duration
  old.put("usage.subject.2026-11-02."+eng,-5L);
  old.put("usage.subject.2026-11-31."+eng,111L);
  old.put("usage.subject.2026-11-01.bad",111L);
  old.put("usage.subject.2026-11-03."+eng,"3600000");
  old.put("usage.anchor.subjects",math+","+eng);
  old.put("usage.day.2026-10-01",86400000L);
  old.put("usage.day.2026-11-01",86400000L);
  old.put("usage.day.2026-12-01",3600000L);
  old.put("usage.day.2026-12-02",-1L);
  old.put("usage.day.2026-11-31",1L);
  Map<String,Object> copy=new HashMap<>(old);
  Map<String,Long> data=HistoryTotals.subjects(old);
  eq(data.size(),3);eq(data.get(math),108000000L);eq(data.get(eng),3600000L);eq(data.get(""),60000L);
  eq(HistoryTotals.timer(old),176400000L);
  eq(old,copy);eq(HistoryTotals.plus(Long.MAX_VALUE,999),Long.MAX_VALUE);eq(HistoryTotals.plus(-5,2),2L);
  eq(HistoryTotals.subjects(Collections.emptyMap()).size(),0);eq(HistoryTotals.timer(Collections.emptyMap()),0L);
  System.out.println("PASS "+n+" history totals checks");
 }
}
