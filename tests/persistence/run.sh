#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
p="${1:-../../src/cn/rickystudio/classbell}"
out="../../out/persistence-tests"
mkdir -p "$out"
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -d "$out" $(find android cn -name '*.java') "$p"/{UsageStats,SubjectStore,SubjectModel,SubjectLedger,Schedule,UsageLedger,HistoryTotals,LessonHistory,DailyRefresh}.java
java -cp "$out" cn.rickystudio.classbell.PersistenceSmoke

java -cp "$out" cn.rickystudio.classbell.CumulativePersistenceTest

java -cp "$out" cn.rickystudio.classbell.RetroactivePersistenceTest

java -cp "$out" cn.rickystudio.classbell.DailyRefreshTest
