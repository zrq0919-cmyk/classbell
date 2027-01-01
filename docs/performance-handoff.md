# 课铃｜流畅度深化交接（2027-01-01）

**目标：保留当前确认的视觉和交互，只优化响应、帧稳定性与运行成本。** 本地 `main` 是最新设计基线（0.8.4 内部预览，versionCode 46）；先核对 HEAD。先读项目 `classbell/SKILL.md`，仅按需读 references。正式 Latest 仍为 0.7.2，不自动发布。

## 当前确定的视觉/行为
- 底栏：左三项＋右计时圆形，单一 SharedGlass/AGSL；原折射、色散、线框、反光与形状保持。跨缝选中光学透镜连续移动，整个壳有轻压回弹；拖动跨档震动，直接点击不震。不能换成普通模糊或纯色仿玻璃。
- 设置开关：扁绿色 iOS 比例，静态无额外玻璃渲染，仅交互局部透镜；蓝色普通按钮不跟着变绿。外观选片先即时移动，到位后从触点开始明暗波纹（既有 1380ms 效果），消除等待，不单纯把动画缩短。
- 抽屉：首层 220ms 自下滑入、最后一层 160ms 下滑退出；二→三→四级共用一个真实窗，内容横向推入、返回反向，240ms 高度同步插值，底部贴屏且仅上圆角。保持轮选、草稿、返回、键盘、无保存取消。禁止重建全屏透明层或逐帧 WindowManager 改尺寸。
- 计时：一个圆钮，两态同稍浅蓝 #15AFF1 真实 SheetGlass，白色三角/方块，整钮压缩回弹与图标弹性，命中区不缩。钟面文字层与表针之间保留约48%局部柔化，不改变盘体或针的位置；浅色圆盘外阴影紧凑、细黑边。
- 所有功能、实际计时、铃声、通知、课表/选课与历史存储保持；不修改签名、包名、已有数据或系统权限。

## 优先优化（按顺序）
1. **首帧与输入延迟**：冷首次打开设置、普通开关、外观、跨底栏，分别记录 input/commit 到首个可见变化，不只看动画长度；避免点击后等待同步 shader编译、截图、重建。预热有限、只针对可见/可能即将使用的材质。
2. **底栏/玻璃**：检查 `SplitDock`、`SharedGlass`、`DragLensMotion`、`DockMotion`。跟随正文同帧更新，复用纹理、缓存、uniform，禁止二次全屏捕获及叠加渲染器；测从三个主Tab进出计时、拖动跨缝、快速反向、滚动。
3. **主题和开关**：`ThemeTransition`、`Main`、`SettingsSwitch`。分别量选片起步/完成、源捕获、首个波纹帧，确认冷暖、快速反选、跟随系统及深浅切换无跳帧。保留玻璃物理表现。
4. **嵌套抽屉与滚轮**：`AppSheet`、`SheetGeometry`、`WheelPicker`。首次进入、排课→时间/节数→返回→预览→返回，选课→添加/编辑→确认或取消。检查变高/变矮、横竖屏、键盘、快速返回、多次关闭；离开页停止轮选惯性和反馈。不要重现曾发生的全屏抽屉 ANR。
5. **计时与统计**：`PlayControl`、`TimerGlass`、`ClockFace`、`DialSurface`、`UsageChart`。检测帧分配、重复绘制、不可见页动画停用、触摸到压缩首帧、回弹与统计翻盘。仅在确认瓶颈后修改。

## 验收与交付
- PC 已有官方 Android16 AVD `ClassBellPreview`、独立包 `cn.rickystudio.classbell.preview`；运行桌面「课铃 - PC预览」或读 `tools/preview-windows.md`，监控仅部署干净已提交 HEAD。不要安装到连接中的实体手机，不清数据。
- 先记录基线再做小范围单项改动；用 Perfetto FrameTimeline 或 `dumpsys gfxinfo ... framestats`，每个场景冷/暖重复（至少 10 次），报告触摸→首帧、p50/p95/p99、实际漏帧率/卡顿、CPU/GPU/RenderThread 及内存分配。现有 `CB.tab.build`、`CB.tab.fadeStart`、`CB.glass.capture/blur/publish` trace；可补窄范围 trace。不把模拟器绝对 FPS 当作手机成绩；按实际刷新率预算（60Hz 16.7ms、90Hz 11.1ms、120Hz 8.3ms）。
- 跑 `bash build.sh --tests-only`、Android 构建；保留截图对比与真实交互复现。专项 `tests/replay_sheet_stack.py`、`tests/check_timer_glass.py`、`tests/check_needle_mask.py`（后两项需 NumPy/skia-python）。如旧辅助脚本依赖已过期 stub，修测试不削弱用例；明确未通过项。
- 每次只提交可复现改善，列对比数据、受影响代码、回退方法、未验证真机项。更新精简 Skill/相关 reference；不堆版本进 README，不更改正式 Release。手机 ColorOS流体云、真实触感/铃声、刷新率单独验收。

**给 Codex：** 请按以上优先级做性能排查，不先改 UI，不以删掉光效、关闭动画、降低画质或缩短持续时间假装提速。真实测量定位瓶颈，再分项修复并用同场景复测；保留用户已确认的设计及业务行为。
