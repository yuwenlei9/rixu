using System.Drawing.Drawing2D;
using System.Reflection;
using System.Runtime.InteropServices;
using System.Text;
using System.Linq;
using System.Text.Json;
using Microsoft.Web.WebView2.Core;
using Microsoft.Web.WebView2.WinForms;
using Microsoft.Win32;

namespace RixuExp;

internal static class Program
{
    private const string WindowTitle = "日序";
    private static Mutex? _mutex;

    [DllImport("user32.dll", CharSet = CharSet.Unicode)]
    private static extern IntPtr FindWindow(string? lpClassName, string lpWindowName);

    [DllImport("user32.dll")]
    private static extern bool SetForegroundWindow(IntPtr hWnd);

    [DllImport("user32.dll")]
    private static extern bool ShowWindow(IntPtr hWnd, int nCmdShow);

    private const int SW_RESTORE = 9;

    [STAThread]
    private static void Main()
    {
        _mutex = new Mutex(true, "RixuPerfect352SingleInstanceMutex", out bool createdNew);
        if (!createdNew)
        {
            // 已有实例：唤起已有窗口后退出
            IntPtr hwnd = FindWindow(null, WindowTitle);
            if (hwnd != IntPtr.Zero)
            {
                ShowWindow(hwnd, SW_RESTORE);
                SetForegroundWindow(hwnd);
            }
            return;
        }

        Application.SetHighDpiMode(HighDpiMode.PerMonitorV2);
        Application.EnableVisualStyles();
        Application.SetCompatibleTextRenderingDefault(false);
        Application.Run(new MainForm(WindowTitle));
        GC.KeepAlive(_mutex);
    }
}

internal sealed class MainForm : Form
{
    private readonly WebView2 _web = new() { Dock = DockStyle.Fill };
    private readonly NotifyIcon _tray = new();
    private readonly ContextMenuStrip _trayMenu = new();
    private readonly ToolStripMenuItem _nextItem = new("下一项提醒：暂无") { Enabled = false };
    private string? _pendingOpen; // 点击气泡后回发，如 open:t:<id>
    private string _summaryNext = "无待提醒事项";
    // 4.0 全局快捷键 Ctrl+Alt+R 快速记录（RegisterHotKey，冲突时静默降级为托盘菜单）
    [DllImport("user32.dll")] private static extern bool RegisterHotKey(IntPtr hWnd, int id, uint fsModifiers, uint vk);
    [DllImport("user32.dll")] private static extern bool UnregisterHotKey(IntPtr hWnd, int id);
    private const int HotkeyId = 0x4001;
    protected override void OnHandleCreated(EventArgs e)
    {
        base.OnHandleCreated(e);
        try { RegisterHotKey(Handle, HotkeyId, 0x0002 | 0x0001, 0x52); } catch { } // Ctrl+Alt+R
    }
    protected override void OnHandleDestroyed(EventArgs e)
    {
        try { UnregisterHotKey(Handle, HotkeyId); } catch { }
        base.OnHandleDestroyed(e);
    }
    protected override void WndProc(ref Message m)
    {
        if (m.Msg == 0x0312 && m.WParam.ToInt32() == HotkeyId) { ShowQuickRecord(); return; }
        base.WndProc(ref m);
    }
    private bool _webReady;

    public MainForm(string title)
    {
        Text = title;
        Width = 1180;
        Height = 800;
        MinimumSize = new Size(900, 600);
        StartPosition = FormStartPosition.CenterScreen;
        Icon = TrayIconFactory.CreateIcon();

        Controls.Add(_web);
        SetupTray();
        Load += async (_, _) => await InitWebViewAsync();
        FormClosed += (_, _) =>
        {
            _tray.Visible = false;
            _tray.Dispose();
        };
        // 关闭窗口不拦截：直接退出（托盘菜单「退出」同样真正退出）
    }

    private void SetupTray()
    {
        var openItem = new ToolStripMenuItem("打开日序");
        openItem.Click += (_, _) => ShowMainWindow();
        var quickItem = new ToolStripMenuItem("快捷记录 (Ctrl+Alt+R)");
        quickItem.Click += (_, _) => ShowQuickRecord();
        var autoItem = new ToolStripMenuItem("开机自启动") { CheckOnClick = true, Checked = AutostartEnabled() };
        autoItem.Click += (_, _) => SetAutostart(autoItem.Checked);
        var weItem = new ToolStripMenuItem("一键导出尤诺壁纸到 Wallpaper Engine");
        weItem.Click += (_, _) => ExportWallpaperEngine();
        var exitItem = new ToolStripMenuItem("退出");
        exitItem.Click += (_, _) => Close();

        _trayMenu.Items.Add(openItem);
        _trayMenu.Items.Add(quickItem);
        _trayMenu.Items.Add(autoItem);
        _trayMenu.Items.Add(weItem);
        _trayMenu.Items.Add(new ToolStripSeparator());
        _trayMenu.Items.Add(_nextItem);
        _trayMenu.Items.Add(new ToolStripSeparator());
        _trayMenu.Items.Add(exitItem);

        _tray.Icon = TrayIconFactory.CreateIcon();
        _tray.Text = "日序";
        _tray.ContextMenuStrip = _trayMenu;
        _tray.Visible = true;
        _tray.DoubleClick += (_, _) => ShowMainWindow();
        _tray.BalloonTipClicked += (_, _) =>
        {
            ShowMainWindow();
            if (_pendingOpen != null)
            {
                PostToPage(_pendingOpen);
                _pendingOpen = null;
            }
        };
    }

    // 开机自启动（与手机自启动入口对齐）：写当前用户 Run 键，无需管理员
    private static bool AutostartEnabled()
    {
        try { using var k = Registry.CurrentUser.OpenSubKey(@"Software\Microsoft\Windows\CurrentVersion\Run");
              return k?.GetValue("Rixu") != null; } catch { return false; }
    }
    private static void SetAutostart(bool on)
    {
        try { using var k = Registry.CurrentUser.CreateSubKey(@"Software\Microsoft\Windows\CurrentVersion\Run");
              if (on) k.SetValue("Rixu", "\"" + Application.ExecutablePath + "\"");
              else k.DeleteValue("Rixu", false); } catch { /* 注册表不可写时静默，不影响主功能 */ }
    }

    // Wallpaper Engine 一键接入：检测 Steam 安装 -> 写 web 壁纸包到 myprojects -> 尝试应用
    private void ExportWallpaperEngine()
    {
        try
        {
            string? steam = null;
            using (var k = Registry.CurrentUser.OpenSubKey(@"Software\Valve\Steam"))
                steam = k?.GetValue("SteamPath") as string;
            string[] candidates = {
                steam != null ? Path.Combine(steam, "steamapps", "common", "wallpaper_engine") : "",
                @"C:\Program Files (x86)\Steam\steamapps\common\wallpaper_engine",
                @"D:\SteamLibrary\steamapps\common\wallpaper_engine",
            };
            string? we = candidates.FirstOrDefault(d => d.Length > 0 && Directory.Exists(d));
            if (we == null)
            {
                MessageBox.Show("没检测到 Wallpaper Engine 安装。请先在 Steam 安装并运行一次 Wallpaper Engine，再点这个菜单。", "日序", MessageBoxButtons.OK, MessageBoxIcon.Information);
                return;
            }
            string proj = Path.Combine(we, "projects", "myprojects", "rixu-younuo");
            Directory.CreateDirectory(proj);
            string assets = Path.Combine(AppContext.BaseDirectory, "assets");
            string img = Path.Combine(assets, "younuo-outfits", "cream-sweater.png");
            if (File.Exists(img)) File.Copy(img, Path.Combine(proj, "younuo.png"), true);
            File.WriteAllText(Path.Combine(proj, "project.json"),
                "{\"title\":\"日序 · 尤诺\",\"type\":\"web\",\"file\":\"index.html\",\"preview\":\"younuo.png\",\"description\":\"尤诺陪伴壁纸（日序导出）\",\"general\":{\"properties\":{}}}");
            File.WriteAllText(Path.Combine(proj, "index.html"),
                "<!doctype html><meta charset=utf-8><style>html,body{margin:0;height:100%;background:linear-gradient(160deg,#26337a,#8b7fd4)}img{position:fixed;right:4vw;bottom:0;height:92vh;object-fit:contain;filter:drop-shadow(0 18px 40px rgba(0,0,0,.35))}.t{position:fixed;left:5vw;top:8vh;color:#fff;font:600 42px system-ui}.s{position:fixed;left:5vw;top:calc(8vh + 60px);color:#e6e2ff;font:20px system-ui}</style><div class=t>日序 · 尤诺</div><div class=s>星辰、思考、陪伴、灵感</div><img src=younuo.png>");
            string exe = Path.Combine(we, "wallpaper64.exe");
            if (!File.Exists(exe)) exe = Path.Combine(we, "wallpaper32.exe");
            bool applied = false;
            if (File.Exists(exe))
            {
                try { System.Diagnostics.Process.Start(exe, "-control openWallpaper -file \"" + Path.Combine(proj, "project.json") + "\""); applied = true; } catch { }
            }
            MessageBox.Show(applied
                ? "已导出并尝试应用「日序 · 尤诺」壁纸。若没切换，在 Wallpaper Engine 里选「我的壁纸」中的日序 · 尤诺。"
                : "已导出到 Wallpaper Engine 我的壁纸：「日序 · 尤诺」，在 Wallpaper Engine 里点选应用。", "日序", MessageBoxButtons.OK, MessageBoxIcon.Information);
        }
        catch (Exception ex)
        {
            MessageBox.Show("导出失败：" + ex.Message, "日序", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
    }

    private async Task InitWebViewAsync()
    {
        try
        {
            string userData = Path.Combine(
                Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
                "RixuExp", "WebView2");
            Directory.CreateDirectory(userData);

            var env = await CoreWebView2Environment.CreateAsync(null, userData);
            await _web.EnsureCoreWebView2Async(env);

            var core = _web.CoreWebView2;
            core.Settings.AreDefaultContextMenusEnabled = true;
            core.Settings.IsStatusBarEnabled = false;

            // 以稳定 origin https://rixu.exp/ 提供内嵌页面，保证 IndexedDB/localStorage 持久化
            core.AddWebResourceRequestedFilter("https://rixu.exp/*", CoreWebView2WebResourceContext.All);
            core.WebResourceRequested += (_, e) =>
            {
                var uri = new Uri(e.Request.Uri);
                if (uri.AbsolutePath is "/" or "/index.html")
                {
                    byte[] html = LoadEmbeddedHtml();
                    var stream = new MemoryStream(html);
                    e.Response = env.CreateWebResourceResponse(
                        stream, 200, "OK",
                        "Content-Type: text/html; charset=utf-8\r\nCache-Control: no-store");
                }
                else
                {
                    // 离线资源包（字体/尤诺素材/壁纸）：从安装目录 assets/ 按需服务，不预加载不拖启动
                    string rel = uri.AbsolutePath.TrimStart('/').Replace('/', Path.DirectorySeparatorChar);
                    string file = Path.Combine(AppContext.BaseDirectory, "assets", rel);
                    if (File.Exists(file) && file.StartsWith(Path.Combine(AppContext.BaseDirectory, "assets")))
                    {
                        string mime = Path.GetExtension(file).ToLowerInvariant() switch
                        { ".woff2" => "font/woff2", ".png" => "image/png", ".webp" => "image/webp", _ => "application/octet-stream" };
                        e.Response = env.CreateWebResourceResponse(
                            new FileStream(file, FileMode.Open, FileAccess.Read, FileShare.Read), 200, "OK",
                            "Content-Type: " + mime + "\r\nCache-Control: public, max-age=86400");
                    }
                    else
                    {
                        e.Response = env.CreateWebResourceResponse(
                            new MemoryStream(Array.Empty<byte>()), 404, "Not Found",
                            "Content-Type: text/plain; charset=utf-8");
                    }
                }
            };

            core.WebMessageReceived += (_, e) =>
            {
                string? msg = null;
                try { msg = e.TryGetWebMessageAsString(); } catch { /* 非字符串消息忽略 */ }
                if (msg != null) HandlePageMessage(msg);
            };

            // AI 密钥系统密钥库（DPAPI）：启动时把解密结果注入一次，页面据此判定有桥；
            // 无注入（旧宿主）时页面按无桥处理并明文警告，不会误以为已加密保存。
            var vault = VaultStore.Load();
            await core.AddScriptToExecuteOnDocumentCreatedAsync(
                "window.__rixuVault=" + JsonSerializer.Serialize(new
                {
                    backend = "dpapi",
                    secret = vault.Secret,
                    host = vault.Host,
                }) + ";");

            _webReady = true;
            core.Navigate("https://rixu.exp/");
        }
        catch (Exception ex)
        {
            MessageBox.Show(
                "WebView2 初始化失败，可能是本机缺少 Microsoft Edge WebView2 Runtime。\n" +
                "请到微软官网下载安装 WebView2 Runtime 后重试。\n\n" + ex.Message,
                "日序", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
    }

    private static byte[] LoadEmbeddedHtml()
    {
        using Stream s = Assembly.GetExecutingAssembly().GetManifestResourceStream("index.html")
            ?? throw new InvalidOperationException("内嵌页面 index.html 未找到");
        using var ms = new MemoryStream();
        s.CopyTo(ms);
        return ms.ToArray();
    }

    private void PostToPage(string message)
    {
        if (_webReady)
            _web.CoreWebView2.PostWebMessageAsString(message);
    }

    private void ShowMainWindow()
    {
        Show();
        if (WindowState == FormWindowState.Minimized)
            WindowState = FormWindowState.Normal;
        Activate();
        BringToFront();
    }

    private void HandlePageMessage(string msg)
    {
        try
        {
            if (msg.StartsWith("notify:open:", StringComparison.Ordinal))
            {
                // notify:open:t:<id>|<标题> 或 notify:open:h:<id>|<标题>
                string rest = msg["notify:open:".Length..];
                int bar = rest.IndexOf('|');
                string dest = bar >= 0 ? rest[..bar] : rest;          // t:<id> / h:<id>
                string text = bar >= 0 ? rest[(bar + 1)..] : "日序提醒";
                _pendingOpen = "open:" + dest;
                _tray.ShowBalloonTip(8000, "日序", text, ToolTipIcon.Info);
            }
            else if (msg.StartsWith("notify:", StringComparison.Ordinal))
            {
                _pendingOpen = null;
                _tray.ShowBalloonTip(8000, "日序", msg["notify:".Length..], ToolTipIcon.Info);
            }
            else if (msg.StartsWith("save:", StringComparison.Ordinal))
            {
                HandleSave(msg["save:".Length..]);
            }
            else if (msg.StartsWith("summary:", StringComparison.Ordinal))
            {
                HandleSummary(msg["summary:".Length..]);
            }
            else if (msg.StartsWith("ai-fetch:", StringComparison.Ordinal))
            {
                _ = HandleAiFetchAsync(msg["ai-fetch:".Length..]);
            }
            else if (msg.StartsWith("vault-set:", StringComparison.Ordinal))
            {
                bool ok = VaultStore.Save(msg["vault-set:".Length..]);
                PostToPage("vault-result:" + (ok ? "ok" : "error"));
            }
            else if (msg == "vault-clear")
            {
                VaultStore.Clear();
                PostToPage("vault-result:ok");
            }
            else if (msg == "mini")
            {
                Hide(); // 最小化到托盘（托盘图标常驻）
            }
            else if (msg == "tray")
            {
                _trayMenu.Show(Cursor.Position);
            }
            else if (msg == "ocr")
            {
                PostToPage("ocr-error:暂未接入 Windows 文字识别，请用相册提取文字后粘贴");
            }
            // saved / not-saved / mood-saved 等回执类消息无需处理
        }
        catch
        {
            // 单条桥消息失败不影响主程序
        }
    }

    // AI 原生通道：页面 fetch 跨域失败时由宿主代发（仅用户自填的 BYOK 地址，https/本机）
    private static readonly HttpClient AiHttp = new() { Timeout = TimeSpan.FromSeconds(60) };

    private async Task HandleAiFetchAsync(string payload)
    {
        string id = "";
        try
        {
            using var doc = JsonDocument.Parse(payload);
            var r = doc.RootElement;
            id = r.GetProperty("id").GetString() ?? "";
            string url = r.GetProperty("url").GetString() ?? "";
            string method = r.GetProperty("method").GetString() ?? "GET";
            string body = r.TryGetProperty("body", out var b) ? b.GetString() ?? "" : "";
            var uri = new Uri(url);
            bool local = uri.Host is "127.0.0.1" or "localhost";
            if (uri.Scheme != "https" && !(local && uri.Scheme == "http"))
                throw new InvalidOperationException("只允许 https 或本机地址");
            using var req = new HttpRequestMessage(new HttpMethod(method), uri);
            if (r.TryGetProperty("headers", out var hs))
                foreach (var h in hs.EnumerateObject())
                {
                    string v = h.Value.GetString() ?? "";
                    if (h.Name.Equals("Authorization", StringComparison.OrdinalIgnoreCase))
                        req.Headers.TryAddWithoutValidation("Authorization", v);
                    else if (h.Name.Equals("Content-Type", StringComparison.OrdinalIgnoreCase) && body.Length > 0)
                        req.Content = new StringContent(body, Encoding.UTF8, v);
                }
            if (body.Length > 0 && req.Content == null)
                req.Content = new StringContent(body, Encoding.UTF8, "application/json");
            using var resp = await AiHttp.SendAsync(req);
            string text = await resp.Content.ReadAsStringAsync();
            if (text.Length > 2_000_000) text = text[..2_000_000];
            PostToPage("ai-result:" + JsonSerializer.Serialize(new { id, status = (int)resp.StatusCode, body = text }));
        }
        catch (Exception ex)
        {
            PostToPage("ai-result:" + JsonSerializer.Serialize(new { id, error = ex.Message }));
        }
    }

    private void HandleSave(string payload)
    {
        int nl = payload.IndexOf('\n');
        if (nl < 0) return;
        string fileName = payload[..nl].Trim();
        string content = payload[(nl + 1)..];
        if (fileName.Length == 0) fileName = "日序导出.txt";

        string ext = Path.GetExtension(fileName).ToLowerInvariant();
        using var dlg = new SaveFileDialog
        {
            FileName = fileName,
            Title = "保存到",
            Filter = ext switch
            {
                ".png" => "PNG 图片 (*.png)|*.png|所有文件 (*.*)|*.*",
                ".json" => "JSON 文件 (*.json)|*.json|所有文件 (*.*)|*.*",
                ".md" => "Markdown 文件 (*.md)|*.md|所有文件 (*.*)|*.*",
                ".txt" => "文本文件 (*.txt)|*.txt|所有文件 (*.*)|*.*",
                _ => "所有文件 (*.*)|*.*",
            },
        };
        if (dlg.ShowDialog(this) != DialogResult.OK) return;

        if (ext == ".png")
        {
            string b64 = content.Trim();
            int comma = b64.IndexOf(',');
            if (b64.StartsWith("data:", StringComparison.OrdinalIgnoreCase) && comma >= 0)
                b64 = b64[(comma + 1)..];
            File.WriteAllBytes(dlg.FileName, Convert.FromBase64String(b64));
        }
        else
        {
            File.WriteAllText(dlg.FileName, content, new UTF8Encoding(false));
        }
    }

    private void HandleSummary(string json)
    {
        try
        {
            using var doc = JsonDocument.Parse(json);
            if (doc.RootElement.TryGetProperty("next", out var next) &&
                next.ValueKind == JsonValueKind.String)
            {
                _summaryNext = next.GetString() ?? _summaryNext;
            }
        }
        catch
        {
            // summary 解析失败时保留上一次
        }
        _nextItem.Text = "下一项提醒：" + _summaryNext;
        string tip = "日序\n下一项：" + _summaryNext;
        _tray.Text = tip.Length > 120 ? tip[..120] : tip;
    }

    private void ShowQuickRecord()
    {
        using var form = new Form
        {
            Text = "快捷记录",
            Width = 420,
            Height = 130,
            FormBorderStyle = FormBorderStyle.FixedDialog,
            StartPosition = FormStartPosition.CenterScreen,
            MaximizeBox = false,
            MinimizeBox = false,
            TopMost = true,
            Icon = TrayIconFactory.CreateIcon(),
        };
        var box = new TextBox
        {
            Dock = DockStyle.Top,
            PlaceholderText = "输入要记录的内容，回车保存",
            Font = new Font("Microsoft YaHei UI", 11f),
        };
        var hint = new Label
        {
            Dock = DockStyle.Bottom,
            Text = "回车发送到日序，Esc 取消",
            ForeColor = Color.Gray,
            TextAlign = ContentAlignment.MiddleCenter,
        };
        form.Controls.Add(box);
        form.Controls.Add(hint);
        box.KeyDown += (_, e) =>
        {
            if (e.KeyCode == Keys.Enter)
            {
                string text = box.Text.Trim();
                if (text.Length > 0)
                    PostToPage("quick:" + text);
                form.Close();
            }
            else if (e.KeyCode == Keys.Escape)
            {
                form.Close();
            }
        };
        form.Shown += (_, _) => box.Focus();
        form.ShowDialog();
    }
}

// AI 密钥系统密钥库（Windows DPAPI，CurrentUser 范围）：
// 密文存 %LocalAppData%\RixuExp\vault.json（仅 host + DPAPI 密文），
// 同一 Windows 用户之外无法解密；不进备份/导出。P/Invoke crypt32，免额外包。
internal static class VaultStore
{
    [StructLayout(LayoutKind.Sequential, CharSet = CharSet.Unicode)]
    private struct DataBlob
    {
        public int cbData;
        public IntPtr pbData;
    }

    [DllImport("crypt32.dll", CharSet = CharSet.Unicode, SetLastError = true)]
    private static extern bool CryptProtectData(ref DataBlob pDataIn, string? szDataDescr,
        ref DataBlob pOptionalEntropy, IntPtr pvReserved, IntPtr pPromptStruct,
        int dwFlags, out DataBlob pDataOut);

    [DllImport("crypt32.dll", CharSet = CharSet.Unicode, SetLastError = true)]
    private static extern bool CryptUnprotectData(ref DataBlob pDataIn, IntPtr ppszDataDescr,
        ref DataBlob pOptionalEntropy, IntPtr pvReserved, IntPtr pPromptStruct,
        int dwFlags, out DataBlob pDataOut);

    [DllImport("kernel32.dll")]
    private static extern IntPtr LocalFree(IntPtr hMem);

    private const int CryptProtectUiForbidden = 0x1;
    private static readonly byte[] Entropy = Encoding.UTF8.GetBytes("RixuExp.AI.Vault.v1");

    private static string VaultPath => Path.Combine(
        Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
        "RixuExp", "vault.json");

    private static byte[]? Dpapi(byte[] input, bool protect)
    {
        IntPtr inPtr = Marshal.AllocHGlobal(input.Length);
        IntPtr entPtr = Marshal.AllocHGlobal(Entropy.Length);
        try
        {
            Marshal.Copy(input, 0, inPtr, input.Length);
            Marshal.Copy(Entropy, 0, entPtr, Entropy.Length);
            var inBlob = new DataBlob { cbData = input.Length, pbData = inPtr };
            var entBlob = new DataBlob { cbData = Entropy.Length, pbData = entPtr };
            bool ok = protect
                ? CryptProtectData(ref inBlob, "Rixu AI key", ref entBlob,
                    IntPtr.Zero, IntPtr.Zero, CryptProtectUiForbidden, out var outBlob)
                : CryptUnprotectData(ref inBlob, IntPtr.Zero, ref entBlob,
                    IntPtr.Zero, IntPtr.Zero, CryptProtectUiForbidden, out outBlob);
            if (!ok) return null;
            try
            {
                byte[] result = new byte[outBlob.cbData];
                Marshal.Copy(outBlob.pbData, result, 0, result.Length);
                return result;
            }
            finally { LocalFree(outBlob.pbData); }
        }
        finally
        {
            Marshal.FreeHGlobal(inPtr);
            Marshal.FreeHGlobal(entPtr);
        }
    }

    public static (string Secret, string Host) Load()
    {
        try
        {
            if (!File.Exists(VaultPath)) return ("", "");
            using var doc = JsonDocument.Parse(File.ReadAllText(VaultPath));
            string host = doc.RootElement.TryGetProperty("host", out var h)
                ? h.GetString() ?? "" : "";
            string ct = doc.RootElement.TryGetProperty("ct", out var c)
                ? c.GetString() ?? "" : "";
            if (ct.Length == 0) return ("", "");
            byte[]? plain = Dpapi(Convert.FromBase64String(ct), protect: false);
            return plain == null ? ("", "") : (Encoding.UTF8.GetString(plain), host);
        }
        catch { return ("", ""); }
    }

    public static bool Save(string payload)
    {
        try
        {
            using var doc = JsonDocument.Parse(payload);
            string secret = doc.RootElement.TryGetProperty("secret", out var sEl)
                ? sEl.GetString() ?? "" : "";
            string host = doc.RootElement.TryGetProperty("host", out var hEl)
                ? hEl.GetString() ?? "" : "";
            if (secret.Length == 0) { Clear(); return true; }
            byte[]? ct = Dpapi(Encoding.UTF8.GetBytes(secret), protect: true);
            if (ct == null) return false;
            Directory.CreateDirectory(Path.GetDirectoryName(VaultPath)!);
            string tmp = VaultPath + ".tmp";
            File.WriteAllText(tmp, JsonSerializer.Serialize(new
            {
                host,
                ct = Convert.ToBase64String(ct),
            }), new UTF8Encoding(false));
            File.Move(tmp, VaultPath, overwrite: true);
            return true;
        }
        catch { return false; }
    }

    public static void Clear()
    {
        try { if (File.Exists(VaultPath)) File.Delete(VaultPath); } catch { }
    }
}

internal static class TrayIconFactory
{
    // 晨光日序图标（与 exe/apk/favicon 同图，内嵌 app.png）
    public static Icon CreateIcon()
    {
        try
        {
            using Stream s = Assembly.GetExecutingAssembly().GetManifestResourceStream("app.png")
                ?? throw new InvalidOperationException("app.png 未找到");
            using var bmp = new Bitmap(s);
            return Icon.FromHandle(bmp.GetHicon());
        }
        catch
        {
            return SystemIcons.Application;
        }
    }
}
