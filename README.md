# 课铃 · ClassBell

**版本：0.5.4** · 离线 Android 模拟课表提醒。没有课程内容、账户、网络请求、悬浮窗或后台逐秒轮询；真实系统通知和设备时间是主要能力。项目仓库：[zrq0919-cmyk/classbell](https://github.com/zrq0919-cmyk/classbell)（私有）。

## 功能
- **课表**：每天 1–24 节，上午 / 下午 / 晚间分别排课，可自动生成、预览确认，也可逐节编辑，不跨日、不重叠。
- **计时**：原生双针钟面，每秒更新真实剩余时间。左圆钮开始/暂停，右圆钮停止；暂停或停止关闭实际提醒、胶囊、铃声及震动，表盘回零；继续按原课表当前时间计算，不顺延、不补响。暂停和停止状态持久化。
- **设置**：系统铃声选择、试听、应用内音量、震动档位（选择时试听）、外观跟随系统或日/夜、胶囊显示优先级、五分十秒独立验证及兼容信息。
- 每日上课、下课及最后一节结束提醒遵守系统权限、静音、勿扰和时区。日程数据在本机。

## 使用
1. 安装对应签名 APK，打开「课铃」；在课表页编辑/生成，进入计时页开始。
2. 系统若要求通知权限及准点提醒授权，按系统提示允许。暂停或停止不会抹掉课表；继续不补响已错过的边界。
3. 需要单独检验系统实时通知时，停止每日提醒，在设置中运行「实时胶囊验证」。10 秒准备、2 分钟课、1 分钟课间、2 分钟课，共 5 分 10 秒。切出设置会结束本次短测。

## 系统显示与兼容性
目标设备：一加 Turbo 6 / ColorOS 17.0（PLU110_17.0.0.110）。最低 Android 8/API26，目标 API36。0.1.0/0.1.1 真机确认真实标准实时胶囊及展开状态/计时；紧凑胶囊仍可能为铃铛和数字。0.5.2 恢复 0.4.2 无额外操作按钮的系统实时通知布局配置，0.5.3及0.5.4日常保持一致。不同设备/系统及授权会影响最终外观。

OPPO 的「强提醒」（胶囊自行展开为卡片）属于正式泛在服务垂域里程碑能力，目前项目未接入 Pantanal UPK；Android 标准 Live Update API 没有要求厂商胶囊强制展开的公开参数。不使用私有接口或伪造浮窗。参考：[OPPO 流体云](https://open.oppomobile.com/documentation/page/info?id=12965)、[OPPO 里程碑](https://open.oppomobile.com/documentation/page/info?id=13568)、[Android Live Updates](https://developer.android.com/develop/ui/views/notifications/live-update)、[系统精确闹钟](https://developer.android.com/develop/background-work/services/alarms/schedule)。

## 开发与构建
独立 Java/AGSL 原生工程，无 Gradle 依赖。使用 Linux/兼容 Bash、JDK 21（含 jdk.compiler 和 jdk.jartool）、Android SDK Platform 36、Build Tools 36.0.0，以及 zip/unzip。Windows 可使用满足该工具链要求的 Bash 环境；尚未实测 Windows 原生构建。先安装 SDK 后显式指定路径：

```sh
ANDROID_JAR="$ANDROID_HOME/platforms/android-36/android.jar" \
ANDROID_BUILD_TOOLS="$ANDROID_HOME/build-tools/36.0.0" bash build.sh
```

脚本先跑纯 Java 测试再构建、对齐、签名和验证 APK，产物位于 `out/`（忽略）。首次本地测试构建生成独立开发测试密钥 `devkeys/local.p12`；它与历史已安装 APK 的原签名不同，不能覆盖安装历史版本。原签名只由原构建环境保留；不得把密钥交给 GitHub 或写进日志。后续同签名 APK 在原环境构建并校验证书，不在无原密钥的环境假称可直接覆盖升级。

## 目录与维护
- `src/`：Schedule、Daily/Cue、ReminderMode、DialState、Sound、Main、自有 Sheet、钟面、GlassDock 等。
- `res/`：自适应图标、单色通知图标、AGSL 材质、许可证文本。
- `tests/`：纯 Java 时间、状态、通知模板、色彩和几何回归以及图标资源预览脚本。
- `classbell/`：项目 Skill 权威版本；先读 [SKILL.md](classbell/SKILL.md)，按需阅读需求、设计、测试、交接。
- `third_party/`、[THIRD_PARTY.md](THIRD_PARTY.md)、[LICENSE](LICENSE)：GPL-3.0 和第三方原始许可/归属。保留完整可编辑对应源，不包含构建缓存、签名私钥、用户数据或截图。

每次迭代更新 Skill 与相关 reference、版本及此页摘要；推送仓库并同步本机已安装 Skill，交付版本打 tag。详见 [AGENTS.md](AGENTS.md)。

## 当前验收
0.5.4 已通过 10,053 次短测时间断言、86,400 秒日程检查及29项边界、9项文本对比、36,000次分段几何、108,201次钟面/双钮布局检查、暂停/继续/停止与旧事件防重、原有日常无Action与短测A/B历史模板、底栏弹性与切页最新请求守护、原有回归、APK签名 v2/v3 及资源检查。当前版本手机实际动效、声振取消、系统胶囊光效仍待真机验收；历史真机反馈详见 [版本](classbell/references/versions.md)、[测试](classbell/references/testing.md)。

## 0.5.4 交互与胶囊实测
根据用户 5.10 秒原始录屏逐帧分析：约0.87–0.93秒开始按压，旧页约0.97–1.07秒退至背景，1.13秒新页显现，1.2秒基本完成；属短促淡出/跳切/淡入，不是水平滑页。实现底部图标80ms按压、220ms回弹，选中片285ms阻尼弹性移动；先85ms淡出旧页，切换后140ms淡入新页。双纹理旧光学面保留至新正文稳定，不抓取半透明页面；快速连续点击只采纳最近目标，减弱动效则直接切换。保持原FlClash光学公式、日常计时、暂停停止双钮及颜色。

用户反馈此前恢复模板后仍无 ColorOS 光效。历史通知小图标与 manifest（不含版本）相同；已核实0.4.2与0.5.1唯一直接构造差异是关闭按钮。设置→实时胶囊验证可在 A（0.4.2无按钮）与 B（0.5.1有关闭按钮）之间选择，二者分别逐字对应历史构造，仅独立短测，日常仍按0.5.3模板。一个短测运行时不能创建另一项，停止前次或等待完成后再测；与日常提醒互斥。胶囊兼容信息增加实际提升标志、合规特征、频道重要性与操作数等，供同主题/同阶段真机A/B光效对比。材料由ColorOS决定，源码不能直接保证光效恢复。原视频仅本地分析，未提交仓库。
