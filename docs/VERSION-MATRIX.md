# 多版本云端构建矩阵 · 版本清单与可行性研判

> 更新：2026-12-06 · 维护入口：`versions.json` + `.github/workflows/build.yml`

## 一、总体设计

云端 CI 从「单版本流水线」升级为「多版本并行矩阵」，分两层：

- **底座层（已落地）**：`versions.json` 声明目标版本 → CI 自动发现 → 每版本独立 job 并行构建 → 独立 artifact 归档 → tag 触发 draft release（人工灰度发布）
- **广度层（持续跟进）**：目标版本清单逐个研判，按「直接跑 / 打补丁 / 兼容层重写 / 不可行」分级，代码按版本注入即可自动进入流水线

设计原则：

1. **框架先行**：矩阵框架与目标清单先就位，代码后到
2. **代码按版注入**：谁有代码谁构建，没代码的版本自动跳过，不阻塞其他版本
3. **多线隔离**：`fail-fast: false`，单版本失败不影响其他版本
4. **灰度发布 + 回滚**：tag 触发 draft release，人工验收后 Publish；回滚复用旧 tag 产物
5. **稳定版长期保留**：stable 版本进入必过门禁；experimental/planned 版本失败仅告警

## 二、目标版本清单

| # | MC 版本 | 分层 | 构建状态 | Jar 大小 | 产物 artifact | 研判 |
|---|---|---|---|---|---|---|
| 1 | 26.3 | Tier 1 | ✅ 完整（Boss） | 22.6 KB | `mod-mc26.3` | 主版本，直接跑 |
| 2 | 26.2 | Tier 1 | ✅ 完整（Boss） | 22.7 KB | `mod-mc26.2` | 直接跑，已移植 |
| 3 | 26.1.2 | Tier 1 | ✅ 完整（Boss） | 22.7 KB | `mod-mc26.1.2` | 直接跑，已移植 |
| 4 | 1.21.11 | Tier 2 | ✅ 骨架 | 9.1 KB | `mod-mc1.21.11` | 待渲染层适配（GeckoLib 5.4.6） |
| 5 | 1.21.4 | Tier 2 | ✅ 骨架 | 9.1 KB | `mod-mc1.21.4` | 待渲染层适配（GeckoLib 4.8.5） |
| 6 | 1.21.1 | Tier 2 | ✅ 骨架 | 9.1 KB | `mod-mc1.21.1` | 待渲染层适配（GeckoLib 4.9.6） |
| 7 | 1.20.4 | Tier 2 | ✅ 骨架 | 9.1 KB | `mod-mc1.20.4` | 待兼容层重写（GeckoLib 4.4.4） |
| 8 | 1.20.1 | Tier 2 | ✅ 骨架 | 9.1 KB | `mod-mc1.20.1` | 待兼容层重写（GeckoLib 4.8.6） |
| 9 | 1.18.2 | Tier 3 | ✅ 骨架 | 7.0 KB | `mod-mc1.18.2` | 待独立代码（GeckoLib 3.0.80） |
| 10 | 1.16.5 | Tier 3 | ✅ 骨架 | 7.0 KB | `mod-mc1.16.5` | 待独立代码（GeckoLib 3.0.107） |

> 构建验证：run 47625457332 —— 10 个版本并行构建全部成功（最长 2m6s，26.3 仅 46s）。
> Tier 1 三版本含完整 Boss 内容（实体/模型/动画/战斗/掉落/配置）；Tier 2/3 为最小可编译骨架，待按版本 API 移植功能。
> 构建 JDK 统一 25（官方模板全版本已迁移）；各版本运行时 Java 需求见 `javaRuntime` 字段。

### 分级说明

| 分级 | 含义 | 代码策略 | 维护成本 |
|---|---|---|---|
| **Tier 1 · 直接跑** | Fabric/GeckoLib/API 与主版本同代，差异小 | 同一套源码微调 | 低 |
| **Tier 2 · 打补丁** | 版本可用，但渲染/注册 API 有明显差异（GeckoLib 4.x vs 5.x） | 独立 Gradle 工程，渲染层重写 | 中 |
| **Tier 3 · 独立代码** | 老版本 API 断裂（GeckoLib 3.x、Java 8、注册系统不同） | 独立代码库，仅共享玩法设计 | 高 |
| **不可行** | Fabric 加载器不存在 / API 无从适配 | 不进入矩阵，只做记录 | — |

## 三、逐版本研判

### Tier 1（优先落地）

- **26.3**：当前主版本，M1–M6 Boss 内容开发中，矩阵构建已通过
- **26.2 / 26.1.2**：26.x 同代，实体/渲染/注册 API 基本一致；复制主版本工程后改 `gradle.properties` 依赖 + 少量 API 补丁即可
- 风险点：26.x 内部小版本之间仍有 API 变动（如方法改名），以编译错误为准逐项修

### Tier 2（需渲染层适配）

- **1.21.11**：GeckoLib 5.4.6，与 26.3 的 5.5.7 渲染 API 有差异（`GeoEntityRenderer` 泛型、`EntityRendererRegistry` 注册方式等），需适配
- **1.21.4 / 1.21.1**：GeckoLib 4.x 体系（`GeoEntityRenderer<T>` 单泛型、`AnimationState` 等），渲染/动画代码需按 4.x 重写；实体/战斗逻辑可复用
- **1.20.4 / 1.20.1**：GeckoLib 4.x + Java 17；注册 API 与 26.x 差异大（实体属性、渲染注册、mixin 目标），需兼容层重写
- 风险点：Java 17/21 混用、Loom 版本差异、Fabric API 旧接口

### Tier 3（独立代码库）

- **1.18.2**：GeckoLib 3.0.80，渲染/动画模型体系完全不同；1.18 世界生成/实体系统也与现版本不同
- **1.16.5**：GeckoLib 3.0.107 + Java 8；注册 API（Fabric 0.42）古老，需单独工程
- 风险点：Java 8 工具链、Gradle 老版本、IDE 支持差

### 不可行（仅记录，不进入矩阵）

| 版本范围 | 原因 |
|---|---|
| **1.0 ~ 1.13** | Fabric 加载器从 1.14 才开始；这些版本用 ModLoader/LiteLoader/Forge，是另一套代码库 |
| **26.4 / 27.x / 28.x / 29.9** | 26.4 仅为 RC（GeckoLib 未发布）；27+ 不存在，无法预适配。发布且 GeckoLib 就绪后按模板加入 |
| **跨加载器（Forge/NeoForge）** | 需要 Architectury 多加载器工程，属于另一条独立流水线，不在本矩阵范围 |

## 四、代码注入约定（给 ChatGPT / 开发者）

1. **目录约定**：主版本 26.3 在仓库根目录（`path: "."`）；其他版本放 `versions/<mc版本>/`，每个目录一个完整 Gradle 工程（含 `gradlew`）
2. **依赖锁死**：每个版本工程的 `gradle.properties` 写死 `minecraft_version` / `loader_version` / `fabric_api_version` / `geckolib` 版本（对应 `versions.json` 中的值）
3. **自动发现**：push 后 CI 扫描 `versions.json`，`path` 下存在 `gradlew` 的版本自动进入构建矩阵；没有代码的版本自动跳过并打 notice
4. **开关**：新增/停用版本只需改 `versions.json` 中对应条目的 `enabled`
5. **测试门禁**：CI 执行 `./gradlew build`（含单元测试）；构建失败时该版本 job 标红，其他版本不受影响
6. **产物**：每个版本独立 artifact `mod-mc<版本号>`（如 `mod-mc26.3`），保留 90 天

## 五、灰度发布与回滚

**发布流程**：

```
开发 → push main（每次自动多版本构建）→ 打 tag v<version> → CI 生成 draft release（含全部版本产物）
     → 人工逐版本验收（下载 jar 装进对应版本游戏测试）→ 手动 Publish（灰度门禁）
```

**回滚通道**：

- 已发布版本出错：在 GitHub Releases 中把上一稳定版本重新 Publish 为 latest，或直接使用旧 tag 产物
- 某版本构建损坏：在 `versions.json` 把该版本 `enabled` 置 false，重新构建即排除该版本产物，其他版本不受影响
- CI 框架本身回滚：workflow 文件有版本历史，可 revert 到上一个可用提交

## 六、维护成本与性能

| 项目 | 开销 |
|---|---|
| CI 分钟 | 每版本约 1–2 分钟（首次含依赖下载），并行执行；GitHub Actions 公开仓库免费额度充足（私有仓库为 2000 分钟/月），10 版本 × 20 次/月 ≈ 400 分钟，余量充足 |
| 存储 | 每版本 jar 约 20–100 KB，artifact 保留 90 天，占用可忽略 |
| 维护人力 | Tier 1 每版本约 0.5–1 小时适配；Tier 2 每个 4–8 小时（渲染层）；Tier 3 每个 1–2 天（独立代码） |
| 风险 | 版本越多，单次 MC/GeckoLib 更新带来的连锁改动面越大；建议 Tier 1 保持活跃，Tier 2 按需维护，Tier 3 冻结 |

## 七、未来版本接入流程

1. 查 Fabric 与 GeckoLib 是否已支持该版本：
   - Fabric：`https://meta.fabricmc.net/v2/versions/game`
   - GeckoLib：`https://api.modrinth.com/v2/project/geckolib/version?game_versions=["<版本>"]&loaders=["fabric"]`
2. 在 `versions.json` 增加条目（含 java/fabricApi/geckolib/loom 参考值）
3. 在 `versions/<版本>/` 放置 Gradle 工程
4. push → 矩阵自动构建 → 产物验收 → 打 tag 发布
