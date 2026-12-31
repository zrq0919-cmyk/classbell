package cn.rickystudio.classbell;
final class ValueFieldGeometry {
 static int width(int available,int target){return Math.max(0,Math.min(available,target));}
 static boolean stacked(int available,int field,int label){return available-field<label;}
 private ValueFieldGeometry(){}
}
