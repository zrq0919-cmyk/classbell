package cn.rickystudio.classbell;
/** Lift/lower curve is finite and reversible. Geometry grows within the
 * same fixed dock coordinate system; navigation remains committed on up. */
final class DragLensMotion {
 static final int HOLD_MS=120,LIFT_MS=155,LOWER_MS=200;
 static float lift(float t){t=Math.max(0f,Math.min(1f,t));return t*t*(3f-2f*t);}
 static float lower(float t){return lift(t);}
 // Local expansion incorporates the existing whole-shell compression:
 // net ~1.15x by 1.18x while held, not a new hit target/layout.
 static float scaleX(float amount){return 1f+.23f*amount;}
 static float scaleY(float amount){return 1f+.31f*amount;}
}
