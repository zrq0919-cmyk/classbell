# 课铃 · ClassBell

一款轻量的离线 Android 模拟课程计时器。当前源码为 0.8.7 内部预览版。

## 功能

- 排课：上午、下午、晚间独立设置，默认上课 45 分钟、课间 15 分钟。
- 选课管理：自定义课程名称，每节课可选择对应科目，可选每日重置。
- 实时计时：双针钟面，开始、暂停和停止。
- 上下课提醒：分别选择及试听铃声，支持系统实时通知及胶囊显示。
- 用时统计：按实际科目记录时长，翻转圆盘查看今日／累计统计；仅本机保存。
- 浅色、深色、跟随系统外观，支持横竖屏。手动切换明暗时，波纹从点击位置扩散。

适用于 Android 8 及以上。Android 13 及以上支持硬件加速的液体折射和色散，旧系统使用柔边圆形过渡。关闭系统动画后直接切换。实时胶囊的样式和可用性由设备系统及授权决定。

[下载 APK / 版本更新](https://github.com/zrq0919-cmyk/classbell/releases) · [版本历史](classbell/references/versions.md)

## 源码构建

JDK 21、Android SDK Platform 36、Build Tools 36.0.0 和 Bash。只跑主机回归可用 `bash build.sh --tests-only`。覆盖升级请沿用原签名。

```sh
ANDROID_JAR="$ANDROID_HOME/platforms/android-36/android.jar" \
ANDROID_BUILD_TOOLS="$ANDROID_HOME/build-tools/36.0.0" bash build.sh
```

使用同一套环境，`bash build.sh --preview` 会生成单独签名的「课铃预览」，可与正式版共存，两者数据独立。`bash build.sh --unsigned` 会生成原包名的 `out/aligned.apk`，需用原签名签署后才能覆盖安装。

开源许可证：[GPL-3.0](LICENSE) · [第三方归属](THIRD_PARTY.md)
