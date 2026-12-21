# 你画我写传话游戏 · 浩科优化版 / Eat Poop You Cat (Haoke Edition)

> 本项目是基于开源项目 **[Eat Poop You Cat for Android](https://github.com/JamesOsborn-SE/eat-poop-you-cat-android)**（原作者：James Osborn，许可证：GNU GPL v3.0，`v1.4.7` `84bbf74`）制作的社区体验优化版本，**非上游官方发布**。本仓库公开提供 `1.4.7-haoke.3` 对应的完整修改源码，遵循 **GNU General Public License v3.0（GPL-3.0-only）**。

- **正式安装包下载与软件详情页（浩科工具站）：** https://www.haoke.org/software/35424c4a31bf0046
- **上游官方源码仓库：** https://github.com/JamesOsborn-SE/eat-poop-you-cat-android
- **当前正式版本：** `1.4.7-haoke.3`（`versionCode = 27`）
- **应用包名（可与原版共存）：** `dev.develsinthedetails.eatpoopyoucat.haoke`
- **系统要求：** Android 5.0+（`minSdk = 21`，`targetSdk = 35`，支持 `arm64-v8a` / `armeabi-v7a` / `x86` / `x86_64`）

---

## 本版核心改动（1.4.7-haoke.3）

### 中文说明

1. **极简清爽画室风 UI 全量重塑（Style D）与同风格自适应图标**
   - 统一冷雾白画布（`#F5F6F8`）、纯白细描边卡片（`#FFFFFF`）、深炭黑主按钮（`#181A20`）与朱红点缀（`#E5484D`），同步适配深色模式（`#101216`）与全屏边到边系统栏（修复 `AppLocaleManager` 覆写 `Configuration` 冻结 `uiMode` 导致深色模式失效的隐患）。
   - 替换全新同风格瑞士极简黑猫 + 朱红铅笔自适应应用图标（严格符合 `72/108 dp` 安全区防裁剪标准并支持 Android 13+ 单色主题图标）。
   - 全量主题化页面、顶栏溢出菜单、确认弹窗、分享弹窗、倒计时弹窗与内置局域网浏览器端；经真机实测补全输入法上顶提交按钮（`imePadding`）、历史详情双行日期顶栏防截断与窄屏单行倒计时芯片排布。
2. **完整简体中文 / 英文双语支持**
   - 严格按系统语言列表第一项自动切换（`zh*` → 简体中文，其余 → 英文），235 条中英文案键 100% 对齐，双语应用名（`你画我写传话游戏` / `Eat Poop You Cat`）与本地双语隐私政策/关于说明完整覆盖。
3. **9 项聚会与联机新功能**
   - 传机防偷看过渡屏（支持首页一键开关）。
   - 赛后「逐轮揭晓」全屏剧场放映模式与「列表总览」一键切换（含平滑步骤切换动效）。
   - 第 1 轮「随机灵感骰子」（内置 36 中文 + 36 英文脑洞题库）与「抽历史旧句」。
   - 首页可选开局规则：预设玩家名单、固定轮数自动结束直达揭晓、每轮倒计时（30/60/90 秒）。
   - 精选 8 色矢量画笔（复用 `LineProperties.color`，100% 兼容旧版黑白画作与 `.json.gz` 备份）+ 3 档粗细 + 可撤销一键清空画板。
   - 画布构图九宫格参考线开关（仅辅助构图，不写入存档或导出图片）。
   - 3 种分享导出格式：完整高清长图 PNG、纯 Kotlin 零依赖编码的循环连环画 GIF 动图、分页高清多张 PNG 卡片。
   - 赛后每轮 4 种趣味投票盖章（神还原 / 笑点爆棚 / 灵魂画手 / 彻底跑偏），持久化本地并同步印入导出图与 GIF。
   - 纯离线同 Wi-Fi / 手机热点局域网多人联机：内置纯 Kotlin `ServerSocket` 局域网服务、纯 Kotlin ISO 二维码与免安装手机浏览器彩色画板端，完局自动归档全部故事链至本地历史记录，客户端强制仅允许本地私网地址。
4. **稳定性修复与浩科签名更新提醒**
   - 修复冷启动导入 `.json.gz` 备份崩溃、空局记录边界、竖直线段丢失、画板坐标宽高反写、主线程 GZIP/JSON 卡顿（`DrawingDecodeCache`）及低版本 MediaStore 导出问题。
   - 接入浩科 Android v1 Ed25519 签名版本元数据检查（内置纯 Kotlin RFC 8032 验签器，关于页提供手动检查入口，零账号/零追踪/零遥测）。

### English Summary

- **Clean Swiss Studio Minimal UI & Matching Adaptive Icon**: Redesigned across all screens, menus, dialogs, and the embedded LAN browser client, with light/dark theme parity, edge-to-edge system bars, smooth Compose motion, and a new adaptive icon compliant with Android `72/108 dp` safe zones.
- **Bilingual Primary-Locale Switching**: Strictly follows the OS primary locale (`zh*` → Simplified Chinese, all others → English) across 235 aligned string keys, app labels, metadata, and the LAN web client.
- **9 New Party & LAN Features**: Pass-device anti-peeking screen, turn-by-turn Reveal Theater mode, Turn 1 bilingual inspiration dice & past-prompt picker, pre-game party rules (preset roster, fixed turn limit, turn timer), 8-color vector brush palette (backwards-compatible with legacy monochrome drawings), 3×3 composition grid toggle, 3 export formats (long PNG, animated GIF89a flipbook, multi-PNG story cards), local party stamps voting, and 100% offline Wi-Fi/hotspot LAN multiplayer with QR code and zero-install mobile browser drawing client.
- **Stability Fixes & Signed Update Checks**: Fixes cold-start backup import crash, vertical stroke rendering, main-thread drawing decode jank, and adds read-only Ed25519-signed Haoke update notifications (manual check in About + quiet foreground home check).

---

## 构建与核验信息 / Build & Verification

- **构建命令：** `./gradlew :app:testReleaseUnitTest :app:assembleRelease`（JDK 21，Android Gradle Plugin 8.7.0，Kotlin 2.0.20，Compile/Target SDK 35）
- **正式安装包文件大小：** `4,183,117` 字节
- **正式安装包 SHA-256：** `fb61ebb1efcacd6c14218d0a672df567f5df13b90fe68c8c992088b0620d9d6d`
- **正式发布签名证书 Subject：** `CN=Haoke Tools - Eat Poop You Cat, O=Haoke Tools, C=CN`
- **正式发布签名证书 SHA-256：** `e674c62e632844f3d290f9b8e18b5d233598c214fdc430f80bb2a37d92e65f50`
- **自动化验证：** Release 单元测试 `14/14` 通过（含 RFC 8032 Ed25519 验签与抗回滚用例、双语语言切换用例、QR 码与局域网私网校验用例）、`lintVitalRelease` 零错误、`apksigner verify`（v1/v2/v3）通过。
- **物理真机实测（Xiaomi Redmi K30 Pro，Android 12 / API 31，1080×2400 @ 60Hz）：** 正式签名包安装及 `26 → 27` 覆盖升级成功，桌面/应用信息自适应图标居中无裁剪；全链路实测首页、规则设置、写句与输入法上顶提交、防偷看交接、8色画板与九宫格参考线、顶栏溢出菜单、逐轮揭晓剧场、实时长图 PNG 导出与系统分享、纯本地局域网开房二维码与内置 H5 端 `HTTP 200` 响应、关于页手动检查更新及浅/深色动态切换均通过且零崩溃/零 ANR；冷启动 `TotalTime = 254 ms`（`speed-profile` 后），308 帧连续画图与交互采样 `Janky frames = 1.30%`（P50 `7 ms`，GPU P50 `2 ms` / P95 `11 ms`，`Missed Vsync = 0`）。

---

## 开源许可 / License

This project is licensed under the **GNU General Public License v3.0 (GPL-3.0-only)** — see the [LICENSE](LICENSE) file for full details. Original work copyright © James Osborn and Eat Poop You Cat contributors; Haoke community edition modifications are licensed under the same GPL-3.0-only terms.
