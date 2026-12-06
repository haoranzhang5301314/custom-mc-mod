# 自制MC模组

自制的 Minecraft **Fabric** 模组，源码托管在 GitHub 私有仓库，**由 GitHub Actions 云端构建**，本地不需要装 Java/Android 工具链。

## 版本

| 项目 | 版本 |
|---|---|
| Minecraft | 26.3 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.169.0+26.3 |
| Fabric Loom | 1.19-SNAPSHOT |
| Java（编译/运行） | 25 |
| Gradle Wrapper | 9.8.2 |

## 多版本云端构建矩阵（主要方式）

云端 CI 已升级为**多版本并行矩阵**（`.github/workflows/build.yml` + `versions.json`）：

- **自动发现**：push 后扫描 `versions.json`，`path` 下存在 Gradle 工程的版本自动进入构建矩阵，无代码版本自动跳过
- **并行构建**：每个版本独立 job、独立 JDK、独立 artifact，互不影响（`fail-fast: false`）
- **手动**：仓库 → Actions → **Build Matrix (Multi-Version)** → Run workflow
- **拿产物**：Actions 运行页面 → Artifacts → `mod-mc<版本号>`（如 `mod-mc26.3`），内为 `build/libs/*.jar`
- **灰度发布**：打 `v*` tag 时自动生成 draft release（全版本产物汇总），人工验收后手动 Publish
- **版本清单与研判**：见 [docs/VERSION-MATRIX.md](docs/VERSION-MATRIX.md)

当前矩阵目标版本：26.3（主版本，stable）、26.2、26.1.2、1.21.11、1.21.4、1.21.1、1.20.4、1.20.1、1.18.2、1.16.5。
新增版本流程：在 `versions/<mc>` 放入完整 Gradle 工程 → push → 自动构建（`versions.json` 条目默认 enabled）。

## 改版本

改 `gradle.properties` 即可（改完 push，云端自动重新编译）：

```properties
minecraft_version=26.3        # 目标 MC 版本
loader_version=0.20.1         # Fabric Loader
fabric_api_version=0.169.0+26.3
loom_version=1.19-SNAPSHOT    # 构建插件
```

> 换 MC 版本时记得同步 `src/main/resources/fabric.mod.json` 里的 `minecraft`/`java` 依赖范围和 `JavaCompile release`（见 `build.gradle`）。

## 目录结构

```
src/main/java/com/haoran/custommcmod/     # 模组主逻辑（Common 端）
  CustomMcMod.java                        # 主入口：注册物品/方块/命令
  mixin/CustomMcMixin.java                # 示例 Mixin 注入点
src/client/java/com/haoran/custommcmod/   # 客户端专属逻辑
  client/CustomMcModClient.java
  client/mixin/CustomMcMixinClient.java
src/main/resources/
  fabric.mod.json                         # 模组元数据（ID/名称/入口点/依赖）
  custommcmod.mixins.json
  assets/custommcmod/icon.png             # 模组图标
src/client/resources/
  custommcmod.client.mixins.json
.github/workflows/build.yml               # 云端构建配置
```

## 开发约定

- 模组 ID：`custommcmod`，代码包名：`com.haoran.custommcmod`
- 加内容 → 改 `CustomMcMod.onInitialize()` 或新增类 → push → 云端构建
- 构建失败：Actions 运行页看红色步骤的日志，修完再 push
- 本地想跑构建需要 JDK 25：`./gradlew build`

## License

本模板基于 Fabric 官方示例（CC0 1.0）。
