# Batared

让浏览回归纯粹 —— 一个用 Android WebView 封装小红书网页的轻量客户端外壳。

纯 Java 实现，**零第三方依赖**（无 Compose / Kotlin / OkHttp / Coil / Media3），整个 app 模块只有一个 `app/build.gradle` 和十七个 Java 文件。

> Batared 是第三方网页封装应用，与小红书官方无关。应用本身不提供内容、账号或交易服务，也不绕过官方的登录、付费、权限与地区限制。

## 特性

- **悬浮球保存**：笔记里的视频与图集一键落地到本地，支持原生地址嗅探、`blob:` 流转存与分片（`m4s`）合并；取不到地址时自动原地重试嗅探，不再静默失败。消息页有独立的通知悬浮球。
- **笔记工具**：长按悬浮球可复制正文、导出图片、「全部原图」批量下载——与原图下载共用同一套 DOM 抓取逻辑，排除评论头像。
- **多账号**：本地保存多份登录态并一键切换，不额外上传任何凭据。
- **触感反馈**：按下、成功、失败三种震动节奏（API 26+ 走 `VibrationEffect`，24/25 走旧接口），可在设置里关闭。
- **主题色注入**：顶栏、状态栏、底栏与网页笔记背景同色，覆盖 `header.mask-paper` 的毛玻璃，深浅色跟随网页，不会回流出 `#FAFAFA`。
- **胶囊底栏导航**：首页 / 点点（AI 对话）/ 直播 / 消息 / 我，详情页自动隐藏底栏。
- **护眼模式**：可调透明度的暖色遮罩。
- **设置页**：悬浮球、震动反馈、主题色、日志查看、检查更新、项目支持。
- **其他**：下载管理器、EULA 首次启动确认、按版本号的更新提示。

## 构建

环境要求：JDK 17、Android SDK Platform 37、Gradle 9.8.1（wrapper 已内置，无需单独安装）。

```bash
git clone https://github.com/g0su1/Batared.git
cd Batared

# Release 包
./gradlew assembleStandardRelease
# 产物：app/build/outputs/apk/standard/release/app-standard-release.apk
```

两个 product flavor：

| Flavor | applicationId | 说明 |
|---|---|---|
| `standard` | `com.batared` | 默认包名，与正式发行版一致，可直接覆盖升级 |
| `coexist` | `com.batared.coexist` | 与 `standard` 并存安装，方便对比调试 |

### 签名（可选）

`app/build.gradle` 会读取根目录的 `keystore.properties`，文件不存在时 release 自动回落到 debug 签名：

```properties
keystore.file=/absolute/path/to/release.jks
keystore.password=******
keystore.alias=batared
keystore.key.password=******
```

`keystore.properties` 与 `*.jks` 已在 `.gitignore` 中忽略，请勿提交。

## 目录结构

```
app/src/main/
├── java/com/batared/
│   ├── MainActivity.java           WebView 主体、页面注入、下载嗅探、悬浮球与通知球
│   ├── SettingsActivity.java       设置页
│   ├── DownloadManagerActivity.java 下载管理器
│   ├── DownloadStore.java          下载记录存储
│   ├── NoteToolkit.java            笔记工具（复制正文 / 导出图片 / 全部原图）
│   ├── NoteLinkPreview.java        笔记链接预览卡片
│   ├── AccountStore.java           多账号本地存储
│   ├── AppSettings.java            偏好项与迁移
│   ├── AppLog.java                 文件日志
│   ├── Haptics.java                震动节奏
│   ├── ThemeColor.java             主题色
│   ├── EyeCareOverlay.java         护眼遮罩
│   ├── UpdateConfig.java / UpdatePrompt.java 版本更新
│   ├── EulaDialog.java             用户协议
│   ├── FireworksOverlayView.java   启动动效
│   └── LogFileProvider.java        日志文件导出
├── assets/
│   ├── batared_boost.js            启动加速与页面接管
│   ├── batared_download_guard.js   下载与 blob 兜底脚本
│   ├── batared_note_probe.js       笔记页探测
│   ├── batared_glass.css           顶栏 / 底栏样式覆盖
│   ├── batared_brand_sweep.js      Logo 扫光
│   └── batared_logo_tint.js        Logo 着色
└── res/                            图标、主题色、EULA 文案、网络安全配置
```

## 版本

当前 `2.3.2`（versionCode 237）。

### 最近版本变更

| 版本 | 变更内容 |
|---|---|
| 2.3.2 (237) | 修复 Android 15+ 预测性返回绕过 `onBackPressed()` 导致详情页侧滑直接回桌面；底栏上抬 12dp；握姿刷新球；非首页顶栏避让系统状态栏 |
| 2.3.1 (236) | 首页单手握持跟随刷新悬浮球（对齐 PiliPlusPlus 规则）；系统栏避让与顶栏加高 |
| 2.3.0 (235) | 基础依赖统一升级：Gradle 9.8.1、AGP 9.4.1、compileSdk/targetSdk 37、JDK 17；移除 manifest 中的 `uses-sdk` 以适配 AGP 9；更新构建与发布说明 |
| 2.2.2 (234) | 从详情页返回首页时回到原来那张笔记的位置 |
| 2.2.1 (233) | 修复详情页被顶掉、看大图后返回直接回首页 |
| 2.2.0 (232) | 极简首页 + 胶囊底栏 + 底栏首页单击刷新 |
| 2.1.9 (231) | 修复消息页通知悬浮球、设置页卡片间距 |

更完整的逐版记录见 [VERSION.txt](VERSION.txt)。

## 免责声明

1. 本项目仅为网页容器，登录、浏览、搜索、点赞、收藏、评论、发布等功能均由对应网页提供，受其服务条款、账号规则和地区限制约束。
2. 不绕过官方登录、付费、权限或地区限制，也不保证网页改版后所有功能仍可用。
3. 不收集、不上传账号密码；登录状态与 Cookie 保存在本机 WebView 中。
4. 请勿将本应用用于侵权、自动化爬取、恶意操作或其他违法活动。
5. 网页内容、商标及品牌归原权利人所有，本项目与小红书官方无任何关联。

## License

[MIT](LICENSE)
