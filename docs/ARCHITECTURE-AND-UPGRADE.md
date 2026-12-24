# 日序架构与升级手册（方便 Muse 自身升级）
## 分层
- src/index.html 单文件界面业务（双端共用，唯一源）；android/assets/index.html 由构建脚本生成（仅平台开关）。
- android/ Java 原生壳；windows/ C# WebView2 壳（托盘/DPAPI/资源包服务/Wallpaper Engine 导出）。
- scripts/ Python 校验修复 + Node 防溢出门控；native/ Rust 合并引擎、Go 局域网同步原型。
- 资源包 android/assets/{fonts,younuo,younuo-outfits,wallpapers} 与 windows/assets-pack 同步，按需加载。
## 一键构建
APK: ANDROID_JAR/BUILD_TOOLS/KEYSTORE/KEYSTORE_PASSWORD_FILE 环境变量 + bash android/build_apk.sh
Windows: DOTNET=... bash windows/build_windows.sh <version> <build>
门控: node scripts/overflow-check.mjs src/index.html（120 状态，失败禁打包）
## 升级规范
1. 版本三处同步：src 内 appVersion/build、AndroidManifest versionCode+1、windows csproj/nsi（构建脚本参数）。
2. 新功能优先文末独立层 + 注释标版本，禁止改旧层行为；样式冻结新增补丁块趋势，中期合并回主块（现 23 style 块/148 !important，含历史层，如实记录）。
3. 默认值变更只迁移旧默认，用户自定义永不覆盖。
4. 每版 CHANGELOG + docs/RELEASE-x.md + SHA256；snapshot push 文本文件，Release 附件工具缺失时如实报。
5. 真机未验项必须标注，不宣称已验证。
## 体积-收益对照（3.6.18）
| 体积 | 内容 | 收益 |
|---|---|---|
| 7.5MB | Noto Sans CJK 常用字子集 woff2 (OFL) | 双端离线一致排版 |
| 16MB | 尤诺四套装扮高清 PNG（作者自有） | 陪伴/壁纸素材可换 |
| 3.9MB | 尤诺四状态高清 PNG | 表情形象清晰 |
| 0.44MB | 五主题壁纸 1440x2560（程序生成） | 主题背景包 |
| Windows exe 72MB | .NET 自包含+WebView2 宿主 | 免装运行时 |
灌水砍除：无本地模型（授权/体积收益不成比，路线图）、无重复压缩包。
## 默认排布与缺口
默认首页：倒计时置顶→首要任务→快速记录→任务列表→陪伴条（使用频率排序，全可自定义）。
缺口清单（待 yun 定）：本地小模型分类、Rust/Go 编译嵌入、Windows 关窗 Toast 提醒、系统日历 Outlook COM、style 块合并重构。
