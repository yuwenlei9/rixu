# 构建说明

## 源码结构

```
src/index.html        唯一源文件（单文件应用，离线可用）
docs/                 构建与规范文档
scripts/              验收脚本（防溢出门禁）
windows/rixu.nsi      Windows NSIS 安装包脚本
screenshots/          README 截图
```

## 网页版

直接用浏览器打开 `src/index.html`。数据存浏览器本地存储；换版本前在应用内导出完整备份。

## Android

WebView 宿主工程：把 `src/index.html` 放入 assets，宿主提供通知、闹钟、小部件、流体云（Live Updates）、日历、图标切换等原生桥。targetSdk 36，minSdk 26。打包后用 apksigner v1+v2+v3 签名并 zipalign。覆盖升级需同包名同签名。

## Windows

WebView2 宿主单文件 exe，NSIS 打包为安装程序（见 `windows/rixu.nsi`）：当前用户安装、快捷方式、卸载注册、覆盖升级保数据（数据目录 `%LocalAppData%\RixuExp\WebView2` 不动）。

## 发布前验收（强制）

1. 防溢出门禁：`node scripts/overflow-check.mjs`，5 尺寸 × 3 字号 × 8 页面共 120 状态，0 失败才可打包。规范见 `docs/防溢出规范.md`。
2. 双端实跑核心流程：创建任务、倒计时、AI 接入（mock）、闹钟登记、自由编辑。
3. 安全检查：源码无硬编码密钥、Cookie、个人数据；导出备份不含密钥。
