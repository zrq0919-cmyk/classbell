package cn.rickystudio.classbell;
import java.nio.file.*;
public final class SharedGlassTest{
 static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
 static String read(String name)throws Exception{return new String(Files.readAllBytes(Paths.get(name)),java.nio.charset.StandardCharsets.UTF_8);}
 static double distance(double x,double y,double w,double h){double r=h/2,X=Math.abs(x-w/2),Y=y-r;if(w==h)return Math.hypot(X,Y)-r;
  double a=Math.min(w/2,r*1.10),u=Math.max(0,(X-w/2+a)/a);if(u<=0)return Math.abs(Y)-r;
  double k=Math.max(0,1-u),ease=1-Math.pow(k,8),v=Y/r,rad=Math.sqrt(u*u*ease+v*v),grad=Math.hypot(u*(ease+4*u*Math.pow(k,7))*r/a,v);
  return grad<.0001?-r:(rad-1)*r*rad/grad;}
 static double mask(double x,double y,double w,double h,double left,double lx,double ly,double rx,double ry){boolean right=x>left+(w-left-h)/2;double width=right?h:left,origin=right?w-h:0;double localX=(x-origin-width/2)/(right?rx:lx)+width/2,localY=(y-h/2)/(right?ry:ly)+h/2;return Math.max(0,Math.min(1,.5-distance(localX,localY,width,h)));}
 public static void main(String[]args)throws Exception{
  String child=read("src/cn/rickystudio/classbell/GlassDock.java"),parent=read("src/cn/rickystudio/classbell/SplitDock.java"),renderer=read("src/cn/rickystudio/classbell/SharedGlass.java"),shader=read("res/raw/prism_split.agsl");
  check(!child.contains("new RuntimeShader")&&!child.contains("RenderEffect.create")&&!child.contains("body.draw("),"touch shells cannot render independently");
  check(parent.split("new SharedGlass",-1).length==2&&renderer.split("new RuntimeShader",-1).length==2&&renderer.split("body.draw\\(",-1).length==2,"one capture, renderer, shader creation");
  check(renderer.contains("if(shader==null)")&&renderer.contains("300-(SystemClock.uptimeMillis()-attachedAt)")&&renderer.contains("getWidth()>getHeight()"),"defer native rendering until measured and stable");
  check(renderer.contains("a==1f&&b==1f&&(lx!=1f||ly!=1f)")&&renderer.contains("c==1f&&d==1f&&(rx!=1f||ry!=1f)"),"exact settled shell transforms published");
  check(shader.contains("return half4(0.0)")&&shader.contains("*half(mask)")&&shader.contains("localSize=single>0.5?size:(right?")&&shader.contains("leftScale")&&shader.contains("rightScale"),"masked two shapes and per-shape transforms");
  for(String original:new String[]{"20.0*density","60.0*density","0.72","0.67*density","1.3*density","0.298*under.a","shellEdge","0.2126,0.7152,0.0722"})check(shader.contains(original),"old optical parameter "+original);
  for(String original:new String[]{"dp(5.5f)","dp(15.6f)","1.925f:2.1f",".35f:.6f","147/255f",".48f"})check(renderer.contains(original),"old optical parameter "+original);
  int cases=0;for(double d:new double[]{1,1.5,2,2.75,3.5,4})for(int width=202;width<=277;width+=2){double w=width*d,h=50*d,l=w-h-8*d,g=l+4*d;
   check(mask(l/2,h/2,w,h,l,1,1,1,1)==1,"left center");
   check(mask(w-h/2,h/2,w,h,l,1,1,1,1)==1,"right center");
   check(mask(g,h/2,w,h,l,1,1,1,1)==0,"clear gap");
   check(mask(.5,.5,w,h,l,1,1,1,1)==0,"rounded corner");
   check(mask(l/2,h*.1,w,h,l,.935,.9,1,1)==1&&mask(w-h/2,h/2,w,h,l,.935,.9,1,1)==1,"left press keeps right");
   check(mask(g,h/2,w,h,l,.935,.9,1,1)==0&&mask(g,h/2,w,h,l,1,1,.935,.9)==0,"no gap fill during press");
   for(int i=1;i<=10;i++){double u=i*.09,b=h/2,a=1.1*b;
    double x=a*(1-u),y=b*(1-Math.sqrt(1-u*u*(1-Math.pow(1-u,8))));
    check(Math.abs(mask(x,y,w,h,l,1,1,1,1)-.5)<1e-8,"C2 shoulder boundary");
    check(Math.abs(mask(x,y,w,h,l,1,1,1,1)-mask(l-x,h-y,w,h,l,1,1,1,1))<1e-8,"shell reflection symmetry");cases++;}
   cases+=6;
  }
  System.out.println("Shared optical pass, original constants, independent touch layer, zero-alpha gap and shape geometry passed: "+cases+" cases; actual AGSL runtime requires device");
 }
}
