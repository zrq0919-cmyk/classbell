package cn.rickystudio.classbell;
import java.time.*;
import java.util.*;

/** Attribute only intersection with actual active time. Caller supplies old schedule + frozen assignment snapshot. */
final class SubjectLedger {
    private SubjectLedger(){}
    static Map<String,Long> intersect(long from,long to,int[] plan,String[] slots,LocalDate day,ZoneId zone) {
        Map<String,Long> result=new LinkedHashMap<>();
        if(from>=to || plan==null || slots==null) return result;
        long left=Math.max(from,day.atStartOfDay(zone).toInstant().toEpochMilli());
        long right=Math.min(to,day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli());
        // DST can collapse nonexistent scheduled minutes onto later instants; never attribute an instant twice.
        long accounted=left;
        for(int i=0;i+1<plan.length && accounted<right;i+=2) {
            long start=Math.max(accounted,Schedule.at(day,plan[i],zone));
            long end=Math.min(right,Schedule.at(day,plan[i+1],zone));
            if(end<=start) continue;
            String id=i/2<slots.length && slots[i/2]!=null ? slots[i/2] : SubjectModel.NONE;
            result.put(id,result.getOrDefault(id,0L)+end-start);
            accounted=end;
        }
        return result;
    }
}
