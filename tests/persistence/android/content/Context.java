package android.content;
import java.util.*;
public class Context {
 private final Map<String,SharedPreferences> disk;
 public Context(){disk=new HashMap<>();}
 public Context(Context previous){disk=previous.disk;}
 public Object getContentResolver(){return this;}
 public SharedPreferences getSharedPreferences(String name,int mode){return disk.computeIfAbsent(name,k->new SharedPreferences());}
}
