# AIPOP × AIHAHA Android (`v1.0.0`)

> **AI 独立产品变现情报台（[aipop.news](https://aipop.news/)）× 多模态创作工程实验室（[aihaha.app](https://aihaha.app/)）双站合一口袋版原生 Android 客户端**

采用纯原生 **Kotlin + Jetpack Compose (Material 3)** 构建，零第三方臃肿 SDK、仅申请单一 `INTERNET` 权限、内置完整离线核验数据快照（断网秒开，联网一键刷新）。

---

## 📲 直接下载安装 APK

前往右侧 **[Releases 页面 (v1.0.0)](../../releases/latest)** 下载 **`aipop-aihaha-v1.0.0.apk`**（Android 8.0 / API 26 及以上通用，已完成 V1/V2/V3 签名，体积精简）。

---

## ✨ 五大核心原生模块

1. **💰 吸金榜（美 / 日 / 韩畅销实况 + 每日精选）**
   - 实时切换 **🇺🇸 美区畅销**、**🇯🇵 日区高客单**、**🇰🇷 韩区网漫/效率** 与 **⚡ CCD-AIGC 每日原创筛选流**。
   - 支持「🔥 仅看独立/出海黑马」过滤与关键词即时搜索。
   - 点击任意应用弹出原生 `ModalBottomSheet` 立项卡片：一键复制 **Cursor / Claude Code MVP 开发指令** 与赛道定制 **`DESIGN.md` 前端视觉规范**，或一键带入毛利计算器。
2. **🐙 开源排雷（GitHub 商用许可 & 多模态装机遥测）**
   - **GitHub 10万星+ AI 仓库多租户 SaaS 许可证排雷**：清晰区分 `MIT` / `Apache-2.0` 纯正白牌底座与 `Sustainable Use License` / `NOASSERTION` 多租户转售红线。
   - 同步浏览 **ComfyUI Registry 百万级生产节点下载量**、**Civitai 商用摄影 LoRA 双层版权审计**、**Smithery 高频远程 MCP** 与 **高装机低评分插件切口**。
3. **🧮 算毛利（多模态按张 + LLM Token + 12 个月付费墙沙盘）**
   - 支持 **多模态按张/条计费** 与 **大模型 Token 计费** 双模式切换，对比 `Apple 小微 15%`、`Stripe 3.5%+$0.30` 与 `Apple 标准 30%` 通道费后的真实净毛利率与保 75% 安全底价。
   - 内置 **硬付费墙（10.7% D35 转化）vs 年付主推 vs 免费增值（2.1%）** 的一人公司 12 个月在订人数与净现金流模拟器。
4. **🎨 实验室（AIHAHA 随身创作工具箱 · 零文件上传）**
   - **潜空间步长对齐与构图框预览**：实时校验宽高是否满足 `÷8 / ÷16 / ÷32 / ÷64` 整除，附九宫格构图预览与 `4n+1` 视频合法帧数（33/49/81/97/121 帧）换算。
   - **📱 手机相册参考图无损检测与 5 色主调提取**：采用 Android 系统隐私级 `PickVisualMedia`（**零存储读取权限**），在本地内存读取原图分辨率、推荐保持比例的 `÷32` 图生图尺寸，并聚类提取 **5 枚主色调 `#HEX` 色块**（点击即复制）。
   - **🔍 ComfyUI 工作流 JSON 随身排雷器**：同时兼容 `nodes[]` 画布格式与 `class_type` API 格式，秒查第三方插件依赖、`flux1-dev` 等非商用权重红线与分辨率整除隐患。
5. **★ 备选库（本地收藏 + 系统原生分享立项尽调指令）**
   - 跨频道收藏心仪产品与开源底座，一键通过系统 `ACTION_SEND` 分享完整 Claude Code / Cursor 立项尽调 Prompt 至微信、Telegram、Notion 或邮件。
   - 支持 **🌙 暗房深色（Darkroom Lime）** 与 **☀️ 暖纸浅色（Editorial Paper）** 一键切换。

---

## 🛠️ 本地编译与测试

### 环境要求
- JDK 17 或 JDK 21（推荐 OpenJDK 21）
- Android SDK Platform 35 (`platforms;android-35`) & Build-Tools 35

### 常用命令
```bash
# 运行单元测试
./gradlew testDebugUnitTest

# 编译 Debug APK
./gradlew assembleDebug

# 使用 Android CLI 直接部署运行到连接的真机或模拟器
android run
```

---

## 📄 License

Apache-2.0 · Built by **AIPOP (`aipop.news`) × AIHAHA Studio (`aihaha.app`)**
