# 成品（构建产物）

本目录存放仓库可直接取用的成品 JAR，由源码构建产出，随版本更新替换。

| 文件 | 说明 | 大小 (B) | SHA-256 |
| --- | --- | --- | --- |
| `tln-combat-ci-0.1.0-native-alpha.14.jar` | 原生 NeoForge 构建探针（默认惰性，需 JVM 属性 `-Dtln.ci.nativeLab=true` 启用；同时安装 KubeJS 时原生接管被屏蔽） | 328995 | `95f8e5b8c758797ddf3426627b13072304dc3a3c649274c8bf448af75aa904cd` |

重新构建：

```bash
gradle -p neoforge build
# 产物落在 neoforge/build/libs/，复制到本目录即可
```
