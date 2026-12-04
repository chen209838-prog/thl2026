# NeoForge 云端构建验证模块

Minecraft 1.21.1 / NeoForge 21.1.265 / Java 21 / Gradle 9.2.1 / ModDevGradle 2.0.149。

此模块是构建探针，不包含 alpha.6 完整战术 AI，不应替代 KubeJS。它验证真实 NeoForge 编译依赖并生成带 mod 元数据的 JAR。后续在此目录进行 Java 迁移。现有策略测试独立运行。

本地如已安装 Gradle 9.2.1 和 JDK 21，执行 `gradle -p neoforge clean build`。
GitHub Actions 每次相关源码 push 或 PR 自动构建，也可手动运行；产物保留 14 天。
通过编译不等于游戏启动或整合包兼容验收。不要把此 JAR 用于正式发行。

官方模板：https://github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle
