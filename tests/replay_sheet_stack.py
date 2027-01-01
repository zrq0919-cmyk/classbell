"""Replay actual logical AppSheet / Host page routing; only Android platform and View animation boundaries are stubbed."""
from pathlib import Path
import subprocess as sp
s=Path('src/cn/rickystudio/classbell');o=Path('out/sheet-stack-replay');o.mkdir(parents=True,exist_ok=True)
src=(s/'AppSheet.java').read_text(encoding='utf8')
def piece(a,b):
    start=src.index(a);return src[start:src.index(b,start)]
page=piece(' void setOnDismissListener(', ' int safeHeight()')
host=piece('  void push(AppSheet page)', '  void edgeBars(Window w)')
stop=piece('  @Override protected void onStop(){', '\n }\n // One fixed native envelope')
# Inset/nav controller publication is a platform side effect, not page routing.
host='\n'.join(line for line in host.splitlines() if 'WindowInsetsController bars=' not in line)
harness="""package cn.rickystudio.classbell;
import java.util.*;
interface DialogInterface {
 void cancel();void dismiss();
 interface OnDismissListener{void onDismiss(DialogInterface d);}
 interface OnCancelListener{void onCancel(DialogInterface d);}
}
class Context{static final String INPUT_METHOD_SERVICE="input";}
class Main extends Context{
 final Set<AppSheet> openSheets=new HashSet<>();
 final Handler handler=new Handler();
 int windows;
 Object getSystemService(String n){return null;}
}
class Handler{
 final List<Runnable> q=new ArrayList<>();
 void post(Runnable r){q.add(r);}
 void remove(Runnable r){q.remove(r);}
 void flush(){int guard=0;while(!q.isEmpty()){if(++guard>1000)throw new AssertionError("route loop");q.remove(0).run();}}
}
class Dialog implements DialogInterface{
 boolean visible;
 public void show(){visible=true;}
 boolean isShowing(){return visible;}
 public void dismiss(){visible=false;onStop();}
 public void cancel(){dismiss();}
 public void onBackPressed(){cancel();}
 protected void onStop(){}
}
class View{Object getWindowToken(){return null;}void clearFocus(){}}
class EditText extends View{}
class InputMethodManager{void hideSoftInputFromWindow(Object token,int flags){}}
class ValueAnimator{static boolean enabled=true;static boolean areAnimatorsEnabled(){return enabled;}}
final class AppSheet implements DialogInterface{
 final Main owner;Host host;boolean showing;int dismissCount,cancelCount;String draft="";
 DialogInterface.OnDismissListener dismissListener;DialogInterface.OnCancelListener cancelListener;
 AppSheet(Main c){owner=c;setOnDismissListener(d->dismissCount++);setOnCancelListener(d->cancelCount++);}
 void applyGeometry(Host h){}void reflow(){}
"""
harness+=page+"""
 static final class Deck{
  final Main owner;AppSheet current,to;int starts,finishes,depth;boolean animated,disposed;
  Deck(Main c){owner=c;}
  void initial(AppSheet p,int d){current=p;depth=d;}
  void transition(AppSheet next,int d,boolean animate){starts++;animated=animate;to=next;depth=d;if(!animate)finishNow();}
  void finishNow(){if(to!=null){finishes++;current=to;to=null;}}
  void requestApplyInsets(){}
  void freezeForClose(){to=null;}
  void dispose(){disposed=true;current=null;to=null;}
  void post(Runnable r){owner.handler.post(r);}
  void removeCallbacks(Runnable r){owner.handler.remove(r);}
  View findFocus(){return null;}
 }
 static final class Host extends Dialog{
  final Main owner;final Deck deck;final SheetGeometry.Stack<AppSheet> stack=new SheetGeometry.Stack<>();
  boolean accepting=true,navPosted;final Runnable navigate=this::navigateNow;
  Host(Main c){owner=c;deck=new Deck(c);owner.windows++;}
  void reflow(){}
"""+host+stop+"""
 }
 static int checks;
 static void ok(boolean yes,String why){checks++;if(!yes)throw new AssertionError(why);}
 public static void main(String[] args){
  Main owner=new Main();AppSheet directory=new AppSheet(owner),edit=new AppSheet(owner),confirm=new AppSheet(owner);
  directory.draft="retained input";directory.show();Host h=directory.host;owner.handler.flush();ok(owner.windows==1&&h.deck.current==directory,"one native initial window");
  edit.show();ok(edit.host==h&&owner.openSheets.size()==2&&directory.isShowing(),"logical hidden parent still alive");
  owner.handler.flush();ok(h.deck.to==edit&&h.deck.starts==1,"push only once");h.deck.finishNow();
  edit.draft="unsaved name";confirm.show();owner.handler.flush();h.deck.finishNow();
  ok(h.stack.depth()==3&&h.deck.current==confirm&&owner.windows==1,"third page same host");
  confirm.dismiss();edit.dismiss();ok(!confirm.isShowing()&&!edit.isShowing()&&directory.isShowing(),"logical multi-pop immediate");
  owner.handler.flush();ok(h.deck.to==directory&&h.deck.starts==3&&directory.draft.equals("retained input"),"coalesced 2 pops to one reverse slide");
  ok(confirm.dismissCount==1&&edit.dismissCount==1&&directory.dismissCount==0,"one listener per logical close");h.deck.finishNow();
  AppSheet temp=new AppSheet(owner);temp.show();temp.cancel();owner.handler.flush();
  ok(h.deck.current==directory&&h.deck.starts==3&&temp.cancelCount==1&&temp.dismissCount==1,"push canceled before frame, no flicker");
  AppSheet nested=new AppSheet(owner);nested.show();owner.handler.flush();h.onBackPressed();owner.handler.flush();
  ok(!nested.isShowing()&&directory.isShowing()&&nested.cancelCount==1,"back pops only top");
  h.deck.finishNow();directory.dismiss();owner.handler.flush();
  ok(!h.isShowing()&&owner.openSheets.isEmpty()&&directory.dismissCount==1,"native exit only last page");
  Main owner2=new Main();AppSheet input=new AppSheet(owner2),preview=new AppSheet(owner2);
  input.show();preview.show();owner2.handler.flush();Host h2=input.host;h2.deck.finishNow();
  int starts=h2.deck.starts;preview.dismiss();input.dismiss();owner2.handler.flush();ok(!h2.isShowing()&&h2.deck.starts==starts&&input.dismissCount==1&&preview.dismissCount==1,"confirm then parent closes native, no intermediate slide");
  ValueAnimator.enabled=false;Main owner3=new Main();AppSheet a=new AppSheet(owner3),b=new AppSheet(owner3);
  a.show();b.show();owner3.handler.flush();ok(b.host.deck.current==b&&!b.host.deck.animated,"reduced motion immediate");a.dismiss();owner3.handler.flush();ok(owner3.openSheets.isEmpty()&&a.dismissCount==1&&b.dismissCount==1,"ancestor close removes descendant");
  System.out.println("Actual AppSheet and Host route: "+checks+" checks; one native window, nested state/listeners, multi-pop, back/cancel, reduced motion");
 }
}
"""
(o/'AppSheet.java').write_text(harness,encoding='utf8')
sp.run(['java','-m','jdk.compiler/com.sun.tools.javac.Main','-encoding','UTF-8','-d',o,o/'AppSheet.java',s/'SheetGeometry.java',s/'CapsuleGeometry.java',s/'DialGeometry.java'],check=True)
sp.run(['java','-cp',o,'cn.rickystudio.classbell.AppSheet'],check=True)
