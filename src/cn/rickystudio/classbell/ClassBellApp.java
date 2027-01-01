package cn.rickystudio.classbell;
public final class ClassBellApp extends android.app.Application{
 @Override public void onCreate(){super.onCreate();Diagnostics.install(this);}
}
