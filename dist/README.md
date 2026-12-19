# 成品（构建产物）

本目录存放仓库可直接取用的成品 JAR，由源码构建产出，随版本更新替换。

| 文件 | 说明 | 大小 (B) | SHA-256 |
| --- | --- | --- | --- |
| `tln-combat-ci-0.1.0-native-alpha.16.jar` | 原生 NeoForge 构建探针（默认惰性，需 JVM 属性 `-Dtln.ci.nativeLab=true` 启用；同时安装 KubeJS 时原生接管被屏蔽。含 alpha.15 长夜入侵、alpha.16 难度曲线/按难度附魔/破障破墙/爬梯游泳/恶魂三连火球/职业名） | 354169 | `36c8a76e16a0f5644210c659d16de3eec182b9d1406ac5f5dcc8548e3a9f530c` |

重新构建：

```bash
gradle -p neoforge build
# 产物落在 neoforge/build/libs/，复制到本目录即可
```
