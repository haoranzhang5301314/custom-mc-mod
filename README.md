# 自制MC模组

自制的 Minecraft **Fabric** 模组，源码托管在 GitHub **公开仓库**（[haoranzhang5301314/custom-mc-mod](https://github.com/haoranzhang5301314/custom-mc-mod)），**由 GitHub Actions 云端构建**，本地不需要装 Java/Android 工具链。

## 版本

| 项目 | 版本 |
|---|---|
| Minecraft | 26.3 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.169.0+26.3 |
| Fabric Loom | 1.19-SNAPSHOT |
| Java（编译/运行） | 25 |
| Gradle Wrapper | 9.8.2 |
| GeckoLib | 5.5.7（运行客户端需安装） |

## 当前内容

- 狂徒魔酋长 Boss：实体 ID 为 `custommcmod:mad_tyrant_chief`，可使用 `/summon custommcmod:mad_tyrant_chief` 召唤。
- 三阶段战斗逻辑、GeckoLib 模型与动画资源。
- 配置文件：首次启动后生成 `config/custommcmod.properties`，可调整 Boss 生命值、近战伤害、阶段脉冲伤害与冷却。
- Boss 基础掉落：绿宝石与紫水晶碎片（本次新增）。

## 多版本云端构建矩阵（主要方式）

云端 CI 已升级为**多版本并行矩阵**（`.github/workflows/build.yml` + `versions.json`）：

- **自动发现**：push 后扫描 `versions.json`，`path` 下存在 Gradle 工程的版本自动进入构建矩阵，无代码版本自动跳过
- **并行构建**：每个版本独立 job、独立 JDK、独立 artifact，互不影响（`fail-fast: false`）
- **手动**：仓库 → Actions → **Build Matrix (Multi-Version)** → Run workflow
- **拿产物**：Actions 运行页面 → Artifacts → `mod-mc<版本号>`（如 `mod-mc26.3`），内为 `build/libs/*.jar`
- **灰度发布**：打 `v*` tag 时自动生成 draft release（全版本产物汇总），人工验收后手动 Publish
- **版本清单与研判**：见 [docs/VERSION-MATRIX.md](docs/VERSION-MATRIX.md)
- **开发约束与协作规则（26.3 API 硬约束 / 提交流程 / 多版本同步）**：见 [docs/DEV-RULES.md](docs/DEV-RULES.md)
- **严格开发指令（红线/验证矩阵/质量门禁/提交报告模板）**：见 [docs/CHATGPT-DIRECTIVE.md](docs/CHATGPT-DIRECTIVE.md)
- **工作令正文（对话版存档）**：见 [docs/WORK-ORDER.md](docs/WORK-ORDER.md)

当前矩阵目标版本：26.3（主版本，stable）、26.2、26.1.2、1.21.11、1.21.4、1.21.1、1.20.4、1.20.1、1.18.2、1.16.5。
**全部 10 个版本已构建成功**（最近一次矩阵 2026-12-07，10/10 全绿）：26.3/26.2/26.1.2 含完整 Boss 内容，其余为可编译骨架。
新增版本流程：在 `versions/<mc>` 放入完整 Gradle 工程 → push → 自动构建（`versions.json` 条目默认 enabled）。

> 团队协作：四人（用户 / ChatGPT / Claude / Lead）通过仓库内 **[team/](team/README.md)** 频道异步协作；手机端由 DSH App 插件「全平台串流」读写。Claude 以只读方式 clone 本仓库参与独立复核，复核结论经用户或 Lead 署名提交。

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
  CustomMcMod.java                        # 主入口
  config/ModConfig.java                   # Boss 难度配置
  entity/                                 # Boss 实体与注册
src/client/java/com/haoran/custommcmod/   # 客户端专属逻辑
  client/                                 # GeckoLib 模型、渲染与客户端入口
src/main/resources/
  data/custommcmod/loot_table/            # Boss 掉落表
  assets/custommcmod/geckolib/            # GeckoLib 模型与动画
  assets/custommcmod/textures/entity/     # 实体纹理
.github/workflows/build.yml               # 云端构建配置
```

## 开发约定

- 模组 ID：`custommcmod`，代码包名：`com.haoran.custommcmod`
- MC 26.3 + GeckoLib 5.5.7：`PathfinderMob` 位于 `net.minecraft.world.entity`；`GeoEntityRenderer` 使用实体与渲染状态两个泛型；渲染注册使用 Fabric 的 `EntityRendererRegistry.register`
- 新增依赖统一使用 `implementation`，不要使用 `modImplementation`
- 加内容 → push → 云端构建；提交前先读取最新 `main`
- 构建失败：Actions 运行页看失败 job 日志，修完再 push
- 本地想跑构建需要 JDK 25：`./gradlew build`

## License

本模板基于 Fabric 官方示例（CC0 1.0）。
