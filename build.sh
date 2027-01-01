#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
P=${ANDROID_JAR:-$PWD/sdk/platforms/android-36/android.jar}
B=${ANDROID_BUILD_TOOLS:-$PWD/sdk/build-tools/android-16}
mkdir -p out/{gen,classes,dex,tests} devkeys
if command -v python3 >/dev/null 2>&1; then python3 tests/generate_launcher_grain.py --check; fi
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/Timeline.java tests/TimelineTest.java
java -cp out/tests cn.rickystudio.classbell.TimelineTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/Schedule.java tests/ScheduleTest.java
java -cp out/tests cn.rickystudio.classbell.ScheduleTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/DockStyle.java tests/DockStyleTest.java
java -cp out/tests cn.rickystudio.classbell.DockStyleTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/{DockStyle,DialGeometry,CapsuleGeometry}.java tests/ActionColorTest.java
java -cp out/tests cn.rickystudio.classbell.ActionColorTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests tests/SheetBackdropTest.java
java -cp out/tests cn.rickystudio.classbell.SheetBackdropTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests tests/TonePreviewContractTest.java
java -cp out/tests cn.rickystudio.classbell.TonePreviewContractTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/Schedule.java src/cn/rickystudio/classbell/VibrationSpec.java src/cn/rickystudio/classbell/CardScope.java tests/InteractionTest.java
java -cp out/tests cn.rickystudio.classbell.InteractionTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/FrameSwap.java tests/FrameSwapTest.java
java -cp out/tests cn.rickystudio.classbell.FrameSwapTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/Schedule.java tests/BlocksTest.java
java -cp out/tests cn.rickystudio.classbell.BlocksTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/SegmentGeometry.java tests/SegmentGeometryTest.java
java -cp out/tests cn.rickystudio.classbell.SegmentGeometryTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/Schedule.java src/cn/rickystudio/classbell/DialState.java src/cn/rickystudio/classbell/DialGeometry.java src/cn/rickystudio/classbell/ReminderMode.java tests/DialStateTest.java tests/ReminderModeTest.java
java -cp out/tests cn.rickystudio.classbell.DialStateTest
java -cp out/tests cn.rickystudio.classbell.ReminderModeTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/{Schedule,DialState,ReminderMode}.java tests/RestLabelTest.java
java -cp out/tests cn.rickystudio.classbell.RestLabelTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/{Schedule,PhaseVisual}.java tests/PhaseVisualTest.java
java -cp out/tests cn.rickystudio.classbell.PhaseVisualTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests tests/NotificationTemplateTest.java
java -cp out/tests cn.rickystudio.classbell.NotificationTemplateTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/DockMotion.java tests/DockMotionTest.java
java -cp out/tests cn.rickystudio.classbell.DockMotionTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/TabFeedback.java tests/TabFeedbackTest.java
java -cp out/tests cn.rickystudio.classbell.TabFeedbackTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/ProbeTemplate.java tests/ProbeTemplateTest.java
java -cp out/tests cn.rickystudio.classbell.ProbeTemplateTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/Schedule.java src/cn/rickystudio/classbell/BellTone.java tests/BellToneTest.java
java -cp out/tests cn.rickystudio.classbell.BellToneTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/ReleaseLink.java tests/ReleaseLinkTest.java
java -cp out/tests cn.rickystudio.classbell.ReleaseLinkTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/BellPlayback.java tests/BellPlaybackTest.java
java -cp out/tests cn.rickystudio.classbell.BellPlaybackTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/{AlarmAudioPolicy,BellPlayback}.java tests/{AlarmAudioPolicyTest,AlarmServiceContractTest}.java
java -cp out/tests cn.rickystudio.classbell.AlarmAudioPolicyTest
java -cp out/tests cn.rickystudio.classbell.AlarmServiceContractTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/Schedule.java src/cn/rickystudio/classbell/ReminderMode.java src/cn/rickystudio/classbell/CardScope.java src/cn/rickystudio/classbell/LiveAction.java tests/LiveActionTest.java
java -cp out/tests cn.rickystudio.classbell.LiveActionTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/Schedule.java src/cn/rickystudio/classbell/UsageLedger.java tests/UsageLedgerTest.java src/cn/rickystudio/classbell/DialGeometry.java src/cn/rickystudio/classbell/ImmersiveGeometry.java tests/ImmersiveGeometryTest.java
java -cp out/tests cn.rickystudio.classbell.UsageLedgerTest
java -cp out/tests cn.rickystudio.classbell.ImmersiveGeometryTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/{Schedule,UsageLedger,SubjectModel,SubjectLedger}.java tests/SubjectModelTest.java
java -cp out/tests cn.rickystudio.classbell.SubjectModelTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/SubjectPalette.java tests/SubjectPaletteTest.java
java -cp out/tests cn.rickystudio.classbell.SubjectPaletteTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/ChartFlip.java tests/ChartFlipTest.java
java -cp out/tests cn.rickystudio.classbell.ChartFlipTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/{UsageLedger,Schedule,HistoryTotals}.java tests/HistoryTotalsTest.java
java -cp out/tests cn.rickystudio.classbell.HistoryTotalsTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/{UsageLedger,Schedule,LessonHistory}.java tests/LessonHistoryTest.java
java -cp out/tests cn.rickystudio.classbell.LessonHistoryTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests tests/SharedGlassTest.java
java -cp out/tests cn.rickystudio.classbell.SharedGlassTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests tests/GlassFidelityTest.java
java -cp out/tests cn.rickystudio.classbell.GlassFidelityTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/{LandscapeGeometry,DialGeometry,ImmersiveGeometry}.java tests/LandscapeGeometryTest.java
java -cp out/tests cn.rickystudio.classbell.LandscapeGeometryTest
bash tests/persistence/run.sh "$PWD/src/cn/rickystudio/classbell"
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/{Schedule,SubjectModel}.java tests/SubjectXmlCompatTest.java
java -cp out/tests cn.rickystudio.classbell.SubjectXmlCompatTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/ThemeWave.java tests/ThemeWaveTest.java
java -cp out/tests cn.rickystudio.classbell.ThemeWaveTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests tests/ThemeIntegrationTest.java
java -cp out/tests cn.rickystudio.classbell.ThemeIntegrationTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/LaunchTheme.java tests/LaunchThemeTest.java
java -cp out/tests cn.rickystudio.classbell.LaunchThemeTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/{BackdropRevision,SheetGeometry,Schedule,ValueFieldGeometry,DialGeometry,CapsuleGeometry}.java tests/{BackdropRevisionTest,CourseSheetTest}.java
java -cp out/tests cn.rickystudio.classbell.BackdropRevisionTest
java -cp out/tests cn.rickystudio.classbell.CourseSheetTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/WheelMath.java tests/WheelMathTest.java
java -cp out/tests cn.rickystudio.classbell.WheelMathTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/WheelFeedback.java tests/WheelFeedbackTest.java
java -cp out/tests cn.rickystudio.classbell.WheelFeedbackTest
if command -v python3 >/dev/null 2>&1; then python3 tests/generate_wheel_detent.py --check; fi
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/{BackdropRevision,TabBackdrop}.java tests/TabBackdropTest.java
java -cp out/tests cn.rickystudio.classbell.TabBackdropTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/HazeKernel.java tests/HazeKernelTest.java
java -cp out/tests cn.rickystudio.classbell.HazeKernelTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/{DialGeometry,ImmersiveGeometry}.java tests/CompactDockTest.java
java -cp out/tests cn.rickystudio.classbell.CompactDockTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/{DialGeometry,ImmersiveGeometry,SettingsUiFeedback}.java tests/DailyRefreshUiTest.java
java -cp out/tests cn.rickystudio.classbell.DailyRefreshUiTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/SwitchGeometry.java tests/SettingsSwitchTest.java
java -cp out/tests cn.rickystudio.classbell.SettingsSwitchTest
java -m jdk.compiler/com.sun.tools.javac.Main -d out/tests src/cn/rickystudio/classbell/LessonRowGeometry.java tests/ListDensityTest.java
java -cp out/tests cn.rickystudio.classbell.ListDensityTest
if [ "${1:-}" = "--tests-only" ]; then exit 0; fi
"$B/aapt2" compile --dir res -o out/compiled.zip
manifest=AndroidManifest.xml
link_args=()
key=devkeys/local.p12
apk=out/ClassBell-0.9.1.apk
if [ "${1:-}" = "--preview" ]; then
  # Independent sandbox, launcher label and key. Keep the generated R namespace.
  manifest=out/AndroidManifest.xml
  sed 's/android:label="课铃"/android:label="课铃预览"/' AndroidManifest.xml > "$manifest"
  link_args=(--rename-manifest-package cn.rickystudio.classbell.preview --custom-package cn.rickystudio.classbell.probe)
  key=devkeys/preview.p12
  apk=out/ClassBell-0.9.1-preview.apk
fi
"$B/aapt2" link -I "$P" --manifest "$manifest" "${link_args[@]}" --java out/gen --min-sdk-version 26 --target-sdk-version 36 -o out/unsigned.apk out/compiled.zip
java -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -bootclasspath "$B/core-lambda-stubs.jar:$P" -encoding UTF-8 -classpath "$P" -d out/classes $(find src out/gen -name '*.java')
java -m jdk.jartool/sun.tools.jar.Main --create --file out/classes.jar -C out/classes .
"$B/d8" --lib "$P" --min-api 26 --output out/dex out/classes.jar
(cd out/dex && zip -q -0 ../unsigned.apk classes.dex)
"$B/zipalign" -f -p 4 out/unsigned.apk out/aligned.apk
if [ "${1:-}" = "--unsigned" ]; then
  "$B/zipalign" -c -p 4 out/aligned.apk
  exit 0
fi
if ! [ -f "$key" ]; then keytool -genkeypair -storetype PKCS12 -keystore "$key" -storepass android -alias classbell-debug -keypass android -dname 'CN=Class Bell Local Test' -keyalg RSA -keysize 2048 -validity 3650; fi
"$B/apksigner" sign --ks "$key" --ks-pass pass:android --out "$apk" out/aligned.apk
"$B/apksigner" verify --verbose "$apk"
"$B/aapt" dump badging "$apk" | head -14
unzip -t "$apk"
sha256sum "$apk"
