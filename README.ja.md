<p align="center"><img src="docs/banner.svg" alt="Rixu" width="100%"></p>

<p align="center">
  <a href="https://github.com/yuwenlei9/rixu/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/yuwenlei9/rixu?style=flat-square&color=2563eb"></a>
  <a href="https://github.com/yuwenlei9/rixu/releases"><img alt="Downloads" src="https://img.shields.io/github/downloads/yuwenlei9/rixu/total?style=flat-square&color=10b981"></a>
  <img alt="Platform" src="https://img.shields.io/badge/platform-Android%20%7C%20Windows%20%7C%20Web-44403c?style=flat-square">
  <img alt="Offline first" src="https://img.shields.io/badge/offline--first-no%20account-f59e0b?style=flat-square">
  <a href="LICENSE"><img alt="License CC BY-NC 4.0" src="https://img.shields.io/badge/license-CC%20BY--NC%204.0-78716c?style=flat-square"></a>
  <a href="https://github.com/yuwenlei9/rixu/stargazers"><img alt="Stars" src="https://img.shields.io/github/stars/yuwenlei9/rixu?style=flat-square&color=f5c542"></a>
</p>

<p align="center"><a href="https://github.com/yuwenlei9/rixu/releases/latest"><img alt="ダウンロード" src="https://img.shields.io/badge/%E2%AC%87%20ダウンロード-Android%20%2F%20Windows-2563eb?style=for-the-badge"></a></p>

# 日序 Rixu

[中文](README.md) · [English](README.en.md) · **日本語**

> 効率的で、シンプルで信頼できて、カスタマイズが楽しい —— 完全カスタマイズ可能・オフライン優先のデイリープランナー。

日序はタスク、カウントダウン、習慣、日記、メモ、カレンダー、ポモドーロタイマー、AIアシスタントを1つのアプリにまとめ、スマホとPCそれぞれに合ったレイアウトを用意しています。設計原則は3つ：**効率**（一言で記録、ワンステップ作成）、**シンプルで信頼できる**（オフライン動作、データは自分の手元に）、**楽しさ**（テーマ、相棒、レイアウト、プラグインすべてカスタマイズ可能）。

現在のバージョン：**3.6.15**（build 30615、データ schema v7）

## スクリーンショット

| Today | List | Habits |
|---|---|---|
| ![Today](screenshots/today.jpg) | ![List](screenshots/list.jpg) | ![Habits](screenshots/habit.jpg) |

| Settings | AI assistant | AI balance |
|---|---|---|
| ![Settings](screenshots/settings.jpg) | ![AI assistant](screenshots/ai-assistant.jpg) | ![AI balance](screenshots/ai-balance.jpg) |

| AI features | Desktop |
|---|---|
| ![AI features](screenshots/ai-features.jpg) | ![Desktop](screenshots/desktop.png) |

> スクリーンショットはすべてサンプルデータです（画像内に「示例数据」と表示）。実在のタスク・カウントダウン・口座残高は含まれず、AI残高はデモ値です。素材の出典は [docs/ASSETS.md](docs/ASSETS.md) を参照。

## 主な機能

- **今日とタスク**：カウントダウンの大数字を最上部に、旧暦バー、二つの最重要タスク、ツール棚、コンパクトなタスクリスト。自然言語の時間解析で素早く記録。リスト／タイムライン／カンバン／本物の2×2四象限／プロジェクトの5ビュー。
- **カウントダウン**：Days Matter風の大数字と色付き日数ブロック、継続カウント、毎年繰り返す誕生日、テンプレート、祝日カウントダウン、ポモドーロ連動のマルチタイマー。
- **カレンダーと旧暦**：月／週ビュー、オフライン内蔵の中国旧暦（1900–2100）、二十四節気、伝統祝日、2026–2027年の法定祝日と振替休日。システムカレンダー同期（Android）とICS入出力（PC）。
- **習慣・日記・メモ**：365日ヒートマップ、休んでもリセットされない罪悪感ゼロ設計。気分／活動日記と写真ウォール。チェックリスト、落書き、音声メモ付きのウォーターフォールメモ。
- **ポモドーロと相棒**：3種の文字盤、カスタム背景とホワイトノイズ。オリジナル2D相棒「小序」は4つの表情を持ち、画像・配色・性格・台詞すべてカスタマイズ可能。活力で機能がロックされることはありません。
- **AIアシスタント（BYOK）**：3ステップ接続（プロバイダ選択→キー入力→テスト）。DeepSeek／智譜／SiliconFlow／通義千問／Kimi／OpenAI／ローカルOllamaプリセット、OpenAI互換APIにも対応。自然言語でタスク作成、自動分類、計画生成、日記推敲、意図判定（指示／雑談／質問）付きアシスタント対話、確認と取り消し付きのアプリ全操作、任意の能動的ケア、AIページ内のみの残高・使用量表示、ローカル保存のチャット履歴とAIログ、自己診断。
- **通知（Android）**：アラーム級リマインダー（ベル・振動・全画面は個別にオフ可能）、Android 16 Live Updates／ColorOS流体雲対応、カウントダウン＋今日のタスクを表示するホームウィジェット、切替可能なランチャーアイコン。
- **カスタマイズ**：5テーマ＋8色トークン、背景・バナー・相棒画像の差し替え、全ページ自由編集（順序／サイズ／表示）、下部ナビの並べ替え、モジュールと下部ページの相互変換、文字サイズとリスト密度、項目別権限の宣言型プラグイン。
- **プライバシーとデータ**：オフライン優先、アカウント不要、バックエンドなし、クラウド同期なし。項目単位マージのバックアップ入出力。エクスポートはデフォルトで暗号化され、パスフレーズ強度表示と平文時の二重警告があります。APIキーはOSキーストア（Android Keystore／Windows DPAPI）に保存され、接続先ホストに紐付きます。ホスト変更時はキーが消去され再テストが必要です。カスタムホストは初回確認が必要です。Web版にはOSキーストアがないため、平文保存前に明確に警告します。キーはエクスポートから除去されます。

## インストール

- **Android**：Releasesから `Rixu-*.apk` をダウンロードしてインストール。APKは自己署名で商用コード署名がないため、「不明なソース」などのセキュリティ警告が表示されるのは正常です。本リポジトリのReleasesから取得したファイルのみ許可してください。上書きアップグレードでデータ保持。
- **Windows**：ReleasesのNSISインストーラ（ユーザー単位インストール、ショートカット、アンインストーラ付き）。インストーラは未署名のため、Windows SmartScreenのセキュリティ警告が表示されるのは正常です。本リポジトリのReleasesから取得したことを確認してから「詳細情報 → 実行」を選択してください。
- **Webで試す**：`src/index.html` をブラウザで開くだけ。アプリ全体が単一HTMLファイルです。

## 権限（Android）

| 権限 | 用途 | タイミング |
|---|---|---|
| インターネット | 設定したAIエンドポイント／WebDAVへの接続 | AIやWebDAVを手動で使うときのみ。デフォルトはオフライン |
| 通知 | タスク／カウントダウン／メモのリマインダー | リマインダーを有効化した後 |
| プロモート通知 | ポモドーロ／タイマーの Live Updates アイランド | タイマー実行中 |
| 正確なアラーム | アラーム級の定時リマインダー | 設定した時刻 |
| フルスクリーンインテント | 全画面の鳴動UI | アラーム発火時（ベル／振動は個別にオフ可能） |
| フォアグラウンドサービス（メディア再生） | ホワイトノイズ／鳴動を維持 | ポモドーロ／鳴動中 |
| ウェイクロック | 画面オフで鳴動が途切れないように | 鳴動中 |
| 振動 | リマインダーの振動 | リマインダー時（オフ可能） |
| 起動完了 | 再起動後にリマインダーを復元 | 端末再起動後 |
| カレンダー読み書き | 専用カレンダー「日序」への書き込み（予備リマインダー） | カレンダー同期を有効化したときのみ |

連絡先・位置情報・SMS・通話履歴・カメラ・マイクの権限は要求しません。Windows版は管理者権限不要のユーザー単位インストール、Web版は有効化時にのみブラウザ通知権限を求めます。詳細は [PRIVACY.md](PRIVACY.md) と [SECURITY.md](SECURITY.md) を参照。

### ダウンロード検証（SHA256）

パッケージに商用コード署名はありません（自己署名APK、未署名Windowsインストーラ）。本リポジトリのReleasesからのみダウンロードし、ハッシュを確認してください。一致しない場合はインストールしないでください：

| ファイル | SHA256 |
|---|---|
| `Rixu-3.6.15.apk` | `f2d86e4ec6458ad2d4f69542d007f70a107db662f4be06dbdf52c059bba3b669` |
| `日序安装包.exe`（Windowsインストーラ） | `020c2d692d49d411d972d652268714f30421e33553055694984c62646b936e42` |

## ビルド

[docs/BUILDING.md](docs/BUILDING.md) を参照。ソースは単一HTML（`src/index.html`）で、Android／WindowsホストがWebViewで包みます。

## ロードマップ

macOS／Linux／iOS／HarmonyOS版、PWAオフライン対応、プラグインスクリプトサンドボックス、テーマと相棒パックの拡充。

## ライセンス

[CC BY-NC 4.0](LICENSE) © 2026 yun (yuwenlei9)。個人利用その他の非商用目的での使用・改変・共有は、出典表示を条件に許可されます。**作者の事前の書面による同意なく、販売、有料サービス、商用製品への組み込みなど、いかなる商用利用も禁止します。** **商用ライセンス**は本リポジトリのIssuesから作者へ連絡してください（タイトルに「商用授权」）。書面合意まではいかなる商用権も付与されません。**名称「日序」／「Rixu」、アプリアイコン、相棒キャラクター「小序」のアートワークはライセンス対象外です。** 再配布する派生版は名称とアイコンを変更し、作者の推奨を暗示してはなりません。
