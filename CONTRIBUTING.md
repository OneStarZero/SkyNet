# 参与贡献

感谢你愿意改进 SkyNet。

## 提交问题

- 缺陷请使用 Bug 模板,写清楚机型、Android 版本、被测应用、使用的模板以及复现步骤。
- 新想法请使用功能建议模板,说明使用场景。

## 本地构建

需要 JDK 17 以上、Gradle 9.6 以上(CI 使用 Gradle 9.9.4 与 JDK 25)、Android SDK 37。

```bash
gradle assembleRelease --no-daemon
```

产物为 `app/build/outputs/apk/release/app-release-unsigned.apk`,签名方法见 README。

## 代码约定

- 纯 Kotlin,不引入第三方依赖;体积是本项目的目标之一。
- 界面由代码构建,图标用 `Icons.kt` 绘制,不添加布局 XML 与位图图标。
- 颜色统一从 `Pal` 取,支持深浅两套主题。
- 不要改动 `gradle.properties` 里的 `VERSION_*`,版本号由维护者在发布时统一调整。
- 提交信息建议使用 `feat:`、`fix:`、`docs:`、`ci:`、`refactor:` 前缀。

## 提交流程

1. Fork 仓库并基于 `main` 新建分支。
2. 完成修改并确认能成功构建。
3. 发起 Pull Request,按模板说明改动与验证方式。

## 版权

提交贡献即表示你同意以本项目的 MIT 许可证发布你的代码。
