package cn.rickystudio.classbell;
import android.content.*;
/** Best-effort synchronisation on a legitimate package upgrade, even before opening the UI. */
public final class ThemeSyncReceiver extends BroadcastReceiver {
 @Override public void onReceive(Context c,Intent i){if(Intent.ACTION_MY_PACKAGE_REPLACED.equals(i.getAction()))ThemeMode.sync(c);}
}
