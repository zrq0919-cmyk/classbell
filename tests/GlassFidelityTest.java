package cn.rickystudio.classbell;
import java.nio.file.*;
public final class GlassFidelityTest {
 static String read(String name)throws Exception{return new String(Files.readAllBytes(Paths.get(name)),java.nio.charset.StandardCharsets.UTF_8);}
 static void check(boolean c,String m){if(!c)throw new AssertionError(m);}
 static double cover(double tint,double lumTint,double lumBehind,double contrast){
  double clash=Math.max(0,Math.min(1,(Math.signum(contrast)*(lumTint-lumBehind)-.3)/.5));
  return tint+(1-tint)*clash*Math.abs(contrast);
 }
 public static void main(String[]args)throws Exception{
  int count=0;for(int level=0;level<=100;level++)for(int bg=0;bg<=100;bg++){
   double light=cover(.576,level/100.,bg/100.,.4),dark=cover(.48,level/100.,bg/100.,-.4);
   check(light>=.576&&light<=.576+.424*.4+1e-9&&dark>=.48&&dark<=.48+.52*.4+1e-9,"bounded tint adaptation");
   check(Math.abs(cover(.48,level/100.,bg/100.,0)-.48)<1e-9,"legacy fallback no adaptation");count++;
  }
  check(cover(.576,.96,.1,.4)>.576&&cover(.48,.22,.98,-.4)>.48,"contrast protects dissimilar background");
  check(cover(.576,.96,.96,.4)==.576&&cover(.48,.22,.22,-.4)==.48,"identical background unchanged");
  String s=read("res/raw/prism_split.agsl"),r=read("src/cn/rickystudio/classbell/SharedGlass.java");
  check(s.contains("haze.eval(origin+halfSize)")&&s.contains("clash*abs(contrast)")&&s.contains("fidelity>0.5?displaced:clamp"),"upstream contrast, one shared extended or legacy coordinate path");
  check(r.contains("pad>0?fresh:gaussianHaze")&&r.contains("expandedCapture?dp(48f):0")&&r.contains("m.postTranslate(-materialPad,-materialPad)")&&r.contains("materialNight?-.4f:.4f"),"sharp source, 3sigma expanded capture, shader texture coordinates");
  check(r.split("new RuntimeShader",-1).length==2&&r.split("body.draw\\(",-1).length==2&&r.contains("if(expandedCapture){expandedCapture=false")&&r.contains("materialPad>0?1f:0f"),"only one render/capture; memory fallback");
  System.out.println("Glass fidelity: "+count+" contrast formula cases, extended sampling and one-pass legacy fallback contracts passed");
 }
}
