package cn.rickystudio.classbell;
import java.util.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.xml.sax.InputSource;
import java.io.StringReader;
public final class SubjectXmlCompatTest {
 static int count=0;
 static void eq(Object a,Object b){count++;if(!Objects.equals(a,b))throw new AssertionError(a+" != "+b);}
 static void bad(String s){try{SubjectModel.decode(s);throw new AssertionError("invalid payload accepted");}catch(IllegalArgumentException expected){count++;}}
 public static void main(String[] args)throws Exception{
  SubjectModel original=SubjectModel.decode("");String math=original.add("考研数学"),english=original.add("英语（二）"),other=original.add("专业课 📚");
  original.assign(0,math);original.assign(4,english);original.archive(other);String canonical=original.encode();eq(canonical.endsWith("\n"),false);
  // AOSP FastXmlSerializer indents the closing tag after old S1 terminal LF.
  String oldIndented=canonical+"\n    ";
  String xml="<?xml version=\"1.0\" encoding=\"utf-8\"?><map>\n    <string name=\"subject.directory\">"+oldIndented+"</string>\n</map>";
  String reloaded=DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new InputSource(new StringReader(xml))).getElementsByTagName("string").item(0).getTextContent();
  eq(reloaded,oldIndented);SubjectModel recovered=SubjectModel.decode(reloaded);
  eq(recovered.encode(),canonical);eq(recovered.slots(8)[0],math);eq(recovered.slots(8)[4],english);eq(recovered.name(other),"专业课 📚");eq(recovered.active().size(),2);
  for(String suffix:new String[]{"\n","\n    ","\r\n\t","\n\n   ","\n    \n  "})eq(SubjectModel.decode(canonical+suffix).encode(),canonical);
  eq(SubjectModel.decode("S1\n    ").active().size(),0);
  bad(canonical+"\n  invalid");bad(canonical.replaceFirst("\n","\n    \n"));bad(canonical+"\nA:7:bad");
  String next=recovered.encode();eq(next,canonical);eq(SubjectModel.decode(next).encode(),next);
  System.out.println("Subject XML legacy indentation recovery "+count+" checks passed");
 }
}
