# NGA 第三方客户端接口与功能可行性分析

> 本文档整理自开源社区（如 `nga-api-doc`、`wolfcon/NGA-API-Documents`、`MNGA`、`NGA-CLIENT-VER-OPEN-SOURCE` 等）对 NGA 网页端与官方客户端接口的逆向分析结果。NGA 官方**未提供公开稳定的第三方 Open API**，所有第三方客户端均通过兼容网页端 JSON 接口与移动端 `app_api.php` 实现功能。

---

## 一、核心接口体系

NGA 后端基于 PHP 架构，主要通过以下 5 个入口分发业务请求（常用域名：`https://bbs.nga.cn/`、`https://ngabbs.com/`、`https://nga.178.com/`）：

| 接口入口 | 用途 | 常见参数 / 模块 | 数据格式与注意点 |
| :--- | :--- | :--- | :--- |
| `thread.php` | 获取版块主题列表、子版块/合集列表、搜索主题 | `fid`（版块ID）、`stid`（合集ID）、`page`、`recommend`（精华）、`order_by`、`key`（搜索词） | 配合 `__output=11` 或 `14`（UTF-8 JSON），或 `__output=8`（GBK JSON） |
| `read.php` | 获取帖子正文与楼层回复详情 | `tid`（主题ID）、`pid`（单楼ID）、`page`、`authorid`（只看某人） | 返回的 `alterinfo` 等字段偶现未转义 `\t` 字符，JSON 解析前需做清洗容错 |
| `post.php` | 发新帖、回复、引用回复、编辑、贴条 | `action=new/reply/quote/modify/comment`、`fid`、`tid`、`pid`、`post_subject`、`post_content`、`anony`（匿名） | 需先拉取 `step=1` 获取发帖校验参数与附件上传认证（`auth`），提交使用 `step=2` + `Form-Data` |
| `nuke.php` | 传统综合后端分发（登录页、收藏、签到、点赞、用户信息、通知、私信、屏蔽等） | 通过 `__lib` + `__act` 路由，如：<br>- `login&account`（登录）<br>- `topic_recommend&add`（点赞/点踩）<br>- `topic_favor&topic_favor`（收藏）<br>- `check_in&check_in`（签到）<br>- `ucp&get`（用户资料）<br>- `noti&get_all`（通知）<br>- `message&list_block`（私信） | 部分老接口仍依赖 GBK 编码，建议统一传 `__inchst=UTF8` 并做好编码兜底 |
| `app_api.php` | 官方移动端专用接口（首页分类、推荐流、版块目录、客户端登录） | `bbs.nga.cn/app_api.php`（`__lib=home/subject/favorforum`）<br>`account.178.com/app_api.php`（`_act=login`） | 移动端登录需 `AES-128-ECB` 加密密码并计算 `md5` 签名；部分接口要求模拟官方 `User-Agent` |

### 通用请求约定
- **请求头**：需设置合规 `User-Agent`（如模拟官方客户端标识或 `NGA_WP_JW`），避免被 WAF 拦截或缺失字段。
- **鉴权方式**：核心依赖登录后获取的两个 Cookie 字段：
  - `ngaPassportUid`：用户数字 UID
  - `ngaPassportCid`：会话凭证 Token
- **推荐登录方案**：优先采用 **WebView 内嵌官方登录页**（`nuke.php?__lib=login&__act=account&login`）并拦截 Cookie，可天然兼容短信验证、极验滑块与风控挑战，稳定性远高于纯协议模拟登录。

---

## 二、第三方客户端可实现功能矩阵

### 1. 完全可实现（体验可超越官方）
- **内容浏览**：版块目录、自定义收藏版块、子版块/合集切换、主题列表（最新回复/最新发布/精华）、帖子详情分页、热评置顶、只看楼主/只看TA、楼层跳转。
- **富文本排版（BBCode 解析）**：完整解析 NGA 专属标签（`[quote]`、`[collapse]` 折叠、`[img]`、`[url]`、`[color]`、`[del]`、`[s:ac:xxx]` 官方表情、`[dice]` 骰子、`[align]`、`[list]`、`[table]` 等）。
- **核心互动**：发新帖、回复、引用回复、编辑自己的帖子、发表贴条（楼中楼）、点赞/点踩、收藏/取消收藏、每日签到。
- **账号与个性化**：多账号快速切换、自定义主题（羊皮纸/极简白/OLED暗夜）、字号/行距调节、本地屏蔽词/屏蔽用户、浏览历史、发帖实时预览、长图截图分享。
- **纯净体验与扩展**：彻底无开屏/信息流广告、可选接入本地/云端 AI 摘要（如长贴总结、楼层提炼）。

### 2. 部分可实现 / 体验受官方限制
- **图片与附件上传**：可调用 `attach.php`（需先从 `post.php` 获取 `auth`）上传图片，但图床域名与防盗链（Referer）策略偶有调整，非 VIP 账号受官方大小/格式限制。
- **论坛搜索**：可调用 `thread.php?key=...` 搜索主题与用户，但 NGA 搜索服务端本身存在严格冷却时间（CD）与高频报错（服务器繁忙）。
- **回复与 @ 通知**：可拉取 `nuke.php?__lib=noti` 获取未读提醒，但**无法接入官方推送通道**，只能在前台打开时刷新或低频后台轮询，无法做到微信级实时推送。
- **短消息（私信）**：基础收发可通过 `nuke.php?__lib=message` 实现，但接口限制较多且偶发调整，体验不如网页端完整。
- **版务评分 / 加减威望**：受账号权限与签名校验限制，普通用户无权操作；有权限用户需严格对齐参数，否则易被拒。

### 3. 难以实现或不建议实现
- **官方实时 Push 推送**：无官方服务端下发通道（除非自建中转服务器托管用户 Cookie，但存在严重隐私与安全风险，不推荐）。
- **商城 / 充值 / VIP 购买 / 社区活动页**：强绑定官方支付与活动风控，建议直接外跳系统浏览器或 WebView 处理。
- **绕过风控 / 自动化爬虫**：严禁绕过验证码或高频抓取，否则易触发 IP 封禁或账号异常。

---

## 三、Android 端技术架构建议（供后续开发参考）

- **UI 框架**：Kotlin + Jetpack Compose（Material 3 + 自定义 NGA 羊皮纸主题体系）
- **网络层**：OkHttp（自定义 CookieJar + UA 拦截器 + GBK/UTF-8 编码兼容拦截器）+ Retrofit
- **BBCode 引擎**：独立词法/语法解析器，将 NGA BBCode AST 映射为 Compose `AnnotatedString` 与可折叠/图片组件
- **登录模块**：内置 WebView 登录并安全存储 `ngaPassportUid` / `ngaPassportCid` 至 `EncryptedSharedPreferences`
