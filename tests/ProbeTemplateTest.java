package cn.rickystudio.classbell;
public final class ProbeTemplateTest{
 public static void main(String[] args){if(ProbeTemplate.action(ProbeTemplate.NO_ACTION)||!ProbeTemplate.action(ProbeTemplate.WITH_ACTION)||ProbeTemplate.action(-1)||ProbeTemplate.action(9))throw new AssertionError("probe default no-action");if(!ProbeTemplate.label(0).contains("0.4.2")||!ProbeTemplate.label(1).contains("0.5.1"))throw new AssertionError("truthful historical labels");System.out.println("Independent historical probe choices A/B passed");}
}
