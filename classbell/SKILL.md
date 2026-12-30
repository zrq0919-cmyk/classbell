---
name: classbell
description: Develop, test, and maintain Ricky's offline simulated class schedule Android app and its ColorOS real-time notification compatibility.
---
# 课铃
只模拟上课和下课，绝无课程内容。目标一加 Turbo 6 / ColorOS 17.0（PLU110_17.0.0.110）。

- 保持简单：可编辑每日节数与时间、总提醒开关、日夜主题、铃声选择/试听/关闭、应用内音量、震动档位、最后一节结束提醒。
- 0.5.3：课表、设置、计时三页；计时页以原生双针逐秒动态钟面和并排播放/暂停与停止圆钮控制每日提醒，短测与胶囊兼容信息归设置。禁止把系统诊断和多余大标题重新放回主页面。所有自有文字为黑白灰，蓝色仅图形与控件底，选中图标无黑边，分段控件不套外框。 暂停或停止撤下全部提醒且表盘归零，继续按原绝对时间，无补响；绝不平移课表。
- 用户期望胶囊左侧状态（即将上课/上课中/下课中），右侧倒计时。0.1.0 已获用户确认出现真实系统胶囊，但左侧显示铃铛。0.1.1 真机展开可见中文状态和倒计时，但紧凑胶囊仍为铃铛＋数字；0.2.0 完成日常功能；0.4.0 已真机显示玻璃但首帧残留文字、深色选中块过暗；0.4.1 修正采样/绘制层次；0.4.3 真机确认玻璃光影舒适，但切换瞬闪；0.4.4 修复 Dock 双层稳定交接，仍需真机；不要声称已实现双栏文字。
- 厂商与 Android 展示层独立于课程计时；仅使用公开系统 API，禁止假胶囊、悬浮窗、包名冒充、隐藏接口。OS 不支持时仍使用普通通知。
- 0.5.2 恢复 0.4.2 无“关闭本次”Action 的系统 Live 卡片模板（不更改计时/UI），因用户反馈厂商光效缺失；实际光效待真机对比。
- 升级保留同一包名与签名，保留用户设置；仅将 APK/无密钥源码交付，不公开发布。0.4 移植 GPL-3.0 的 prism_ui；源码与许可证须随包保留。继续代码前先核对项目版本和签名。
- 仓库：https://github.com/zrq0919-cmyk/classbell（私有）。项目内 `classbell/` 是 Skill 唯一权威源；当前安装副本需随每次 Git 交付同步，先核对最新 commit/tag 及当前版本。
- 每次迭代后更新本 Skill 和所涉及 reference；提交并同步仓库和安装副本；标记真实设备测试、编译检查、逻辑测试与待验分别，不写成全通过。

## 按需阅读
- 功能、数据和实现： [requirements.md](references/requirements.md)
- 真机验收与兼容策略： [testing.md](references/testing.md)
- 当前版本、交接和构建： [versions.md](references/versions.md)

- UI/图标迭代： [design.md](references/design.md)
