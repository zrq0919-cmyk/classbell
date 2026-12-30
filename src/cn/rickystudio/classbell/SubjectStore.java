package cn.rickystudio.classbell;
import android.content.*;
/** Single source for the persisted directory. Writes share the usage-anchor transaction. */
final class SubjectStore {
 static final String KEY="subject.directory";
 static SubjectModel read(Context c){return SubjectModel.decode(Daily.p(c).getString(KEY,""));}
 static SubjectModel readSafely(Context c){try{return read(c);}catch(RuntimeException invalid){return null;}}
 static void save(Context c,SubjectModel model){SharedPreferences.Editor transaction=Daily.p(c).edit().putString(KEY,model.encode());UsageStats.stage(c,transaction,Daily.enabled(c),Daily.plan(c),model);transaction.commit();}
}
