using System.Diagnostics;
using Microsoft.Web.WebView2.Core;
using Microsoft.Web.WebView2.WinForms;

namespace QbangQuery;

public sealed class MainForm : Form
{
    private const string HomeUrl = "https://fen-qb.ayjrw.cn/index.php";
    private const string AppTitle = "Q绑查询";

    private readonly WebView2 _webView;
    private readonly Button _btnBack;
    private readonly Button _btnForward;
    private readonly Button _btnReload;
    private readonly Button _btnHome;
    private readonly Label _lblTitle;

    public MainForm()
    {
        var scale = DeviceDpi > 0 ? DeviceDpi / 96f : 1f;

        AutoScaleMode = AutoScaleMode.None;
        Text = AppTitle;
        StartPosition = FormStartPosition.CenterScreen;
        BackColor = Color.White;

        var workArea = Screen.PrimaryScreen?.WorkingArea ?? new Rectangle(0, 0, 1280, 720);
        var desiredWidth = (int)Math.Round(620 * scale);
        var desiredHeight = (int)Math.Round(840 * scale);
        var minWidth = (int)Math.Round(420 * scale);
        var minHeight = (int)Math.Round(540 * scale);
        var width = Math.Min(desiredWidth, Math.Max(minWidth, workArea.Width - (int)Math.Round(40 * scale)));
        var height = Math.Min(desiredHeight, Math.Max(minHeight, workArea.Height - (int)Math.Round(50 * scale)));
        ClientSize = new Size(width, height);
        MinimumSize = new Size(minWidth, minHeight);

        try { Icon = Icon.ExtractAssociatedIcon(Application.ExecutablePath); } catch { /* ignore */ }

        var uiFont = new Font("Microsoft YaHei UI", 9F);

        var root = new TableLayoutPanel
        {
            Dock = DockStyle.Fill,
            ColumnCount = 1,
            RowCount = 2,
            Margin = Padding.Empty,
            Padding = Padding.Empty,
            BackColor = Color.White
        };
        root.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100F));
        root.RowStyles.Add(new RowStyle(SizeType.Absolute, (float)Math.Round(42 * scale)));
        root.RowStyles.Add(new RowStyle(SizeType.Percent, 100F));

        var bar = new Panel
        {
            Dock = DockStyle.Fill,
            BackColor = Color.FromArgb(37, 99, 235),
            Margin = Padding.Empty,
            Padding = new Padding(
                (int)Math.Round(8 * scale),
                (int)Math.Round(6 * scale),
                (int)Math.Round(10 * scale),
                (int)Math.Round(6 * scale))
        };

        var buttonWidth = (int)Math.Round(64 * scale);
        var buttonHeight = (int)Math.Round(28 * scale);
        var buttonGap = (int)Math.Round(5 * scale);

        var buttons = new FlowLayoutPanel
        {
            Dock = DockStyle.Left,
            AutoSize = false,
            Size = new Size(4 * (buttonWidth + buttonGap), (int)Math.Round(30 * scale)),
            WrapContents = false,
            FlowDirection = FlowDirection.LeftToRight,
            BackColor = Color.Transparent,
            Margin = Padding.Empty,
            Padding = Padding.Empty
        };

        _btnBack = MakeButton("返回", "后退", uiFont, buttonWidth, buttonHeight, buttonGap);
        _btnForward = MakeButton("前进", "前进", uiFont, buttonWidth, buttonHeight, buttonGap);
        _btnReload = MakeButton("刷新", "刷新页面 (F5)", uiFont, buttonWidth, buttonHeight, buttonGap);
        _btnHome = MakeButton("首页", "返回查询首页", uiFont, buttonWidth, buttonHeight, buttonGap);

        _webView = new WebView2
        {
            Dock = DockStyle.Fill,
            Margin = Padding.Empty,
            DefaultBackgroundColor = Color.White
        };

        _btnBack.Click += (_, _) =>
        {
            var core = _webView.CoreWebView2;
            if (core?.CanGoBack == true) core.GoBack();
        };
        _btnForward.Click += (_, _) =>
        {
            var core = _webView.CoreWebView2;
            if (core?.CanGoForward == true) core.GoForward();
        };
        _btnReload.Click += (_, _) => _webView.CoreWebView2?.Reload();
        _btnHome.Click += (_, _) => _webView.CoreWebView2?.Navigate(HomeUrl);

        buttons.Controls.AddRange(new Control[] { _btnBack, _btnForward, _btnReload, _btnHome });

        _lblTitle = new Label
        {
            Dock = DockStyle.Fill,
            ForeColor = Color.White,
            BackColor = Color.Transparent,
            TextAlign = ContentAlignment.MiddleRight,
            AutoEllipsis = true,
            Font = uiFont,
            Text = "QQ 信息查询",
            Margin = Padding.Empty
        };

        bar.Controls.Add(_lblTitle);
        bar.Controls.Add(buttons);

        root.Controls.Add(bar, 0, 0);
        root.Controls.Add(_webView, 0, 1);
        Controls.Add(root);

        KeyPreview = true;
        KeyDown += OnKeyDown;
        Load += async (_, _) =>
        {
            AdjustToScreen();
            await InitializeWebViewAsync();
        };
    }

    private void AdjustToScreen()
    {
        var area = Screen.FromControl(this).WorkingArea;
        var maxW = Math.Max(MinimumSize.Width, area.Width - 24);
        var maxH = Math.Max(MinimumSize.Height, area.Height - 24);
        if (Width > maxW) Width = maxW;
        if (Height > maxH) Height = maxH;
        Left = area.Left + Math.Max(0, (area.Width - Width) / 2);
        Top = area.Top + Math.Max(0, (area.Height - Height) / 2);
    }

    private static Button MakeButton(string text, string tip, Font font, int width, int height, int gap)
    {
        var b = new Button
        {
            Text = text,
            Font = font,
            ForeColor = Color.White,
            BackColor = Color.FromArgb(37, 99, 235),
            FlatStyle = FlatStyle.Flat,
            Height = height,
            Width = width,
            Margin = new Padding(0, 0, gap, 0),
            Padding = Padding.Empty,
            TextAlign = ContentAlignment.MiddleCenter,
            TabStop = false,
            Cursor = Cursors.Hand,
            UseVisualStyleBackColor = false
        };
        b.FlatAppearance.BorderSize = 0;
        b.FlatAppearance.MouseOverBackColor = Color.FromArgb(29, 78, 216);
        b.FlatAppearance.MouseDownBackColor = Color.FromArgb(30, 64, 175);
        new ToolTip().SetToolTip(b, tip);
        return b;
    }

    private void OnKeyDown(object? sender, KeyEventArgs e)
    {
        if (e.KeyCode == Keys.F5 || (e.Control && e.KeyCode == Keys.R))
        {
            _webView.CoreWebView2?.Reload();
            e.Handled = true;
            e.SuppressKeyPress = true;
        }
        else if (e.Alt && e.KeyCode == Keys.Left)
        {
            var core = _webView.CoreWebView2;
            if (core?.CanGoBack == true) core.GoBack();
            e.Handled = true;
        }
        else if (e.Alt && e.KeyCode == Keys.Right)
        {
            var core = _webView.CoreWebView2;
            if (core?.CanGoForward == true) core.GoForward();
            e.Handled = true;
        }
    }

    private async Task InitializeWebViewAsync()
    {
        _lblTitle.Text = "正在加载…";

        try
        {
            var userDataFolder = Path.Combine(
                Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
                "QbangQuery", "WebView2");
            Directory.CreateDirectory(userDataFolder);

            var env = await CoreWebView2Environment.CreateAsync(null, userDataFolder);
            await _webView.EnsureCoreWebView2Async(env);

            var core = _webView.CoreWebView2;
            core.Settings.IsStatusBarEnabled = false;
            core.Settings.AreDevToolsEnabled = false;
            core.Settings.AreDefaultContextMenusEnabled = true;
            core.Settings.IsZoomControlEnabled = true;

            core.DocumentTitleChanged += (_, _) => UpdateDocumentTitle();
            core.SourceChanged += (_, _) => UpdateNavigationState();
            core.NavigationCompleted += (_, e) =>
            {
                UpdateNavigationState();
                if (e.IsSuccess)
                {
                    UpdateDocumentTitle();
                }
                else if (e.WebErrorStatus != CoreWebView2WebErrorStatus.OperationCanceled)
                {
                    _lblTitle.Text = "加载失败，请检查网络";
                }
            };

            core.NewWindowRequested += (_, e) =>
            {
                e.Handled = true;
                if (Uri.TryCreate(e.Uri, UriKind.Absolute, out var u) &&
                    (u.Scheme == Uri.UriSchemeHttp || u.Scheme == Uri.UriSchemeHttps))
                {
                    OpenExternal(u.AbsoluteUri);
                }
            };

            core.LaunchingExternalUriScheme += (_, e) =>
            {
                // Let Windows try to open mqqapi:// (PC QQ) when available; the page also offers a QR code.
                e.Cancel = true;
                OpenExternal(e.Uri);
            };

            _webView.Source = new Uri(HomeUrl);
        }
        catch (Exception ex)
        {
            _lblTitle.Text = "启动失败";
            MessageBox.Show(
                this,
                "无法初始化内置浏览器组件（WebView2）。\n\n" + ex.Message,
                AppTitle,
                MessageBoxButtons.OK,
                MessageBoxIcon.Error);
        }
    }

    private void UpdateDocumentTitle()
    {
        var docTitle = _webView.CoreWebView2?.DocumentTitle;
        if (string.IsNullOrWhiteSpace(docTitle))
        {
            Text = AppTitle;
            _lblTitle.Text = "QQ 信息查询";
            return;
        }

        var clean = docTitle.Trim();
        Text = $"{AppTitle} - {clean}";
        _lblTitle.Text = clean;
    }

    private void UpdateNavigationState()
    {
        var core = _webView.CoreWebView2;
        var dim = Color.FromArgb(168, 198, 255);
        var normal = Color.White;
        if (core == null)
        {
            _btnBack.ForeColor = dim;
            _btnForward.ForeColor = dim;
            _btnReload.ForeColor = dim;
            _btnHome.ForeColor = dim;
            return;
        }

        _btnBack.ForeColor = core.CanGoBack ? normal : dim;
        _btnForward.ForeColor = core.CanGoForward ? normal : dim;
        _btnReload.ForeColor = normal;
        _btnHome.ForeColor = normal;
    }

    private static void OpenExternal(string uri)
    {
        try
        {
            Process.Start(new ProcessStartInfo(uri) { UseShellExecute = true });
        }
        catch
        {
            // No handler installed for this scheme (e.g. PC QQ not installed). Ignore silently.
        }
    }
}
