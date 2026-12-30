# SkyNet

[![build](https://github.com/OneStarZero/SkyNet/actions/workflows/build.yml/badge.svg)](https://github.com/OneStarZero/SkyNet/actions/workflows/build.yml)
![minSdk](https://img.shields.io/badge/minSdk-24-blue)
![deps](https://img.shields.io/badge/deps-none-brightgreen)
[![license](https://img.shields.io/github/license/OneStarZero/SkyNet)](LICENSE)
[![release](https://img.shields.io/github/v/release/OneStarZero/SkyNet?include_prereleases)](https://github.com/OneStarZero/SkyNet/releases)

基于本地 `VpnService` 的 Android 弱网模拟工具。不需要 root、不需要电脑,在手机上就能给任意应用叠加延时、抖动、丢包、限速、周期断网等网络条件,用来复现弱网下的卡顿、重试和超时问题。

- 应用名 `SkyNet`,包名 `com.onestar.weaknet`(沿用旧包名,方便覆盖安装)
- 纯 Kotlin 实现,无第三方依赖;release 开启 R8 代码压缩与资源压缩
- 界面为单页布局,深色和浅色主题可切换,默认深色

## 功能

### 测试流程

1. 在主页最上方的"应用选择"卡片里选择被测应用(支持全选);不选任何应用则对全局生效。
2. 在"预设"框里点选模板,或在"自定义"框里新增、选用自己的配置。
3. 点底部的"开始测试"。只会启动 VPN,不会自动打开被测应用,需要时点"打开应用"。
4. 测试中随时切换模板、暂停或继续,改动立即生效,无需重启。

默认选中的预设是 **100% 丢包**。

### 预设

100% 丢包、正常网络、2G EDGE、3G、弱 4G、弱 WiFi、地铁、电梯、高清视频标准、高延迟 1000ms、高丢包 30%、周期断网 5s/5s、DNS 失效、UDP 不可用、上行限速 32kbps、下行限速 64kbps。

### 自定义配置

上行和下行各自独立设置,0 表示不启用:

| 参数 | 单位 | 说明 |
|---|---|---|
| 延时 | ms | 固定基础延时 |
| 抖动 | ±ms | 在基础延时上叠加的随机量 |
| 带宽 | kbps | 按包长换算发送耗时来限速 |
| 随机丢包 | % | 0 到 100 |
| 连续放行 / 连续丢包 | ms | 先放行一段时间,再丢弃一段时间,循环往复 |
| 突发发送 | ms | 连续丢包窗口内的 UDP 处理方式 |

另外有三个全局选项:

- **协议**:TCP、UDP、DNS 可任意组合勾选,未勾选的协议不会被整形。
- **延时分布**:均匀、高斯、长尾。
- **丢包方式**:随机,或突发(状态机模型,丢包会成串出现)。

配置保存在本地。主页上长按预设可以复制成自定义配置,长按自定义配置可以删除。

### 悬浮窗

测试期间可显示两个悬浮窗,均可拖动,开关在设置页,实时生效:

- **控制悬浮窗**:头像、暂停或继续、展开箭头和当前模板名。展开后可切换模板、停止测试。
- **信息悬浮窗**:等宽字体、固定宽度。显示模板名与生效状态、上下行实时速率、已丢弃包数,以及当前模板里已设置的参数(只列出非零项,格式为"上行 / 下行 单位")。

### 网络抓包

设置页打开后,会把经过 VPN 的数据包写成 pcap 文件(链路类型为原始 IP),可直接用 Wireshark 打开。

- 保存位置:`/storage/emulated/0/Android/data/com.onestar.weaknet/cache`
- 文件名形如 `skynet_20261230_195500.pcap`
- 抓包会占用额外性能,不需要时请关闭

### 检查更新

应用启动时会自动检查本仓库最新的 Release,有新版本时弹窗显示更新日志:日志在一个固定高度的框里,过长可滚动;"更新"和"忽略"按钮固定在框的下方。点"忽略"后启动时不再提示该版本。设置页可以关闭启动时检查,也可以手动检查更新。仓库需要是公开的,并且至少发布过一个 Release。

### 其他设置

- 深色模式开关
- IP 列表:填写后只对这些 IP 或网段生效,留空为全部。分隔符可用 `|`、逗号、空格或换行,支持 CIDR,如 `10.0.0.0/8|1.2.3.4`
- 项目地址:跳转到本仓库

## 工作原理

应用建立一个本地 VPN 通道,读取 TUN 接口里的 IP 包,自己维护 TCP 和 UDP 的连接状态,再通过受保护的套接字把流量转发到真实网络,然后在转发的两个方向上套用整形规则:

```
被测应用 ──> TUN ──> TunEngine ──(延时 / 抖动 / 丢包 / 限速)──> 受保护套接字 ──> 真实网络
                │                                          
                └── pcap 抓包点、速率与丢弃计数
```

- `Shaper` 负责所有规则的判定:是否命中协议和 IP 范围、是否丢弃、延时多久、串行发送耗时。
- 设置了应用选择时,VPN 只接管被选应用;未选择时接管全局,并排除自身。
- 模板切换、暂停、IP 列表、抓包开关都直接作用在运行中的引擎上。

### 已知局限

- 只处理 IPv4 的 TCP 和 UDP;IPv6 与 ICMP 不会被整形。
- TCP 的随机丢包是通过"停顿重传"模拟的,不是真正丢弃后由内核重传,与真实丢包在细节上会有差异。
- 丢弃包数是整形判定次数的近似值,TCP 重传会重复计数。
- 信息悬浮窗的速率统计的是 VPN 通道内的总流量。
- 这是业余项目,没有做大规模兼容性测试,欢迎反馈。

## 构建

需要 JDK 17 以上(CI 使用 JDK 25)、Gradle 9.9.4,工程使用 AGP 9.5.0 与 Kotlin 2.4.20(AGP 内置 Kotlin 支持),编译 SDK 为 API 37。

```bash
gradle assembleRelease --no-daemon
```

未签名产物在 `app/build/outputs/apk/release/app-release-unsigned.apk`。仓库不带 Gradle wrapper,请使用本机安装的 Gradle 9.6 以上版本(AGP 9.5 的要求)。

### 版本号

版本集中在根目录的 `version.properties`:`VERSION_MAJOR`、`VERSION_MINOR`、`VERSION_PATCH` 与 `VERSION_SUFFIX` 拼成版本名(如 `0.0.2`),`VERSION_CODE` 是纯数字的构建号,每次发布必须递增,否则用户无法覆盖安装。

### Termux 本地签名

```bash
zipalign -f -p 4 app-release-unsigned.apk aligned.apk
apksigner sign --ks 你的密钥库.jks --out SkyNet.apk aligned.apk
apksigner verify -v SkyNet.apk
```

## 持续集成

`.github/workflows/build.yml` 在推送到 `main`、推送 `v*` 标签或手动触发时运行:使用 JDK 25 与 Gradle 9.9.4 构建 release,用仓库密钥对齐并签名,验证签名后上传产物 `SkyNet`;推送 `v*` 标签时还会创建 GitHub Release 并附上 APK。

需要在仓库的 Settings → Secrets and variables → Actions 里配置四个密钥:

| 名称 | 内容 |
|---|---|
| `KEYSTORE_BASE64` | 密钥库文件的 Base64,如 `base64 -w0 你的密钥库.jks` |
| `KEYSTORE_PASSWORD` | 密钥库密码 |
| `KEY_ALIAS` | 私钥条目的别名,用 `keytool -list -v` 查看 `PrivateKeyEntry` 对应的别名 |
| `KEY_PASSWORD` | 私钥密码 |

缺少任何一个密钥时,签名步骤会直接报错并说明缺哪一个。

### 发布新版本

1. 修改 `version.properties` 里的版本号和 `VERSION_CODE`(构建号必须递增)。
2. 在 `docs/release/` 下新建与标签同名的说明文件,如 `v0.0.1.md`(没有则自动生成说明)。
3. 提交后用带说明的标签触发:

```bash
git tag -a v0.0.1 -m "First Version"
git push origin v0.0.1
```

工作流会先核对标签与 `version.properties` 是否一致,不一致直接失败;随后构建、签名,创建名为 `0.0.1 First Version` 的 Release,附上 APK 和 `SHA256SUMS`。同名 Release 已存在时会被替换。

## 项目结构

```
app/src/main/java/com/onestar/weaknet/
├── data/   Profile(配置与预设)、Store(本地存储)
├── net/    WeakVpnService、TunEngine、Shaper、Pkt、PcapWriter、State
└── ui/     MainActivity、ConfigEditActivity、SettingsActivity、AppPickActivity
            OverlayService、InfoOverlayService、Updater、Ui、Icons
```

所有界面均由代码构建,图标由 `Icons.kt` 用 Canvas 绘制,没有布局 XML 和矢量图标资源。资源目录里只保留启动图标、悬浮窗头像、主题和背景。

## 权限

| 权限 | 用途 |
|---|---|
| `INTERNET` | 转发流量、检查更新 |
| `SYSTEM_ALERT_WINDOW` | 显示悬浮窗 |
| VPN 授权 | 首次点"开始测试"时系统弹窗请求 |

不收集、不上传任何数据。检查更新只会访问 GitHub 的公开接口。

## 签名与密钥安全

- 不要把 `*.jks`、`*.keystore` 提交到仓库,`.gitignore` 已忽略。
- 密钥与密码只放在 GitHub Secrets 里,不要写进代码或工作流文件。
- 令牌(token)和密码不要发给别人,泄露后立即在 GitHub 上删除并重新生成。

## 文档与模板

| 文件 | 用途 |
|---|---|
| `LICENSE` | MIT 许可证 |
| `CHANGELOG.md` | 更新日志 |
| `CONTRIBUTING.md` | 参与贡献指南 |
| `SECURITY.md` | 安全策略与漏洞报告方式 |
| `.github/ISSUE_TEMPLATE/` | Bug 反馈与功能建议表单 |
| `.github/PULL_REQUEST_TEMPLATE.md` | Pull Request 模板 |
| `.github/dependabot.yml` | 每周检查 Actions 版本更新 |
| `.editorconfig`、`.gitattributes` | 统一编码、换行与二进制文件处理 |

## 许可

本项目以 [MIT 许可证](LICENSE) 发布,版权所有 © 2026 OneStarZero。
