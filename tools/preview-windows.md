# Windows PC 原生预览

预览与正式「课铃」完全隔离：应用包名 `cn.rickystudio.classbell.preview`，显示为「课铃预览」，使用独立、本机保留的预览签名。不需要也不会读取正式签名，不发布 APK。覆盖安装保留模拟器预览数据。

## 准备

- 安装 JDK 21、官方 Android SDK Platform 36、Build Tools 36.0.0、Platform Tools、Android Emulator。
- 创建设备名**严格为** `ClassBellPreview` 的 Android Virtual Device，启动至 Android 桌面。
- 默认工具目录为 `D:\ClassBellPreview\sdk`、`D:\ClassBellPreview\java`（JDK 可直接在 java 目录或唯一子目录中）。

## 使用（在项目根目录）

```powershell
# 更新模拟器上的预览 APK 并打开
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\tools\preview-windows.ps1

# 只构建及验签，模拟器无需启动
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\tools\preview-windows.ps1 -BuildOnly

# 跟随 Git 已提交的 HEAD，每次构建和更新；Ctrl+C 停止
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\tools\preview-windows.ps1 -Watch
```

可以显式传 `-RepoPath`、`-PreviewRoot`、`-SdkRoot`、`-JavaHome`、`-GitExe`。`-Serial emulator-5554` 仅在同名 AVD 多开时用于选择仍须完整验证的模拟器；不允许任何手机 serial。`-Commit <sha>` 可手动构建指定的本地提交，`-NoLaunch` 安装完成后不打开。

脚本从固定 Git commit 导出独立快照，不读未提交的编辑。监控模式遇到正在编辑的工作树会等待；若构建期间出现更新的 commit，不会安装旧快照。模拟器没启动或关闭时，监控模式退避 30 秒再尝试，不自动启动设备，单次模式直接报错。

## 产物和数据

- `D:\ClassBellPreview\artifacts\ClassBell-preview-<commit>.apk`：已验签并核对独立包名的预览 APK；同提交复用以节省时间。
- `D:\ClassBellPreview\keys\classbell-pc-preview.p12`：稳定的**本机预览专用**密钥。不要删除、覆盖、提交或用于正式发布；若遗失需恢复原密钥，否则旧预览不能覆盖安装。脚本从不卸载应用或清理 app 数据。
- 脚本验证串号为 `emulator-数字`、AVD 名为 `ClassBellPreview`、Android 报告模拟器且已完成启动，再进行安装；安装后再次核对目标并启动独立包名。不会向连接中的真实手机安装。
- Android 模拟器可检查课铃的布局、动效、标准通知、横竖屏和应用逻辑。ColorOS 流体云的厂商特有视觉、触觉及手机真实 GPU 性能仍需要实体 ColorOS 设备验收。