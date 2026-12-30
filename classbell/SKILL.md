---
name: classbell
description: Maintain Ricky's native offline Android ClassBell simulated timetable app; use for course timers, ColorOS live notifications, UI and release updates.
---
# 课铃 · 当前基准 0.6.0
公开仓库：https://github.com/zrq0919-cmyk/classbell 。项目内 `classbell/` 为唯一权威 Skill；开始先核对最新 commit/tag，按需读下方 references。

## 不变约束
- 只模拟课程时间，无课程内容。上午/下午/晚间课表可编辑；选课目录支持添加/编辑/移除、点击每节只从目录选择科目，时间与节数由自动排课管理，旧历史ID不变；绝对时间不顺延。计时页播放/暂停、停止双钮；暂停/停止关闭全部提醒并归零，继续按当前真实时间恢复，不补响。
- 上课铃、下课铃独立选择或关闭；最后一节结束用下课铃。迁移旧单铃声，保留已存音量和震动；已选非空铃声不被隐藏遗留零音量压灭；遵循系统音量/静音/勿扰。无额外试听/调节入口。
- 原生 Android，目标一加 Turbo 6 ColorOS 17。仅公开 API、真实系统通知；不伪造流体云或强提醒。日常标准暂停/停止 Action 仅当前代次及阶段有效，厂商决定是否显示/着色、光效和紧凑布局；历史短测保留代码不显示入口。
- 统计包含科目扇形：实际启用且属于上课区间的时长，课间/准备/暂停/停止不计；未选课单列，旧整体计时日账另保留，不倒填科目。全部仅本机，时钟/重启不确定间隔不虚构历史。
- 文字黑白灰、蓝 `#00A6F0` 仅图形和控件，左三项（课表／设置／统计）玻璃胶囊与右同高圆形计时（带字），两块视觉独立全壳回弹、一个共享AGSL光学面，避免闪烁旧文字；透明系统栏全屏沉浸，正文安全区内边距、短主题渐隐；保留原图标，主Tab保留旧正文、目标预布局后140ms渐隐，无中间重建或空白帧。关于角标手动打开 GitHub 最新 Release。横屏各页左半屏，计时钟面独立放大，暂停/停止在右下导航上方（极窄窗回退滚动）；底栏原尺寸/底距。二三级页与自制Sheet进退短渐隐。手动主题从触点开始860ms真实双帧AGSL波前；自动/减弱动效不播放，失败恢复最终态。

- 0.5.7 真机闪退；0.5.7.1 安全CPU版可打开但用户不接受光泽。0.5.8 恢复原 prism_ui AGSL 参数，仅一个共享采样/RuntimeShader/RenderEffect，两个蒙版形状及独立触控，异常/不支持才回退。0.5.8真机已显示；0.6.0保持原AGSL公式，单GPU直接画笔避免逐帧RenderEffect，背景双模糊单线程、过渡停采样。真机待验。

## 开发与交付
1. 读 [requirements](references/requirements.md)、[design](references/design.md) 中与任务相关段落；不要无关重构。
2. 按 [testing](references/testing.md) 跑 `bash build.sh`、核对逻辑/构建/签名；实际手机UI、光效、声振测试单独标记未验或已验。
3. 更新版本和 [versions](references/versions.md)、相关 reference、README；同步本机安装 Skill；Git 公开课铃仓库提交、版本 tag 与 Release 对应 APK + 完整 GPL 源码。0.5.9旧目录偶有 XML 末尾缩进引发不可读；0.5.9.1兼容尾部纯空白行，新编码无末尾换行，保存前完整校验并备份旧值；读失败不覆盖、脱敏诊断。覆盖升级保留原数据键、已存课表/选课/统计/铃声/主题/提醒权限及状态；旋转只变布局。保留原包名与签名，不提交密钥、SDK、缓存、用户数据或参考文件。源码许可证与第三方归属必留。
