# IPPure Checker (极简安卓原生版)

一款极简、无广告的 Android 原生 IP 纯净度检测应用，直接调用 [IPPure](https://ippure.com/) 公开出口接口 `https://my.ippure.com/v1/info`，一键查看当前网络出口的 IP 地址、欺诈风险评分、住宅/机房属性、原生/广播属性、ASN 与归属地信息。

## 功能特性

- **极简原生架构**：纯 Kotlin + Material 3 界面，无第三方冗余 SDK，安装包体积小。
- **核心纯净度指标**：直观展示 `fraudScore`（0–100 风险进度条与安全等级徽章）、住宅/机房判定（`isResidential`）、原生/广播判定（`isBroadcast`）、ASN 组织、归属地与时区。
- **实用交互**：支持下拉刷新、一键复制当前 IP、展开/查看完整原始 JSON 响应。
- **零本地环境自动出包**：内置 GitHub Actions 配置，上传代码后云端自动编译可安装的 `.apk`。

## 使用 GitHub Actions 云端自动编译 APK

无需在电脑上安装 Android Studio 或 SDK：

1. 在 GitHub 上新建一个仓库（公开或私有均可）。
2. 将本项目解压后的全部文件（包含隐藏目录 `.github/workflows/build-apk.yml`）上传或推送到仓库的 `main` 分支。
3. 打开仓库顶部的 **Actions** 标签页，等待 **Build Android APK** 工作流运行完成（约 2–4 分钟），也可点击 **Run workflow** 手动触发。
4. 点击已完成的工作流记录，在页面底部的 **Artifacts** 区域下载 `IPPure-Checker-debug-apk`，解压后将 `.apk` 传到安卓手机即可直接安装。

> **说明**：工作流默认构建 `debug` 版本 APK（已内置调试签名），安卓手机开启「允许安装未知来源应用」即可安装使用。如需发布正式签名版，可在 `app/build.gradle.kts` 中配置 `signingConfigs` 并配合 GitHub Secrets 使用。

## 常见问题

- **提示非 JSON / 遇到人机验证**：`https://my.ippure.com/v1/info` 部署在 Cloudflare 后方，部分高风险机房出口可能会触发拦截，切换网络或节点后下拉刷新即可。
