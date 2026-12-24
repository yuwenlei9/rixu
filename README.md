<p align="center"><img src="docs/banner.svg" alt="日序 Rixu — 高效、简洁可靠、可玩性高" width="100%"></p>

<p align="center">
  <a href="https://github.com/yuwenlei9/rixu/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/yuwenlei9/rixu?style=flat-square&color=2563eb"></a>
  <a href="https://github.com/yuwenlei9/rixu/releases"><img alt="Downloads" src="https://img.shields.io/github/downloads/yuwenlei9/rixu/total?style=flat-square&color=10b981"></a>
  <img alt="Platform" src="https://img.shields.io/badge/platform-Android%20%7C%20Windows%20%7C%20Web-44403c?style=flat-square">
  <img alt="Offline first" src="https://img.shields.io/badge/offline--first-no%20account-f59e0b?style=flat-square">
  <a href="LICENSE"><img alt="License CC BY-NC 4.0" src="https://img.shields.io/badge/license-CC%20BY--NC%204.0-78716c?style=flat-square"></a>
  <a href="https://github.com/yuwenlei9/rixu/stargazers"><img alt="Stars" src="https://img.shields.io/github/stars/yuwenlei9/rixu?style=flat-square&color=f5c542"></a>
</p>

<p align="center"><b>中文</b> · <a href="README.en.md">English</a> · <a href="README.ja.md">日本語</a></p>

<p align="center"><b>一款完全可自定义、离线优先的每日计划软件</b><br>
任务 · 倒计时 · 习惯 · 日记 · 便签 · 农历日历 · 番茄钟 · AI 助手，一个应用装下</p>

<p align="center">
  <a href="https://github.com/yuwenlei9/rixu/releases/latest"><img alt="下载 Android APK" src="https://img.shields.io/badge/%E2%AC%87%20Android%20APK-%E4%B8%8B%E8%BD%BD-2563eb?style=for-the-badge"></a>
  <a href="https://github.com/yuwenlei9/rixu/releases/latest"><img alt="下载 Windows 安装包" src="https://img.shields.io/badge/%E2%AC%87%20Windows-%E4%B8%8B%E8%BD%BD-10b981?style=for-the-badge"></a>
  <a href="src/index.html"><img alt="单文件网页版" src="https://img.shields.io/badge/%E7%BD%91%E9%A1%B5%E7%89%88-%E5%8D%95%E6%96%87%E4%BB%B6-f59e0b?style=for-the-badge"></a>
</p>

| ✨ 为什么选日序 | |
|---|---|
| 🚀 **高效** | 随口就记、一步创建，自然语言解析「明早八点取药」；今日首屏一眼看全 |
| 🔒 **简洁可靠** | 离线可用、无后端无账号，数据在自己手里；加密备份、密钥进系统密钥库 |
| 🎨 **可玩性高** | 五主题逐色自定义、全站界面自由编辑、原创陪伴「尤诺」、声明式插件 |
| 🤖 **AI 助手** | BYOK 自带密钥（DeepSeek/智谱/Kimi/Ollama…），一句话建任务、分类、安排今天 |
| ⏳ **倒计时** | Days Matter 式大数字、农历节假日、桌面小部件、闹钟级提醒、流体云通知岛 |

<p align="center">
  <img src="screenshots/today.jpg" width="19%" alt="今日">
  <img src="screenshots/list.jpg" width="19%" alt="清单">
  <img src="screenshots/habit.jpg" width="19%" alt="习惯">
  <img src="screenshots/ai-assistant.jpg" width="19%" alt="AI 助手">
  <img src="screenshots/settings.jpg" width="19%" alt="设置">
</p>
<p align="center"><img src="screenshots/desktop.png" width="82%" alt="电脑今日页"></p>

> 截图全部使用示例数据，不含真实任务与账户余额。素材来源见 [docs/ASSETS.md](docs/ASSETS.md)。当前版本 **3.6.16**（build 30616，schema v7）。

## 功能一览

### 今日与任务
- 今日页首屏：倒计时大数字区在正上方，农历条、双首要任务、工具架、任务列表紧凑排版，一眼看全。
- 快速输入随口就记，自然语言解析时间（「明早八点取药」），去向可选倒计时 / 任务 / 便签 / 日记 / AI 助手。
- 清单页：列表 / 时间轴 / 看板 / 真 2×2 四象限 / 项目五种视图，筛选带计数，多选、长按菜单、逐条操作。
- 首要任务可设 1 或 2 个并排，卡片大小长宽字号可调。

### 倒计时
- Days Matter 式大数字 + 彩色天数块（蓝倒数 / 橙正数），多倒计时、置顶、归档分区。
- 正计时坚持计数、目标天数进度环、里程碑提示；每周 / 每月 / 每年重复自动滚动（生日、纪念日）。
- 模板一键添加（生日 / 旅行 / 考试 / 坚持 100 天），节假日倒计时一键添加，提前提醒组合（当天 / 1 / 7 / 30 天）。
- 多开独立计时器，结束响铃 + 通知，可一键转番茄、转任务并回链。

### 日历与农历
- 月 / 周双视图，离线内置农历（1900–2100）、干支生肖、二十四节气、传统节日、2026–2027 法定节假日与调休（其他年份显示传统节日与节气）。
- 黄历宜忌可选（默认关，仅供参考）；点日期看详情、一键加倒计时。
- 系统日历同步：安卓写入专用日历「日序」带系统提醒，与应用闹钟双保险；电脑端 ICS 导入 / 导出。

### 习惯、日记、便签
- 习惯：全年 365 天热力图、任意日期补记、CSV 导出、统计卡；打卡不搞愧疚惩罚，休息不扣分、不断签清零。
- 日记：心情 / 活动记录、照片墙、往年今日、活动-心情关联、PIN 遮挡。
- 便签：瀑布流、清单混排直接勾选、文件夹、涂鸦、提醒、语音存便签，可转任务 / 日记 / 习惯。

### 番茄钟与陪伴
- 番茄钟三种表盘（圆环 / 大数字 / 进度条）、自定义背景与白噪音（程序生成雨 / 海浪 / 风等，也可上传音频）。
- 原创 2D 陪伴「尤诺」：四种表情与动画；形象、配色、性格、台词、声音完全可自定义，活力不锁任何功能。
- 陪伴与成长：晨间规划、晚间收尾、奖励兑换、足迹徽章、时光胶囊；接入 AI 后合并进 AI 技能区。

### AI 助手（BYOK，自带密钥）
- 三步接入：选供应商 → 填密钥 → 测试连接。预设 DeepSeek / 智谱 / 硅基流动 / 通义千问 / Kimi / OpenAI / 本机 Ollama，也可自定义 OpenAI 兼容接口。
- 11 个功能：自然语言建任务、自动分类、拆解目标、生成计划、日记润色、便签整理、倒计时建议、习惯建议、每日小结、助手对话、制作插件；结果可编辑、一键采纳写入。
- 助手能读任务 / 倒计时 / 习惯上下文帮你安排今天；意图识别区分指令 / 闲聊 / 提问，闲聊不误建任务。
- 快速输入选「AI 助手」可就地执行建任务、分类、安排、查倒计时，不跳转。
- AI 全操作：任务增删改完成、倒计时、习惯打卡、日记便签、番茄、主题、页面跳转、统计查询；危险操作先确认，全部可撤销。
- 主动关怀（可关、频率可调）：晨间推荐、倒计时临近提醒、久未记录关心，不说教。
- 余额与用量（仅在 AI 界面内）：支持接口查余额的供应商自动查询，其余用 token 估算；低余额提醒、每日花费 14 天图表。
- 聊天记录与 AI 调用日志本地保存，可搜索、导出、清空。
- 应用自检：数据完整性、权限、闹钟、AI 接入等诊断，AI 解读建议，一键安全修复。

### 通知与系统集成（Android）
- 系统闹钟级提醒：精确闹钟登记、铃声 + 震动 + 全屏提醒（响铃 / 振动可分别关），开机自动恢复，设置里可自检测试响铃。
- 通知岛 / 流体云：番茄钟与计时器进行中通知接入 Android 16 Live Updates（ColorOS 流体云），带进度与暂停 / 继续 / 结束按钮。
- 桌面小部件：倒计时 + 今日任务双显，可勾选完成，多尺寸可缩放。
- 桌面图标 5 款预设可切换，自定义图可建带图快捷方式。

### 完全可自定义
- 五套主题（清爽晨光 / 温暖纸感 / 精致工程 / 星蓝 / 月白）各带浅深八色，可逐色自定义、导入导出主题包；自定义背景图（默认清晰，虚化可选）、横幅、水印、字体。
- 全站界面自由编辑：每个页面模块可调顺序、大小、显隐；今日模块与底部导航页可互相转换；全局字号、列表密度、倒计时大数字可调。
- 声明式插件（quote / countdown / add / habit / tool），导入默认停用、点击才运行、权限强绑定；无脚本层，这是安全边界。
- 功能自定义集中页、权限中心逐项说明用途与撤销路径。

## 安装

### Android
下载 Release 里的 `Rixu-3.6.16.apk`，传到手机点开安装；覆盖升级直接装新版，数据保留。提示未知来源时允许本次安装即可。包名 `app.rixu.plan.exp`，自签名，未上架应用商店。**安装包未做商业代码签名，安装时出现未知来源 / 安全提示属正常现象**；请只从本仓库 Release 下载，并自行核对来源。

### Windows
下载 Release 里的 `日序安装包.exe`，双击按中文向导安装（当前用户目录，无需管理员），自动建桌面与开始菜单快捷方式，带卸载程序。覆盖升级保数据。**安装包未签名，Windows SmartScreen 出现安全提示属正常现象**；确认文件来自本仓库 Release 后，选「更多信息 → 仍要运行」。需要 Edge WebView2 Runtime。

### 下载校验（SHA256）

安装包未做商业代码签名（Android 自签名、Windows 未签名），请只从本仓库 Release 下载并核对哈希，不一致不要安装：

| 文件 | SHA256 |
|---|---|
| `Rixu-3.6.16.apk` | `f8e61550cb61214a5a1099e81d125cd8b9267a4ccc83c4586ec288a540f929fc` |
| `Rixu-Setup-3.6.16.exe` | `3ab4b6b19ef63338f851a2c9c6c5071244ecd2b09d827e9b103f529ae7ab8820` |
| `日序安装包.exe` | `020c2d692d49d411d972d652268714f30421e33553055694984c62646b936e42` |

### 网页 / 单文件
`src/index.html` 是唯一源文件，单文件离线可用，浏览器直接打开即可（数据按浏览器存储隔离；换版本前先导出备份）。

## 权限说明（Android）

| 权限 | 用途 | 何时用到 |
|---|---|---|
| 网络（INTERNET） | 连接你配置的 AI 接口 / WebDAV | 仅你手动使用 AI 或 WebDAV 时；默认不联网 |
| 通知（POST_NOTIFICATIONS） | 任务 / 倒计时 / 便签提醒 | 你开启提醒后 |
| 推广通知（POST_PROMOTED_NOTIFICATIONS） | 番茄钟 / 计时器通知岛（Android 16 Live Updates / 流体云） | 番茄钟或计时器运行中 |
| 精确闹钟（SCHEDULE_EXACT_ALARM / USE_EXACT_ALARM） | 闹钟级准时提醒 | 你设定的提醒时间到点 |
| 全屏提醒（USE_FULL_SCREEN_INTENT） | 到点全屏响铃界面 | 闹钟级提醒触发时（可在设置关响铃 / 振动） |
| 前台服务（FOREGROUND_SERVICE / 媒体播放） | 番茄钟白噪音与响铃不被系统杀掉 | 番茄钟 / 响铃运行中 |
| 保持唤醒（WAKE_LOCK） | 响铃期间不息屏中断 | 提醒响铃时 |
| 振动（VIBRATE） | 提醒振动 | 提醒触发时（可单独关） |
| 开机自启（RECEIVE_BOOT_COMPLETED） | 开机后恢复已登记的提醒 | 设备重启后 |
| 日历读写（READ / WRITE_CALENDAR） | 写入专用日历「日序」做系统提醒双保险 | 仅你开启系统日历同步时 |

不申请通讯录、定位、短信、通话记录、相机、麦克风等权限。Windows 版无系统权限申请（当前用户目录安装，无需管理员）；网页版仅在你点开时请求浏览器通知权限。隐私细节见 [PRIVACY.md](PRIVACY.md)，安全与下载校验见 [SECURITY.md](SECURITY.md)。

## 数据与隐私

- **离线优先、无后端、无账号**：默认不联网；只有你手动使用 AI 或 WebDAV 时才连接你自己填的地址。
- **数据在自己手里**：跨设备靠导出 / 导入完整备份文件（逐条合并、冲突预览、导入前快照），或手动 WebDAV 加密快照。
- **密钥进系统密钥库**：安卓版存 Android Keystore、Windows 版存 DPAPI（当前用户加密），与接口域名绑定，更换域名自动清密钥并需重新测试验证；自定义接口域名首次使用需确认。网页版无系统密钥库，保存时会明确警告明文存储。导出备份自动剥离密钥。
- **导出默认加密**（PBKDF2-SHA256 60 万次 + AES-256-GCM），带口令强度提示、常见弱口令拦截；改明文导出需两次警告确认。日记 PIN 只是界面遮挡，不是加密。
- 仓库源码经安全检查：无硬编码密钥、Cookie 或个人数据。详见 [PRIVACY.md](PRIVACY.md) 与 [SECURITY.md](SECURITY.md)。

## 从源码构建

见 [docs/BUILDING.md](docs/BUILDING.md)。简述：`src/index.html` 为唯一源；Android 为 WebView 宿主打包，Windows 为 WebView2 宿主 + NSIS 安装包（`windows/rixu.nsi`）。打包前强制跑防溢出验收门禁（`scripts/overflow-check.mjs`，规范见 `docs/防溢出规范.md`）。

## 版本历史（摘要）

- **3.6.16** 导出一并带上系统待办（系统日历事件进备份/ICS/TXT，导入可转任务）；后台通知加固（闹钟双登记、通知先行、解锁/开机恢复、自启动入口、提醒槽 64 任务优先）。
- **3.6.15** AI 密钥进系统密钥库（Keystore/DPAPI）、自定义域名首次确认与改域名清密钥复验、导出默认加密强化（强度提示/明文双警告）、许可证补商用授权与名称图标声明。
- **3.6.14** 页面紧凑化，首屏信息密度提升。
- **3.6.13** 原创尤诺形象、陪伴并入 AI 技能区。
- **3.6.12** AI 时间解析预览、意图识别、全操作。
- **3.6.10** AI 余额用量模块、快速输入 AI 就地执行、防溢出门禁。
- **3.6.9** AI 助手独立页、11 功能、主动关怀、自检、聊天记录与日志。
- **3.6.4** 农历节气节假日、双首要任务、模块折叠、响铃振动开关。
- **3.6.2** 闹钟时钟级提醒、Days Matter 倒计时、系统日历同步、模块化布局、流体云。
- **3.6.1** 倒计时模块（学 GitHub 开源项目设计）、桌面小部件。
- **3.6.0** 正式改名「日序」，NSIS 安装包、蓝勾图标、通知岛。
- 更早：3.5.x 五主题、模块深度、BYOK、权限中心；3.5.2 信息架构与今日 / 清单分工。

## 路线图

- macOS / Linux / iOS / 鸿蒙形态。
- 正式签名与应用商店上架。
- 插件沙箱脚本层与 AI 工具层（在安全边界内评估）。
- 更多倒计时小部件样式与主题包分享。

## 已知限制

- 无后端同步；iOS 包暂未提供。
- 插件不支持脚本（安全边界）。
- 节假日调休内置 2026–2027 数据，其他年份只显示传统节日与节气。
- Windows 提醒需程序运行 / 托盘；Android 提醒受系统省电策略影响，可在设置里做保活自检。
- 安装包未做商业代码签名（Android 自签名、Windows 未签名），安装时出现未知来源 / SmartScreen 安全提示属正常现象；请只从本仓库 Release 下载。

## 许可证

本项目采用 [CC BY-NC 4.0](LICENSE)（署名—非商业性使用）许可证。允许个人及非商业用途使用、修改和分享（须署名）；**未经作者 yun (yuwenlei9) 事前书面同意，禁止任何商业使用**，包括销售、收费服务或商业产品集成。**商用授权**请通过本仓库 Issues 联系作者（标题注明「商用授权」），未达成书面协议前不授予任何商业权利。**名称「日序」/「Rixu」、应用图标与陪伴形象「尤诺」不在授权范围内**，再分发的派生版本须更换名称与图标、不得暗示作者背书。欢迎提 Issue 反馈。

## 致谢

倒计时模块设计参考了 CountAway、Sahl、Daymark 等开源项目（只学设计，未复制代码）。
