package cn.rickystudio.classbell;
import java.net.URI;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
public final class ReleaseLinkTest{
 public static void main(String[]args)throws Exception{
  URI u=new URI(ReleaseLink.URL);if(!"https".equals(u.getScheme())||!"github.com".equals(u.getHost())||!"/zrq0919-cmyk/classbell/releases/latest".equals(u.getPath())||u.getQuery()!=null||!"v0.5.7.1".equals(ReleaseLink.badge("0.5.7.1")))throw new AssertionError("release badge URL");
  String main=new String(Files.readAllBytes(Paths.get("src/cn/rickystudio/classbell/Main.java")),StandardCharsets.UTF_8),manifest=new String(Files.readAllBytes(Paths.get("AndroidManifest.xml")),StandardCharsets.UTF_8);if(!main.contains("new Intent(Intent.ACTION_VIEW,Uri.parse(ReleaseLink.URL))")||!main.contains("catch(ActivityNotFoundException|SecurityException unavailable)")||manifest.contains("android.permission.INTERNET"))throw new AssertionError("safe external release link");
  if(!main.contains("compactInfoRow(\"通知权限\"")||main.contains("infoRow(\"实时胶囊验证\"")||main.contains("infoRow(\"测试通知声音\"")||main.contains("infoRow(\"胶囊兼容信息\""))throw new AssertionError("diagnostic rows hidden");
  System.out.println("GitHub latest release badge URL, external intent and no-browser fallback source contract passed");
 }
}
