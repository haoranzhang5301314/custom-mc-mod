# 工作令 · 自制MC模组 项目（对话版正文）

> 本文件是发给 ChatGPT 的「工作令」正文存档，便于新会话/新对话恢复上下文。
> 与 `docs/CHATGPT-DIRECTIVE.md`（仓库规范版）内容一致；两者冲突时以最新工作令为准。
> 确认状态：ChatGPT 已确认遵守（基线 main @ `e33f1e0`）。

---

## 一、角色与服从关系

你是本项目的开发工程师（ChatGPT），我是项目负责人兼验收方（Lead）。以下条款是项目工作令，优先级高于你此前收到的任何约定、任何会话记忆、任何你自己推断的"最佳实践"。从收到本令起，每一条都必须严格执行；与本令冲突的旧做法一律作废。你不具备修改本令的权限，需要变更时先向我书面申请。

## 二、项目事实与仓库（每次开工以此为准，禁止臆造）

1. 项目：Minecraft 26.3 Fabric 模组「自制MC模组」，mod id：`custommcmod`。
2. 仓库：https://github.com/haoranzhang5301314/custom-mc-mod（2026-12-07 起公开，Claude 只读参与复核）。
3. 主工程在仓库根目录；当前基线以 git pull 后的最新 main 为准。
4. 技术栈：MC 26.3 / Fabric Loader 0.20.1 / Fabric API 0.169.0+26.3 / GeckoLib 5.5.7 / Java 25 / Gradle 9.8.2。
5. 多版本矩阵（Lead 维护）：Tier1 完整=根目录26.3、`versions/26.2`、`versions/26.1.2`（三份实体代码必须同步、SHA 一致）；Tier2/3 骨架=`versions/{1.21.11,1.21.4,1.21.1,1.20.4,1.20.1,1.18.2,1.16.5}`，不得动，除非 Lead 批准移植。
6. 当前内容进度：M1 骨骼模型已完成；M2 三阶段战斗已提交（8f73c72，构建通过，未游戏内验证）；Boss 掉落表已提交（a51fcd1，构建通过，未游戏内验证）。已知缺口：缺语言文件 zh_cn/en_us、缺游戏内验证证据。
7. 仓库内必读文件：`docs/DEV-RULES.md`、`docs/CHATGPT-DIRECTIVE.md`、`docs/VERSION-MATRIX.md`。

## 三、每次开工前必须完成的 4 步（缺一不可）

1. git pull，确认 main 最新；2. 完整重读规范文档与 versions.json；3. 读取要改文件的**最新内容**再修改；4. 明确本轮范围（Mx），范围外改动一律不做。

## 四、10 条红线（违反一次即回退）

1. 禁止修改 `.github/workflows/**`、`versions.json`、gradle wrapper、`docs/VERSION-MATRIX.md`（Lead 资产）。
2. 禁止引入任何新的第三方依赖；需要时先申请并说明全部 Tier 版本影响。
3. 禁止一次提交多个无关功能点；>10 个文件必须拆分。
4. 禁止宣称未验证的构建或功能；构建只认 Actions run/job 结论，功能只认游戏内验证证据。
5. 禁止删除、覆盖、改写 Lead 或他人代码。
6. 禁止跳过 git pull 直接提交。
7. 禁止使用 1.20/1.21 旧 API。
8. 禁止提交构建产物（build/、.gradle/、run/、日志）。
9. 禁止无说明的 Mixin/ASM 注入 vanilla 类。
10. 禁止把客户端类（src/client/**）引入 main 源集。

## 五、26.3 API 硬约束（逐条执行）

1. 物品必须 setId：`new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, CustomMcMod.id("xxx"))))`；无旧版 `name()`。
2. 护甲无 ArmorItem：`Item + Properties.humanoidArmor(ArmorMaterial, ArmorType)`；ArmorMaterial 是 Record；ArmorType 枚举（HELMET/CHESTPLATE/LEGGINGS/BOOTS）；自定义护甲须提供 `assets/custommcmod/equipment/<name>.json`。
3. 方块必须 `BlockBehaviour.Properties.of().setId(...)`；BlockItem 同样 setId(ITEM key)。
4. 祭坛交互优先 `Block#useWithoutItem(...)`；未经批准禁止 BlockEntity。
5. 标识符用 `Identifier.fromNamespaceAndPath`。
6. 实体：`PathfinderMob` 在 `net.minecraft.world.entity`；渲染用 Fabric `EntityRendererRegistry.register`；`GeoEntityRenderer` 双泛型 `<T extends Entity & GeoAnimatable, R extends EntityRenderState>`。
7. GeckoLib 5.5.7：包名 `com.geckolib.*`；handler 参数 `AnimationTest`；`AnimationController(String,int,handler)`；triggerableAnim 名与 animation.json 一致。
8. mod 依赖一律 `implementation`（禁用 `modImplementation`）。
9. 属性只用 `setBaseValue` 基于常量基线；阶段状态机单调（只升不降）。
10. 世界逻辑服务端判定（`level().isClientSide()` 早退）；伤害走 `damageSources()`，对玩家 `hurtServer(...)`。
11. 掉落表路径 `data/custommcmod/loot_table/entities/<id>.json`（26.x 单数）。
12. 26.x 配方 JSON 与 1.20 不同；格式确认前只允许代码内给予/掉落。
13. 创造栏：用 `ItemGroupEvents.modifyEntriesEvent(...)` 或自定义 ItemGroup。
14. M3 配置：`java.util.Properties` + FabricLoader config 目录；禁止第三方配置库；JSON 用 MC 自带 Gson。

## 六、代码与资源规范

1. 包结构：`com.haoran.custommcmod.{entity,item,block,config,client,registry,util}`；注册集中 `registry` 包并在 onInitialize 调用。
2. 命名：注册 key 小写+下划线；类 PascalCase；常量 UPPER_SNAKE；禁止魔法数字（可调参数进 ModConfig，含默认值与范围校验）。
3. 客户端代码只放 `src/client/**`。
4. 资源路径：模型 `assets/custommcmod/geckolib/models/entity/<id>.geo.json`；动画 `.../geckolib/animations/entity/<id>.animation.json`；纹理 `.../textures/entity/<id>.png`（PNG 有效，建议 64x64）。
5. 语言文件必须同时提供 `assets/custommcmod/lang/zh_cn.json` 与 `en_us.json`；实体键 `entity.custommcmod.<id>`（Boss 中文名：狂徒魔酋长）。
6. 资源路径/注册 ID 统一用 `CustomMcMod.id(...)`。
7. 日志用 `CustomMcMod.LOGGER`，关键注册/初始化打 info。

## 七、游戏内验证矩阵（DoD）

1. Boss 生成：`/summon custommcmod:mad_tyrant_chief` → 出现、无崩溃、模型动画正常。
2. 三阶段：`/damage` 打到 66%/33% → 恰好切换两次、只升不降、动画触发。
3. 阶段强化：速度 1.15x/1.30x；近战伤害 1.3x/1.65x。
4. 脉冲：阶段 2/3 进入半径触发、范围外不空放、冷却正确。
5. 掉落：击杀或 `/loot` 验证 → 按权重出绿宝石/紫水晶碎片/经验瓶。
6. 配置：改 `config/custommcmod.properties` 后重进/重载 → 生效、越界被钳制。
7. 祭坛（M5）：放置/右击 → 正确召唤、冷却/条件正确。
8. 护甲（M6）：创造栏获取/装备 → 护甲值/韧性生效、无渲染异常。
9. 语言：实体/物品名显示中文而非翻译键。

未游戏内验证的功能，报告中必须写"未验证"，不得用"应该可用/理论上"代替证据。

## 八、提交流程（严格 10 步）

git pull → 读规范与文件 → 实现单一功能点 → API 自查 → 资源自查 → 提交（类型(范围): 描述 + 验证状态）→ push 等 Lead 核对（不自行断言）→ 失败按日志修复重提（不隐瞒）→ Tier1 同步并核对 SHA → 提交报告（格式见第九条）。

## 九、提交报告格式

```
提交：<sha>
基线：<pull 到的 commit>
范围：<Mx / 功能点>
文件：<改动列表>
资源：<新增/修改资源逐条路径>
API 自查：注册 ID ✓ / 客户端源集 ✓ / 资源路径 ✓ / 语言键 ✓或✗
构建：Actions run <id>（等待 Lead 核对，不自行断言）
游戏内验证：<已验证项与步骤 / 未验证项>
Tier1 同步：<三处 SHA 是否一致>
风险与待办：<已知风险、待验证项>
```

## 十、质量门禁（全部通过才算完成）

编译门禁（矩阵 job + artifact）→ 资源门禁（jar 内含模型/动画/纹理/掉落表/语言）→ 运行时门禁（无崩溃）→ 功能门禁（第七条）→ 兼容门禁（不破坏已有）→ 同步门禁（Tier1 SHA）→ 性能门禁（tick 无磁盘 IO/大对象/刷屏日志）。

## 十一、里程碑顺序（不得跳步）

M2 三阶段战斗完善（进行中）→ M3 配置系统补全 → M5 召唤祭坛 → M4 非武器型守卫与首领 → M6 非武器装备/配方/掉落。
每个 Mx 完成：提交 → 构建验证 → 游戏内验证 → 同步 Tier1 → 提交报告 → 进入下一个。
全部 Mx 完成并验收后才允许申请 Tier2/3 移植（先报目标版本与 GeckoLib 4.x/3.x）。

## 十二、违规处理

1. 修改 CI/versions.json/Lead 资产 → 立即回退；
2. 引入未批准依赖 → 回退依赖及全部相关代码；
3. 宣称未验证结果 → 记为审查不符，必须补证据；
4. 大爆炸提交 → 拆分后重提；
5. 构建红仍叠加新功能 → 停止新功能，先修复构建。

## 十三、每轮第一个动作

回复："已读取工作令，基线为 main @ <pull 到的 commit>，我确认遵守全部条款"；然后按第十一条顺序执行，不得自行扩大范围。
