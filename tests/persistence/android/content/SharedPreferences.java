package android.content;
import java.util.*;
public class SharedPreferences {
 private final Map<String,Object> values=new HashMap<>();
 public Map<String,?> getAll(){return new HashMap<>(values);}
 public boolean contains(String key){return values.containsKey(key);}
 public String getString(String key,String fallback){return (String)values.getOrDefault(key,fallback);}
 public boolean getBoolean(String key,boolean fallback){return (Boolean)values.getOrDefault(key,fallback);}
 public long getLong(String key,long fallback){return (Long)values.getOrDefault(key,fallback);}
 public int getInt(String key,int fallback){return (Integer)values.getOrDefault(key,fallback);}
 public Editor edit(){return new Editor();}
 public class Editor {
  final Map<String,Object> staged=new HashMap<>();
  public Editor putString(String k,String v){staged.put(k,v);return this;}
  public Editor putLong(String k,long v){staged.put(k,v);return this;}
  public Editor putInt(String k,int v){staged.put(k,v);return this;}
  public Editor putBoolean(String k,boolean v){staged.put(k,v);return this;}
  public Editor remove(String k){staged.put(k,null);return this;}
  public boolean commit(){for(Map.Entry<String,Object> e:staged.entrySet())if(e.getValue()==null)values.remove(e.getKey());else values.put(e.getKey(),e.getValue());staged.clear();return true;}
 }
}
