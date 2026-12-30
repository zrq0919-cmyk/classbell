# 课铃 ClassBell 项目开发指引

1. 开工先读 [classbell/SKILL.md](classbell/SKILL.md)，按需打开它链接的 references；不要整段重复读取历史文档。
2. 当前基准 0.5.4，独立 Android 原生工程，包名 `cn.rickystudio.classbell.probe`。保留绝对日程、数据、签名兼容、原生系统提醒及现有视觉方向；不得伪造系统胶囊或使用隐藏接口。
3. 一次改动围绕任务最小范围；执行 `bash build.sh`（SDK配置见 README），检查 APK、签名和逻辑回归。真实手机验收与本地自动化严格区分。
4. 每次交付更新 README 的当前版本摘要、Skill 和涉及的 references，核对版本号，提交 Git 并推送私有仓库，正式交付点打版本 tag。同步本地 Codex 已安装的 `classbell` Skill（以仓库内 `classbell/` 为唯一权威来源）。不得把生成 APK、签名密钥、SDK、环境密钥、设备数据或用户参考截图提交。
5. GPL-3.0：保留 LICENSE、THIRD_PARTY.md 及 third_party/；源码随私下分发 APK 保持完整对应。未获明确授权不得改仓库公开性、发布、重写历史或重新签署已安装应用。
