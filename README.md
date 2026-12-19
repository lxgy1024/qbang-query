# Q绑查询（PC + Android 极简独立小工具）

把隐Box 里的远程「Q绑查询」H5（`https://fen-qb.ayjrw.cn/index.php`）封装成 PC 与 Android 两个独立客户端。
只做入口封装，无广告 / 无会员 / 不依赖隐Box，不修改、不绕过对方服务端的任何校验或限制（查询由对方页面处理，按其页面声明仅限查询本人账号）。

## 目录结构

```
qbang-query/
├─ windows/                  PC 端源码（C# WinForms + WebView2）
│  ├─ MainForm.cs
│  ├─ Program.cs
│  ├─ QbangQuery.csproj
│  └─ app.ico
├─ android/                  Android 端源码（纯原生 Java + 系统 WebView，无 AndroidX/Gradle）
│  ├─ app/                   清单、Java 源码、布局资源、图标、assets/qrcode.min.js
│  ├─ keystore/              发布签名 qbang-release.jks
│  ├─ scripts/add_dex.py     把 classes.dex 追加到 aapt2 link 产物
│  └─ build.ps1              一键下载工具链并编译签名 APK
├─ release/                  预编译产物（已实测）
│  ├─ QbangQuery.exe         PC 端单文件 EXE（1,429,755 字节）
│  └─ QbangQuery-v1.0.0.apk  Android 端 APK（50,858 字节）
└─ .gitignore
```

## 预编译产物

| 文件 | 大小 | SHA-256 |
| --- | --- | --- |
| `release/QbangQuery.exe` | 1,429,755 字节 | `A23834BB002C5EFCE578E248343850EA020496D0C4D193EE0DA05680BB4AFA56` |
| `release/QbangQuery-v1.0.0.apk` | 50,858 字节 | `1B025B5212EECDA39BE38B3998405BBE545018DC73EA7981DB2D92C17691839F` |

## PC 端（Windows）

- 单文件 EXE，基于 WinForms + WebView2；自带简洁导航栏：返回 / 前进 / 刷新（F5 或 Ctrl+R）/ 首页，标题栏显示当前页面标题。
- `mqqapi://` 等外部协议交给系统处理（PC 装有 QQ 时可唤起）；页面本身也会生成二维码供手机 QQ 扫码。
- 运行依赖：.NET 10 Desktop Runtime（x64）+ Microsoft Edge WebView2 Runtime。
- 数据目录：`%LOCALAPPDATA%\QbangQuery\WebView2`（WebView2 缓存等）。
- 构建（需 .NET 10 SDK）：

```powershell
cd windows
dotnet publish -c Release -r win-x64 --self-contained false -o publish
# 产物为 publish\QbangQuery.exe，复制并改名为 Q绑查询.exe 即可
```

- 目标站点为第三方服务，若对方更换域名或停止服务，需要修改 `MainForm.cs` 中的 `HomeUrl` 后重新发布。

## Android 端

纯原生 Java + 系统 WebView 的极简独立壳，直接加载 `https://fen-qb.ayjrw.cn/index.php`，所有 H5 功能随站点实时保持。

- 包名：`com.qbang.query`　应用名：`Q绑查询`
- 版本：`1.0.0`（versionCode 1）　minSdk 21 / targetSdk 34
- 仅申请 `INTERNET` 一个权限，`usesCleartextTraffic=false`，无第三方 SDK / 统计 / 广告
- 签名：自建 RSA 2048 发布密钥（v1+v2+v3），证书 `CN=QbangQuery`，证书 SHA-256 `bbbd20cd715c3e8653a93c62b329de1cf5c37b4130d0ae2f0d767c28bd72c262`

### 功能对应

| 原功能 | 来源 | APK 实现 |
| --- | --- | --- |
| 入口 | 隐Box `ghr.v` L245 → `http://box.ayjrw.cn/qb/chaqq.html` → meta refresh 到 `https://fen-qb.ayjrw.cn/index.php` | 直接加载最终地址；`fen-qb.ayjrw.cn`、`box.ayjrw.cn` 均留在 WebView 内 |
| QQ 资料卡查询 | 首页输入 QQ 号（5–15 位数字校验）→ 立即查看 → `mqqapi://card/show_pslcard?...&uin=<QQ>&card_type=person` | 原 H5 逻辑原样运行；`mqqapi://` 经 `Intent.ACTION_VIEW + CATEGORY_BROWSABLE` 拉起 QQ；未装 QQ 时 Toast 提示 |
| 扫码查询 | 同一 QQ 号本地生成 180×180 二维码（qrcodejs，CDN `cdn.staticfile.net`） | `shouldInterceptRequest` 拦截 `qrcode.min.js`，返回 APK 内置 `assets/qrcode.min.js`，不依赖 CDN |
| 绑定查询 | 首页“绑定查询”→ `./qbcx.php` | 同一 WebView 内跳转，工具栏/系统返回键均可回首页 |
| 绑定查询表单 | 查询类型（忘记QQ-通过手机查QQ / 忘记手机-通过QQ查手机）、查询号码、接收邮箱、前端校验、按钮禁用态与文案、`fetch('?action=submit')`、成功提示、3 条 FAQ、7 天限一次与本人查询警示、自定义弹窗 | 全部随原 H5 实时运行，未改动/未绕过任何服务端限制 |
| 一证通查 | 悬浮按钮 → `https://getsimnum.caict.ac.cn/m/#`（`target=_blank`） | 外站链接交给系统浏览器打开 |
| 外部链接 / 下载 | 隐Box 通用 WebView 以系统浏览器处理外链 | 非 `ayjrw.cn` 的 http(s) 链接与下载链接交给系统浏览器；`tel:`/`mailto:` 等也走系统处理 |
| 标题 / 进度 / 返回 | 隐Box WebView 标题、进度条、返回 | 自绘蓝色工具栏（返回 + 页面标题）、顶部进度条；工具栏返回与系统返回键可回退网页，首页双击返回退出（2 秒内） |
| 加载失败 | — | 内置失败页（原因 + 重新加载按钮） |

未包含：隐Box 的会员/广告/远程功能框架，以及 `fen-qb.ayjrw.cn` 根落地页（营销页，仅指向隐Box 官网，不属于“Q绑查询”功能）。

### 真机验证记录（vivo V2164A，Android 11）

1. 安装：`adb install -r`（vivo 未知来源安装确认后成功），`pm list packages` 可见 `com.qbang.query`，versionName 1.0.0。
2. 首页正常加载渲染，标题显示“QQ信息查询 - 快速获取公开信息”。
3. 输入 `123` 点“立即查看”→ 页面提示“请输入有效的 QQ 号码（5-15 位数字）”。
4. 输入 `10001` 点“立即查看”→ 成功跳转 QQ 资料卡页；返回后页面显示 180×180 二维码，截屏经 ZXing 解码内容为 `mqqapi://card/show_pslcard?src_type=internal&version=1&uin=10001&card_type=person`。
5. 点“绑定查询”→ 进入 qbcx 页；切换“忘记手机”后 placeholder 变为“请输入您的QQ号”、按钮文案同步变化；输入无效邮箱有校验提示，补齐邮箱后按钮激活；FAQ 可展开。**未点击提交**，不消耗 7 天/次的真实申请额度。
6. 点悬浮“一证通查”→ 系统 Chrome 打开目标站。
7. 首页系统返回键 → Toast“再按一次退出”，2 秒内再按返回回到桌面。
8. 断开数据与 Wi-Fi 后启动 → 显示“页面加载失败 (net::ERR_CONNECTION_RESET)”与“重新加载”；恢复网络后点重试即恢复首页。
9. 签名校验（apksigner）：v1/v2/v3 均为 true，RSA 2048，证书 `CN=QbangQuery`。

### 构建

环境：JDK（`javac` 在 PATH）、Python 3、PowerShell。无需预装 Android SDK：`build.ps1` 首次运行会自动从 `dl.google.com` 下载官方 build-tools 34 与 platform 34（约 115 MB）到 `android/tools/`（已 gitignore）。

```powershell
cd android
pwsh -NoProfile -File .\build.ps1
# 输出 ..\release\QbangQuery-v1.0.0.apk（可用 -OutDir 指定其他目录）
```

流程：`aapt2 compile` → `aapt2 link`（生成 R.java、打包 assets）→ `javac -source 8 -target 8` → `d8 --release` → `scripts/add_dex.py`（保留 `resources.arsc` 未压缩对齐）→ `zipalign -p 4` → `apksigner sign`（v1+v2+v3）→ `apksigner verify`。

签名：`android/keystore/qbang-release.jks`，alias `qbang`，store/key 密码 `qbang2026`（自建发布密钥，后续升级需用同一 keystore）。

## 说明

- 两个客户端均只封装公开 H5，查询可用性依赖第三方站点 `fen-qb.ayjrw.cn`；若后续站点改版或更换域名，需要更新入口地址后重新发布。
- PC 端与 Android 端均为个人自用工具，请遵守站点“仅供查询自己账号信息，禁止查他人”的声明。
