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

## 云端构建（主要方式）

- **自动**：每次 `git push` 到 `main`，GitHub Actions 自动编译
- **手动**：仓库 → Actions → **Build Fabric Mod** → Run workflow
- **拿产物**：Actions 里最新成功的运行 → 页面底部 **Artifacts** → 下载 `custommcmod-jar`
  - 里面是可放进 `mods/` 的 jar（`build/libs/custommcmod-0.1.0.jar`）
- 构建规则在 `.github/workflows/build.yml`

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
