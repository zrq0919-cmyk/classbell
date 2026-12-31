package cn.rickystudio.classbell;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.*;

/** On-device course directory + current slot assignments. IDs, not titles, are used in statistics. */
final class SubjectModel {
    static final String NONE = "";
    String loadedRefreshDay; // transient, never encoded; rejects stale date-scoped editors
    private static final int MAX_SLOTS = 24;
    private final LinkedHashMap<String,String> names = new LinkedHashMap<>();
    private final HashSet<String> archived = new HashSet<>();
    private final String[] assignments = new String[MAX_SLOTS];
    private SubjectModel() { Arrays.fill(assignments,NONE); }

    private static String title(String value) {
        String s = Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFC)
            .replaceAll("[\\p{Z}\\s]+", " ").trim();
        if (s.isEmpty() || s.codePointCount(0,s.length()) > 60 || s.matches("(?s).*\\p{Cc}.*"))
            throw new IllegalArgumentException("请输入 1–60 字的课程名称");
        return s;
    }
    private String find(String name, boolean inactive) {
        for(Map.Entry<String,String> e : names.entrySet())
            if(archived.contains(e.getKey()) == inactive && e.getValue().equalsIgnoreCase(name)) return e.getKey();
        return null;
    }
    String add(String value) {
        String s = title(value), id = find(s,false);
        if(id != null) return id;
        id = find(s,true);
        if(id == null) id = UUID.randomUUID().toString();
        archived.remove(id); names.put(id,s); return id;
    }
    void rename(String id,String value) {
        if(!names.containsKey(id) || archived.contains(id)) throw new IllegalArgumentException("课程已移除");
        String s=title(value), other=find(s,false);
        if(other!=null && !other.equals(id)) throw new IllegalArgumentException("已有同名课程");
        names.put(id,s);
    }
    void archive(String id) {
        if(!names.containsKey(id)) return;
        archived.add(id);
        for(int i=0;i<assignments.length;i++) if(assignments[i].equals(id)) assignments[i]=NONE;
    }
    Map<String,String> active() {
        Map<String,String> result=new LinkedHashMap<>(names);
        for(String key : archived) result.remove(key);
        return result;
    }
    List<String> ids() { return new ArrayList<>(names.keySet()); }
    String name(String id) {
        if(id==null || id.isEmpty()) return "未选课";
        String n=names.get(id);
        return n==null ? "未知课程" : n;
    }
    void assign(int slot,String id) {
        if(slot<0 || slot>=MAX_SLOTS) throw new IllegalArgumentException("节次无效");
        if(id==null || (!id.isEmpty() && (!names.containsKey(id) || archived.contains(id))))
            throw new IllegalArgumentException("课程不可选");
        assignments[slot]=id;
    }
    String[] slots(int count) {
        if(count<0 || count>MAX_SLOTS) throw new IllegalArgumentException("节数无效");
        return Arrays.copyOf(assignments,count);
    }

    /** Reserve exact intervals first; map remaining equivalent positions within the same daily section. */
    void remap(int[] oldPlan,int[] next) {
        int a=oldPlan.length/2,b=next.length/2;
        if(a>MAX_SLOTS || b>MAX_SLOTS) throw new IllegalArgumentException("节数无效");
        String[] old=assignments.clone(); Arrays.fill(assignments,NONE);
        boolean[] used=new boolean[a],set=new boolean[b];
        for(int j=0;j<b;j++) for(int i=0;i<a;i++)
            if(!used[i] && oldPlan[2*i]==next[2*j] && oldPlan[2*i+1]==next[2*j+1]) {
                assignments[j]=old[i]; used[i]=set[j]=true; break;
            }
        for(int j=0;j<b;j++) if(!set[j]) {
            int group=Schedule.block(next[2*j]);
            for(int i=0;i<a;i++) if(!used[i] && Schedule.block(oldPlan[2*i])==group) {
                assignments[j]=old[i]; used[i]=true; break;
            }
        }
    }
    private static String b64(String s) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }
    String encode() {
        StringBuilder out=new StringBuilder("S1\n");
        for(Map.Entry<String,String> e : names.entrySet())
            out.append(archived.contains(e.getKey())?"H":"C").append(':').append(e.getKey()).append(':').append(b64(e.getValue())).append('\n');
        for(int i=0;i<assignments.length;i++) if(!assignments[i].isEmpty())
            out.append("A:").append(i).append(':').append(assignments[i]).append('\n');
        // AOSP FastXmlSerializer indents the closing XML tag after a terminal newline.
        out.setLength(out.length()-1);
        return out.toString();
    }
    static SubjectModel decode(String raw) {
        SubjectModel m=new SubjectModel(); if(raw==null || raw.isEmpty()) return m;
        String text=raw.replace("\r\n","\n");
        // Old S1 always ended in LF. Pretty-printed SharedPreferences XML can append
        // indentation before </string>; only remove all-whitespace TAIL lines.
        // Never discard a middle record or any non-whitespace data.
        int end=text.length();
        while(end>0){int last=text.lastIndexOf('\n',end-1);if(last<0)break;boolean blank=true;
            for(int j=last+1;j<end;j++){char c=text.charAt(j);if(c!=' '&&c!='\t'&&c!='\r'){blank=false;break;}}
            if(!blank)break;end=last;
        }
        String[] lines=text.substring(0,end).split("\n",-1);
        if(!"S1".equals(lines[0])) throw new IllegalArgumentException("E01 格式头");
        for(int i=1;i<lines.length;i++){
            String[] v=lines[i].split(":",3); if(v.length!=3) throw new IllegalArgumentException("E02 记录 "+i);
            if(v[0].equals("A")) {try{m.assign(Integer.parseInt(v[1]),v[2]);}catch(RuntimeException ex){throw new IllegalArgumentException("E03 节次 "+i);}}
            else if(v[0].equals("C") || v[0].equals("H")) {
                String id;
                try{id=UUID.fromString(v[1]).toString();}catch(RuntimeException ex){throw new IllegalArgumentException("E04 课程编号 "+i);}
                if(!id.equals(v[1]) || m.names.containsKey(id)) throw new IllegalArgumentException("E04 课程编号 "+i);
                try{String name=StandardCharsets.UTF_8.newDecoder().onMalformedInput(java.nio.charset.CodingErrorAction.REPORT).onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT).decode(java.nio.ByteBuffer.wrap(Base64.getUrlDecoder().decode(v[2]))).toString();m.names.put(id,title(name));}catch(java.nio.charset.CharacterCodingException|RuntimeException ex){throw new IllegalArgumentException("E05 课程文字 "+i);}
                if(v[0].equals("H")) m.archived.add(id);
            } else throw new IllegalArgumentException("E02 记录 "+i);
        }
        return m;
    }
}
