# 课铃 · ClassBell

一款轻量的离线 Android 模拟课程计时器。当前源码为 0.6.8 内部候选版。

## 功能

- 自动排课：上午、下午、晚间独立设置，默认上课 45 分钟、课间 15 分钟。
- 选课管理：自定义课程名称，每节课可选择对应科目。
- 实时计时：双针钟面，开始、暂停和停止。
- 上下课提醒：分别选择及试听铃声，支持系统实时通知及胶囊显示。
- 用时统计：按实际科目记录时长，翻转圆盘查看今日／累计统计；仅本机保存。
- 浅色、深色、跟随系统外观，支持横竖屏。

适用于 Android 8 及以上；实时胶囊的样式和可用性由设备系统及授权决定。

[下载 APK / 版本更新](https://github.com/zrq0919-cmyk/classbell/releases) · [版本历史](classbell/references/versions.md)

## 源码构建

JDK 21、Android SDK Platform 36、Build Tools 36.0.0 和 Bash。只跑主机回归可用 `bash build.sh --tests-only`。覆盖升级请沿用原签名。

```sh
ANDROID_JAR="$ANDROID_HOME/platforms/android-36/android.jar" \
ANDROID_BUILD_TOOLS="$ANDROID_HOME/build-tools/36.0.0" bash build.sh
```

开源许可证：[GPL-3.0](LICENSE) · [第三方归属](THIRD_PARTY.md)
