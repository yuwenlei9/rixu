# 构建说明

## 源码结构

```
src/index.html                 唯一源文件（单文件应用，离线可用）
android/
  AndroidManifest.xml          包名 app.rixu.plan.exp，versionCode/versionName 在此改
  src/app/rixu/plan/exp/       Android 宿主 Java 源码（9 个文件，见下）
  res/                         图标（5 套 mipmap）、小部件布局、主题、通知图标
  build_apk.sh                 APK 打包脚本（javac+d8+aapt2+zipalign+apksigner，无 Gradle）
windows/
  RixuExp/Program.cs           Windows 宿主源码（WebView2 + 托盘/单实例/通知桥）
  RixuExp/RixuExp.csproj       .NET 8 工程，内嵌 ../../src/index.html
  RixuExp/app.ico / app.png    应用图标
  app.ico                      NSIS 安装包图标（与 RixuExp/app.ico 相同）
  rixu.nsi                     NSIS 安装包脚本（per-user 安装，覆盖升级保数据）
  build_windows.sh             Windows 打包脚本（dotnet publish + makensis）
docs/                          构建与规范文档
scripts/                       验收脚本（防溢出门禁）
screenshots/                   README 截图
```

Android 宿主文件：`MainActivity`（WebView + JS 桥）、`Notifier`（通知/流体云
Live Updates）、`AlarmScheduler` / `AlarmReceiver` / `AlarmService`（精确闹钟）、
`ActionReceiver`（通知动作）、`BootReceiver`（开机/升级重登记）、
`CountWidget`（桌面小部件）、`CalendarSync`（系统日历同步）。

构建产物与生成文件不进仓库（见 `.gitignore`）：`android/out/`、
`android/assets/index.html`（由 `src/index.html` 生成）、`windows/publish/`、
`windows/RixuExp/bin|obj/`、一切 `*.apk` / `*.exe`。

## 网页版

直接用浏览器打开 `src/index.html`。数据存浏览器本地存储；换版本前在应用内导出完整备份。

## Android

WebView 宿主工程：把 `src/index.html` 生成 assets（仅把平台开关
`const android = false` 改为 `true`，不改内容），宿主提供通知、闹钟、小部件、
流体云（Live Updates）、日历、图标切换等原生桥。targetSdk 36，minSdk 26。
`AndroidManifest.xml` 中 `android:allowBackup="false"`：应用数据不进系统云备份/
`adb backup`，换机迁移走应用内导出/导入（导出不含 AI 密钥）。

打包（需要 JDK 17、Android SDK build-tools 与 API 36 的 `android.jar`、
自己的签名 keystore）：

```bash
ANDROID_JAR=/path/to/android-36/android.jar \
BUILD_TOOLS=/path/to/build-tools \
KEYSTORE=/path/to/your.keystore \
KEYSTORE_PASSWORD_FILE=/path/to/keystore-password.txt \
bash android/build_apk.sh
```

`keystore-password.txt` 两行：第 1 行 store 口令，第 2 行 key 口令。
产出 `android/out/signed.apk`（apksigner v1+v2+v3 签名、zipalign，
脚本末尾自动 verify + dump badging）。

**签名红线**：keystore 与口令文件绝不进仓库、不进任何公开渠道；
覆盖升级必须同包名同签名，keystore 丢失则老用户无法覆盖升级（只能卸载重装丢数据），
务必离线多处备份。

发版改版本：改 `android/AndroidManifest.xml` 的 `versionCode`（递增）与
`versionName`，并与 Windows 的版本号保持一致。

## Windows

WebView2 宿主单文件 exe，NSIS 打包为安装程序：当前用户安装、快捷方式、卸载注册、
覆盖升级保数据（数据目录 `%LocalAppData%\RixuExp\WebView2` 不动）。

打包（需要 .NET 8 SDK；NSIS 可选，没有则只出 exe）：

```bash
bash windows/build_windows.sh 3.6.14 30614   # 版本号 + build 号，可省略
```

脚本会同步 `RixuExp.csproj` 与 `rixu.nsi` 里的版本号，
`dotnet publish` 出自包含单文件 exe，复制为 `windows/rixu-app.exe`
（NSIS 脚本按此名取文件），再 `makensis rixu.nsi` 出 `Rixu-Setup-<版本>.exe`。
在 Windows 本机打包时也可用 Visual Studio / `dotnet publish` 手工完成同样步骤；
宿主内嵌的 html 始终是仓库 `src/index.html` 原样内容。

## 发布前验收（强制）

1. 防溢出门禁：`node scripts/overflow-check.mjs`，5 尺寸 × 3 字号 × 8 页面共 120 状态，0 失败才可打包。规范见 `docs/防溢出规范.md`。
2. 双端实跑核心流程：创建任务、倒计时、AI 接入（mock）、闹钟登记、自由编辑。
3. 安全检查：源码无硬编码密钥、Cookie、个人数据；导出备份不含密钥；
   仓库内无 keystore/口令/构建产物（`.gitignore` 已覆盖，提交前再扫一遍）。
