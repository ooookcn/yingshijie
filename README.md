# 影视界 · yingshijie

<p align="center">
  <img src="images/avbox.svg" width="96" alt="影视界图标" />
</p>

<p align="center"><b>液态玻璃 · Material You 动态取色 · Compose 全触控重写</b><br><sub>以 AVBox 为内核底座、专为手机与折叠屏重新设计的影音播放器</sub></p>

<p align="center">
  <img alt="Version" src="https://img.shields.io/badge/Version-2.0.6%20(code%20206)-6366F1?style=flat-square" />
  <img alt="Package" src="https://img.shields.io/badge/Package-ysjhg.ooook.cn-0EA5E9?style=flat-square" />
  <img alt="UI" src="https://img.shields.io/badge/UI-Jetpack%20Compose%20%26%20M3-EC4899?style=flat-square" />
  <img alt="License" src="https://img.shields.io/badge/License-AGPL--3.0-DC2626?style=flat-square" />
  <a href="https://ooookcn.github.io/yingshijie/"><img alt="Pages" src="https://img.shields.io/badge/Pages-落地页-16A34A?style=flat-square" /></a>
</p>

> **影视界**（应用包名 `ysjhg.ooook.cn`，版本 `2.0.6` / versionCode `206`）是基于 **AVBox（AudioVideoBox，TVBoxOSC 生态）** 深度重构的**手机尊享版**。我们彻底移除了传统 TVBox 套壳里的遥控器适配逻辑，用 **Kotlin + Jetpack Compose + Material 3** 全量重写展示层，引入液态玻璃表面、Material You 动态取色、ISO 原生解封装播放与前台媒体服务托管，让它真正像一款现代原生手机 App，而不是「能点遥控器的电视壳」。

<p align="center">
  <a href="https://ooookcn.github.io/yingshijie/"><b>在线项目主页（GitHub Pages）↗</b></a> · <a href="https://ooook.cn/"><b>影视界官网 ↗</b></a>
</p>

---


## 界面预览

<p align="center"><img src="screenshots/yingshijie-season3.webp" alt="影视界 · 第三季 界面预览" width="92%" /></p>


## 界面实拍

<table>
  <tr>
    <td align="center"><b>首页 · 订阅源与推荐流</b><br><img src="images/1.jpg" width="180" alt="首页" /></td>
    <td align="center"><b>播放页 · 沉浸控制面板</b><br><img src="images/2.jpg" width="180" alt="播放页" /></td>
    <td align="center"><b>历史与收藏管理</b><br><img src="images/3.jpg" width="180" alt="记录页" /></td>
  </tr>
  <tr>
    <td align="center"><b>主题与偏好设置</b><br><img src="images/4.jpg" width="180" alt="设置页" /></td>
    <td align="center"><b>宽屏 / 大屏自适应布局</b><br><img src="images/5.jpg" width="180" alt="宽屏首页" /></td>
    <td align="center"><b>多形态设备适配</b><br><sub>手机竖屏 · 平板/折叠屏自适应</sub></td>
  </tr>
</table>

---

## 设计与交互：把「现代原生」做进细节里

### 1. 现代视觉与主题引擎
- **Jetpack Compose + Material 3 全量重写展示层**：纯触控交互逻辑，不再为遥控器方向键妥协。
- **液态玻璃质感**：集成项目本地 fork 的 `backdrop` 模块（`:libs:backdrop`），为关键表面带来通透的玻璃折射与层次。
- **Material You 与自由调色**：支持跟随系统深浅色、Android 12+ 动态取色，并提供主题设置页 **HSV 种子色取色器**、预设色卡与基于 MaterialKolor 的 **9 种 PaletteStyle** 配色风格。
- **屏幕方向策略**：小屏手机（`<600dp`）锁定竖屏专注单手操作；大屏/折叠屏（`≥600dp`）不锁方向；播放器全屏时按视频宽高比智能选择横竖屏并进入沉浸模式。

### 2. 高效信息架构：4 Tab + 中央直播圆钮
- **底部主结构**：首页 / 记录 / 追剧 / 我的 四大 Tab，底部中央独立圆形按钮一键进入直播。
- **订阅源胶囊（首页顶部）**：圆角自适应宽度、站点头像自动兜底、打开面板自动定位当前源，支持**按站点名或接口地址即时搜索过滤**；⋮ 菜单直接切换点播订阅源。
- **首页推荐与分类流**：Hero 大卡轮播（推荐前 5）+ 各分类横排卡片流；20 秒请求看门狗防卡死、骨架屏保持高度不跳动、下拉刷新与 20 个分类并发限流（2–3 并发）；支持分类显示/隐藏设置与无海报时的片名首字色块占位。
- **灵活卡片点击策略**：可按源配置执行 `action`、网盘目录 `folder` 逐层下钻、直接进入详情，或先搜索聚合。
- **记录与追剧**：「记录」Tab 用分段控件合并历史与收藏，支持多选批量删除、长按单条删除；Room Flow 驱动收藏列表响应式即时刷新。

---

## 播放内核：从常规点播到 ISO 原盘与音乐

- **播放器归属前台服务 `PlaybackService`**：播放器实例由前台服务统一托管，支持跨页面复用与挂摘、后台听视频/音乐与媒体会话通知、观看进度自动落盘。
- **dkplayer 控制器 + Media3 内核**：成熟稳定的交互控制与解码能力组合。
- **蓝光 ISO / 裸 m2ts 原生解封装**：在 Media3 上实现对 ISO 镜像与 `m2ts` 流的直接解封装播放（仓库内置专门的 `avbox-iso-playback-spec.md` 技术规范）。
- **完整观影面板**：字幕轨切换与字幕面板、弹幕面板、投屏面板（Cast）、音轨/字幕轨切换、倍速与画面比例调节一应俱全。
- **独立音乐播放页**：`MusicPlayerScreen` 支持 LRC 歌词解析展示与封面取色主题（`MusicPalette` / `MusicLrc`），追剧之余也能听歌。

---

## 多引擎扩展与内容生态

| 引擎 / 模块 | 作用 |
| --- | --- |
| Java Spider（动态 Jar） | 兼容经典爬虫 Jar 接口，动态加载扩展源 |
| Python 运行时（`:pyramid`） | 内嵌 Python 解释器与依赖 wheel 支持，直接运行 PY 源 |
| QuickJS 脚本宿主（`:quickjs`） | 高性能执行 JS 源脚本 |
| 独立短剧模块（`:shortdrama`） | 面向短剧内容形态的专属播放与交互模块 |
| 直播 EPG 与代理 | `LiveEpgController` / `LiveEpgParser` 提供三级降级缓存与解析、节目回看；`LiveProxyLoader` 支持代理源加载 |

**多订阅源管理**：支持多订阅源仓库、线路切换与配置管理；卡片与列表支持 folder 目录下钻浏览网盘文件夹。

**数据与网络底座**：图片加载使用 Coil（复用 OkHttp 网络配置与拦截器），本地存储使用 **Room + MMKV**（取代旧 Hawk，支持数据加密与平滑迁移）配合 EventBus，网络层采用 **OkHttp / OkGo + DoH（DNS over HTTPS）** 减少解析劫持与污染。

---

## 技术栈与质量保障

| 项目 | 版本 / 方案 |
| --- | --- |
| AGP / Gradle | AGP 9.3.2，仓库自带 `gradlew` 构建脚本 |
| SDK 等级 | compileSdk 37 / minSdk 24 / targetSdk 37 |
| 语言与框架 | Kotlin 2.4.20、KSP 2.3.12、Jetpack Compose（BOM 2026.09.00）、Material3 1.5.0-alpha28、MaterialKolor |
| 存储与网络 | Room、MMKV、Coil、OkHttp / OkGo、DoH |
| 单元测试 | 纯 JVM 单元测试覆盖 **45 个测试类 / 367 个测试用例**（JUnit） |

### 本地构建

```bash
# Debug 包构建
./gradlew :app:assembleDebug

# 运行 JVM 单元测试
./gradlew testDebugUnitTest
```

> 构建说明：应用签名通过本地 `local.properties` / `storeFile` 注入，仓库已出于安全考虑**排除 `.key/` 目录内的签名私钥与密码文件**，也未上传任何 `*.jks`、`*.keystore`、`local.properties` 及编译中间产物。

---

## 模块与源码导航

```text
app/                  影视界主应用模块（Compose UI、播放服务、直播、订阅源管理）
shortdrama/           独立短剧模块
quickjs/              QuickJS JavaScript 脚本宿主
pyramid/              Python 爬虫运行时（含 wheels）
libs/backdrop/        本地定制液态玻璃表面库
images/               项目 Logo 与真机界面截图（README 引用）
skill/                UI 规范与功能规范文档（如 avbox-mobile-ui-spec.md、ISO 规范）
```

---

## 免责声明与用户协议

1. 本软件仅为本地解析与播放工具，**不预置、不内置任何影视点播或直播内容源**。用户自行添加订阅源并承担相应合规责任。
2. 所有解析与播放均在用户本地设备完成，软件不收集用户个人身份信息、无埋点统计或广告 SDK。
3. 上游开源致谢：基于 AVBox / TVBoxOSC 开源生态二次开发，感谢原项目作者与社区的贡献。
4. 本仓库以 **GNU Affero General Public License v3（AGPL-3.0）** 开源（详见根目录 `LICENSE`）。基于本代码修改或通过网络提供服务，均须遵守 AGPL-3.0 的源码公开义务与许可证条款。


---

## 联系我们

<table>
  <tr>
    <td align="center" width="34%"><b>影视界频道</b><br><sub>资源发布 · 接口源更新 · 用户交流</sub></td>
    <td align="center" width="33%"><b>影视界官网（主力站点）</b><br><sub>最新版本下载与发布公告</sub></td>
    <td align="center" width="33%"><b>备用站点</b><br><sub>主站访问异常时使用</sub></td>
  </tr>
  <tr>
    <td align="center"><a href="https://pd.qq.com/s/1sgooqme8"><b>点击加入频道 ↗</b></a><br><code>https://pd.qq.com/s/1sgooqme8</code></td>
    <td align="center"><a href="https://ooook.cn/"><b>https://ooook.cn/</b></a><br><sub>主力站点 · 点击直达</sub></td>
    <td align="center"><a href="https://okfm.cn/"><b>https://okfm.cn/</b></a><br><sub>备用站点 · 点击跳转</sub></td>
  </tr>
</table>

<p align="center">
  <sub>如果本项目对你有帮助，欢迎点亮右上角 ⭐ Star 支持影视界持续迭代。</sub>
</p>
