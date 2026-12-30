package cn.rickystudio.classbell;

import java.time.*;
import java.util.*;

public class SubjectModelTest {
    private static int checks;
    private static void eq(Object a,Object b){checks++;if(!Objects.equals(a,b))throw new AssertionError(a+" != "+b);}
    private static void bad(Runnable action){checks++;try{action.run();}catch(IllegalArgumentException expected){return;}throw new AssertionError("expected invalid input");}
    private static long ms(int minutes){return minutes*60000L;}
    public static void main(String[] args){
        SubjectModel m=SubjectModel.decode(null); eq(m.active().size(),0); eq(m.name(""),"未选课");
        String math=m.add("  考研数学 "),eng=m.add("英语二"),uni=m.add("A:🎵/B");
        eq(math,m.add("考研数学"));eq(uni,m.add("a:🎵/b"));bad(()->m.add("\t"));bad(()->m.rename(math,"英语二"));
        m.assign(0,math);m.assign(1,eng);m.assign(2,math);m.assign(3,uni);
        String[] oldSlots=m.slots(4);int[] old={540,580,590,630,840,880,1140,1180};
        m.rename(math,"数学一");eq(m.name(math),"数学一");
        int[] newPlan={480,500,540,580,590,630,841,881};m.remap(old,newPlan);
        eq(Arrays.asList(m.slots(4)),Arrays.asList("",math,eng,math));
        m.archive(math);eq(m.active().containsKey(math),false);eq(m.name(math),"数学一");
        eq(Arrays.asList(m.slots(4)),Arrays.asList("","",eng,""));
        bad(()->m.assign(2,math));
        String persisted=m.encode();
        SubjectModel recovered=SubjectModel.decode(persisted);eq(recovered.encode(),persisted);eq(recovered.name(math),"数学一");
        eq(recovered.add("数学一"),math);eq(recovered.active().size(),3);
        bad(()->SubjectModel.decode("S2\n"));bad(()->SubjectModel.decode("S1\nA:100:invalid"));
        LocalDate day=LocalDate.of(2026,12,30);ZoneId z=ZoneId.of("Asia/Shanghai");
        long zero=day.atStartOfDay(z).toInstant().toEpochMilli();
        Map<String,Long> totals=SubjectLedger.intersect(zero,zero+ms(855),old,oldSlots,day,z);
        eq(totals.get(math),ms(55));eq(totals.get(eng),ms(40));eq(totals.containsKey(uni),false);
        eq(SubjectLedger.intersect(zero+ms(580),zero+ms(590),old,oldSlots,day,z).isEmpty(),true);
        eq(SubjectLedger.intersect(zero+ms(540)-10000,zero+ms(540),old,oldSlots,day,z).isEmpty(),true);
        eq(SubjectLedger.intersect(zero+ms(541),zero+ms(542)+45,old,oldSlots,day,z).get(math),60045L);
        eq(SubjectLedger.intersect(zero,zero+ms(600),old,new String[0],day,z).get(""),ms(50));
        eq(SubjectLedger.intersect(zero,zero+ms(1440),old,null,day,z).size(),0);
        // Cross-day checkpoints: one interval, evaluated exactly once per local date.
        long from=zero+ms(1150),to=zero+ms(1440+550);
        eq(SubjectLedger.intersect(from,to,old,oldSlots,day,z).get(uni),ms(30));
        eq(SubjectLedger.intersect(from,to,old,oldSlots,day.plusDays(1),z).get(math),ms(10));
        // Old snapshots remain independent of future edits; fresh snapshots may use a different subject.
        long cut=zero+ms(555);Map<String,Long> a=SubjectLedger.intersect(zero,cut,old,oldSlots,day,z);
        Map<String,Long> b=SubjectLedger.intersect(cut,zero+ms(580),old,new String[]{eng},day,z);
        eq(a.get(math),ms(15));eq(b.get(eng),ms(25));
        // Ledger rejects reboot / clock jumps via its existing continuity guard; process recreation on same boot is valid.
        eq(UsageLedger.continuous(zero,zero+12000,2000,14000,6,7,z.getId(),z.getId()),false);
        eq(UsageLedger.continuous(zero,zero+24000,2000,14000,7,7,z.getId(),z.getId()),false);
        eq(UsageLedger.continuous(zero,zero+12000,2000,14000,7,7,z.getId(),z.getId()),true);
        // Random checkpoints partition active intervals without overcounting; exact oracle and additive property.
        Random rng=new Random(581);for(int i=0;i<2048;i++) {
            long s=zero+ms(rng.nextInt(1440))+rng.nextInt(60000);
            long end=s+rng.nextInt(12*3600*1000),mid=s+(end-s)/2;
            Map<String,Long> whole=SubjectLedger.intersect(s,end,old,oldSlots,day,z);
            Map<String,Long> l=SubjectLedger.intersect(s,mid,old,oldSlots,day,z),r=SubjectLedger.intersect(mid,end,old,oldSlots,day,z);
            for(String id:oldSlots)eq(whole.getOrDefault(id,0L),l.getOrDefault(id,0L)+r.getOrDefault(id,0L));
            long expected=0,actual=0;
            for(int j=0;j<old.length;j+=2)expected+=Math.max(0,Math.min(end,zero+ms(old[j+1]))-Math.max(s,zero+ms(old[j])));
            for(long n:whole.values())actual+=n;eq(actual,expected);
        }
        System.out.println("PASS "+checks+" subject catalog/assignment/actual-duration checks");
    }
}
