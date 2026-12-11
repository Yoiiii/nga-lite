# NGA 轻阅 (NgaLite)

一款基于 **Kotlin + Jetpack Compose** 打造的极简现代第三方 NGA 玩家社区 Android 客户端。

保留 NGA 经典的暖纸阅读基因，彻底去除开屏广告与冗余视觉噪音，采用「排版优先 + 极细分割线 + 悬浮胶囊导航 + 单色线性图标」的现代极简设计语言。

---

## 核心特性

- **三套极简阅读风格（实时切换）**
  - **纸墨编辑部（Editorial）**：默认风格，暖纸底色 `#FAF8F4` + 无卡片通栏分割线，专注长文阅读。
  - **纯净留白（Pure Minimal）**：极简白卡片 + 轻灰底色，干净清爽。
  - **静谧墨夜（Quiet Ink）**：深炭黑 + 低饱和暖金点缀，夜间看帖护眼不刺眼。
- **真实 NGA 接口全链路打通**
  - 自动处理 `guestJs` 游客跳转、GBK/UTF-8 自动解码与 NGA JSON 特殊控制字符容错。
  - 支持在「我的 -> 网络线路」一键切换 `bbs.nga.cn` 与 `ngabbs.com`。
- **安全登录与多账号切换**
  - 内置官方网页登录页（WebView），天然兼容短信与滑块验证，登录成功后自动捕获 `ngaPassportUid` / `ngaPassportCid`。
  - 支持手动导入 Cookie 与多账号快速切换。
- **完整阅读与 BBCode 排版引擎**
  - 支持 `[quote]` 引用块、`[collapse]` 交互式折叠展开、`[img]` 带 Referer 图床加载与全屏大图预览、楼中楼贴条、只看楼主、楼层分页。
- **发帖、互动与纯净体验**
  - 支持发新帖、回复、引用回复、匿名开关与相册选图直传 NGA 图床（`post.php` + `attach.php`）。
  - 支持楼层点赞、云端主题收藏、每日一键签到、回复/引用/贴条通知提醒、自定义 FID 版块置顶、站内搜索以及本地关键词屏蔽。

---

## 目录结构

```text
├── app/                         # Android 原生应用源码 (Kotlin + Jetpack Compose)
│   ├── src/main/java/com/ngalite/app/
│   │   ├── data/                # NGA 接口客户端、数据模型与本地偏好存储
│   │   ├── ui/                  # 极简主题体系、ViewModel、各核心页面与弹窗组件
│   │   └── util/                # NGA BBCode 解析引擎
│   └── src/main/res/            # 自适应应用图标与基础资源
├── ui-prototype/                # 现代极简 UI 交互式 HTML 原型（浏览器直接打开）
│   ├── minimal.html             # v2 极简现代方案（最终落地视觉稿）
│   └── index.html               # v1 原型与实时 NGA 接口映射预览
├── docs/
│   └── nga-api-analysis.md      # NGA 第三方客户端接口与功能可行性分析文档
└── dist/
    └── NgaLite_v1.0.3.apk       # 已编译签名的最新 Release 安装包
```

---

## 构建与打包

- **环境要求**：Android SDK (API 35/36)、JDK 17+（推荐 Android Studio JBR）、Gradle 9.6+
- **版本号规范**：采用 3 位数语义化版本（当前 `v1.0.3`，`versionCode = 103`），定义于 `app/build.gradle.kts`
- **打包命令**：

```bash
gradle :app:exportReleaseApk
```

编译完成后将自动输出重命名后的安装包至 `dist/NgaLite_v1.0.3.apk`。

---

## 版本记录

- **v1.0.3**
  - 完整解析 NGA 多格式头像字段（JSON 对象、带尾缀 URL 等），帖子所有楼层与个人中心支持展示真实用户头像。
- **v1.0.2**
  - 首页顶部 Tab 自动同步 NGA 云端收藏版块（`forum_favor2`），支持一键管理。
  - 帖子列表支持展示主图 / 多图缩略图网格。
  - 新增 NGA 官方表情包行内图片渲染（覆盖 AC 娘、A2、潘斯特、迪特、企鹅及经典数字表情）。
- **v1.0.1**
  - 修复登录页 WebView 高度测量与 NGA / 178 跨域混合内容兼容问题，新增三线路切换、加载进度条与手动同步凭证按钮。
- **v1.0.0**
  - 首发版本：完成三套极简现代主题、自定义自适应应用图标、全量 NGA 接口接入、BBCode 解析、WebView 登录与多账号管理、发帖/回复/传图、收藏/签到/通知与本地关键词屏蔽。

---

## 免责声明

本项目为个人学习与开源交流性质的第三方 NGA 客户端，所有账号凭证（Cookie）仅保存在用户设备本地，不经过任何第三方中转服务器。
