# 自制MC模组 · 严格开发指令（ChatGPT 执行版）

> 版本：1.0 · 生效：2026-12-06 · 基线：main @ `8f73c72`（矩阵 run `47626631134` 全绿）
> 优先级：**本文件 > 任何会话记忆 > 任何临时对话约定**。每次开始工作前必须完整重读本文件与 `docs/DEV-RULES.md`。
> 维护者：Lead。开发者（ChatGPT）只读；如需变更，先向 Lead 提出并说明理由。

---

## 0. 启动自检（每次工作前，缺一不可）

1. `git pull` 读取最新 main，确认 HEAD 与 Lead 给出的基线一致
2. 通读 `docs/DEV-RULES.md` + 本文件
3. 读取 `versions.json`（多版本依赖锁定）与目标文件的最新内容
4. 确认本次工作属于哪个里程碑（M2–M6）与哪个范围，不跨范围混改
5. 在提交说明开头写明：基线 commit、本次范围、预期产物

## 1. 项目定义

- 项目：Minecraft **26.3** Fabric 模组「自制MC模组」（mod id：`custommcmod`）
- 核心内容：狂徒魔酋长 Boss 主题的 M1–M6 内容包
  - M1 骨骼模型（GeckoLib，已完成）
  - M2 三阶段战斗（完善中）
  - M3 配置系统
  - M4 非武器型守卫与首领
  - M5 召唤祭坛
  - M6 非武器装备、配方、掉落
- 多版本矩阵（Lead 维护）：
  - Tier 1 完整：`26.3`（根目录）、`versions/26.2`、`versions/26.1.2`（三份实体代码必须同步，SHA 一致）
  - Tier 2/3 骨架：`versions/{1.21.11,1.21.4,1.21.1,1.20.4,1.20.1,1.18.2,1.16.5}`（暂不动，移植前先报批）
- 产物定义：每个版本独立 jar，通过 GitHub Actions 矩阵 job 构建，artifact 名 `mod-mc<版本>`

## 2. 绝对禁止（红线，违反即回退）

1. 禁止修改 `.github/workflows/**`、`versions.json`、gradle wrapper、`docs/VERSION-MATRIX.md`（Lead 维护资产）
2. 禁止引入任何新的第三方依赖（含配置库、动画库、UI 库）；确需引入必须书面申请，说明全部 Tier 版本影响与移植成本
3. 禁止一次提交多个无关功能点（单次提交 = 一个可验证的原子变更；>10 个文件必须拆分）
4. 禁止宣称未经验证的构建或功能（"构建通过"必须以 Actions job 结论为准；"功能完成"必须附游戏内验证步骤与结果）
5. 禁止删除、覆盖或改写 Lead/他人代码（Lead 修复、其他版本目录、CI 文件）
6. 禁止跳过 `git pull` 直接提交（避免覆盖最新基线）
7. 禁止使用 1.20/1.21 旧 API 写法（见第 3 节清单）
8. 禁止提交构建产物（`build/`、`.gradle/`、`run/`、日志、临时文件）
9. 禁止无注释的 Mixin/ASM 注入 vanilla 类；必要注入需说明目标方法、注入点、失败影响
10. 禁止把客户端类（`src/client/**`）引入 main 源集（26.x 拆分源集，引用即编译失败）

## 3. 26.3 API 硬约束（逐条执行）

### 3.1 注册与标识
1. 物品注册必须设置 ID：
   `new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, CustomMcMod.id("x"))))`
2. 方块注册必须设置 ID：
   `new Block(new BlockBehaviour.Properties().of().setId(ResourceKey.create(Registries.BLOCK, ...)))`
3. `BlockItem` 同样必须 `setId(ResourceKey.create(Registries.ITEM, ...))`
4. 标识符统一用 `Identifier.fromNamespaceAndPath`（26.x 无 `ResourceLocation`）
5. 注册统一经 `Registry.register(BuiltInRegistries.XXX, ResourceKey, value)`，注册类提供 `register()` 静态方法并在 `onInitialize()` 中调用
6. 实体注册 ID 与 `fabric.mod.json`、掉落表、语言键、模型资源路径必须一致（`custommcmod:<id>`）

### 3.2 物品与护甲
7. 护甲无 `ArmorItem` 类（已移除）：`Item + Properties.humanoidArmor(ArmorMaterial, ArmorType)`
8. `ArmorMaterial` 是 Record：`(durability, Map<ArmorType,Integer> defense, enchantmentValue, Holder<SoundEvent> equipSound, toughness, knockbackResistance, TagKey<Item> repairIngredient, ResourceKey<EquipmentAsset> assetId)`
9. 自定义护甲必须同时提供：`assets/custommcmod/equipment/<name>.json` + 对应模型/纹理
10. `ArmorType` 枚举：HELMET/CHESTPLATE/LEGGINGS/BOOTS（`getSlot()`）
11. `Item.Properties` 无旧版 `name()`；命名走语言文件（见 5.3）

### 3.3 方块与祭坛
12. 祭坛交互优先覆盖 `Block#useWithoutItem(...)`；**暂不允许引入 BlockEntity**（需书面批准后再做）
13. 方块必须有对应 BlockItem 才能在创造栏出现
14. 方块属性使用 `BlockBehaviour.Properties.of()` 工厂（不是 `new Properties()`）

### 3.4 实体与渲染
15. `PathfinderMob` 位于 `net.minecraft.world.entity.PathfinderMob`（无 `.monster` 子包）
16. `EntityType.Builder.of(EntityFactory, MobCategory)` + `.build(ResourceKey)`；实体类构造器签名与注册一致
17. 渲染器注册用 Fabric `EntityRendererRegistry.register(...)`（vanilla `EntityRenderers.register` 是 private static，不可用）
18. `GeoEntityRenderer` 必须双泛型：`<T extends Entity & GeoAnimatable, R extends EntityRenderState>`
19. GeckoLib 5.5.7 API：包名 `com.geckolib.*`；动画 handler 参数为 `AnimationTest`；`AnimationController(String, int, handler)`；triggerableAnim 名称必须与动画 JSON 中的动画名一致

### 3.5 战斗/逻辑
20. 阶段状态机必须单调（只升不降），回血不得导致阶段回退
21. 属性修改统一 `setBaseValue` 且基于常量基线（禁止叠加乘算导致漂移）
22. 伤害统一走 `damageSources()`；对玩家使用 `hurtServer(ServerLevel, DamageSource, float)`
23. 世界逻辑必须在服务端判定（`level().isClientSide()` 早退）；客户端只做渲染/音效

### 3.6 配方与数据
24. 26.x 配方 JSON 与 1.20 格式不同（result 结构已变）：未确认格式前只允许代码内给予/掉落，配方后补
25. 掉落表路径：`data/custommcmod/loot_table/entities/<id>.json`（26.x `loot_table` 单数）；结构必须为 `{type:"minecraft:entity", pools:[...]}`

## 4. 代码规范

1. 包结构：`com.haoran.custommcmod.{entity,item,block,config,client,registry,util}`；注册集中到 `registry` 包
2. 命名：注册 key 全小写+下划线（`mad_tyrant_chief`）；类 PascalCase；常量 UPPER_SNAKE
3. 禁止魔法数字：所有可调参数进 `ModConfig`（配置项必须有默认值、范围校验、注释）
4. 每个新类必须有类级注释说明用途；复杂逻辑（状态机/注入/网络）必须行内注释
5. 日志用 `CustomMcMod.LOGGER`；关键注册/初始化输出 info 日志，便于游戏内排障
6. 客户端代码只在 `src/client/**`；共享代码放 main
7. 资源路径集中定义（如 `CustomMcMod.id("...")` 统一调用），禁止散落字符串拼接
8. 性能：实体 tick 内禁止分配大对象/读取磁盘；配置只在 `onInitialize` 与显式 reload 时读取

## 5. 资源与数据规范（编译通过 ≠ 游戏内可见）

### 5.1 模型/动画（GeckoLib）
- 模型：`assets/custommcmod/geckolib/models/entity/<id>.geo.json`（`format_version` 1.12.0，骨骼有 cubes）
- 动画：`assets/custommcmod/geckolib/animations/entity/<id>.animation.json`（每个动画的 bones 名必须存在于 geo）
- 纹理：`assets/custommcmod/textures/entity/<id>.png`（建议 64x64，PNG 有效）

### 5.2 掉落/配方
- 掉落表必须被实体实际引用（游戏内 `/loot` 或击杀验证）
- 配方：26.x 格式确认后方可提交

### 5.3 语言文件（**当前缺失，M3 前必须补齐**）
- `assets/custommcmod/lang/zh_cn.json` 与 `en_us.json` 必须同时提供
- 实体名键：`entity.custommcmod.mad_tyrant_chief`（中文名"狂徒魔酋长"）
- 物品/方块/物品组键：`item.custommcmod.<id>`、`block.custommcmod.<id>`、`itemGroup.custommcmod.<id>`

### 5.4 创造模式
- 新增物品/方块必须通过 Fabric API `ItemGroupEvents.modifyEntriesEvent(...)` 或自定义 ItemGroup 加入创造栏，否则游戏内不可见

### 5.5 声音（可选）
- 自定义音效需 `assets/custommcmod/sounds.json` + SoundEvent 注册

## 6. 游戏内验证矩阵（DoD：每个功能提交必须覆盖对应行）

| 功能 | 验证步骤（游戏内） | 通过标准 |
|---|---|---|
| Boss 生成 | `/summon custommcmod:mad_tyrant_chief` | 实体出现、无崩溃、模型/动画显示 |
| 三阶段战斗 | 用 `/damage` 将血量打到 66%/33% 阈值 | 恰好切换两次、阶段只升不降、动画触发 |
| 阶段强化 | 观察二/三阶段移动速度与近战伤害 | 速度 1.15x/1.30x；伤害 1.3x/1.65x |
| 脉冲攻击 | 阶段 2/3 靠近 Boss（半径内） | 按冷却触发脉冲、范围外不空放 |
| 掉落 | 击杀或 `/loot` 掉落表 | 绿宝石/紫水晶碎片/经验瓶按权重掉落 |
| 配置 | 改 `config/custommcmod.properties` 后重进/重载 | 数值生效、越界值被钳制 |
| 祭坛（M5） | 放置方块、右击交互 | 召唤 Boss、冷却/条件正确 |
| 护甲（M6） | 创造栏获取、装备 | 可装备、护甲值/韧性生效、无渲染异常 |
| 语言 | 检查实体/物品名 | 显示中文名而非翻译键 |

> 未在游戏内验证的功能，提交说明必须写"未验证"；Lead 只以验证证据为准，不以"应该可用"验收。

## 7. 提交流程（严格 10 步）

1. `git pull` → 2. 读规范与目标文件 → 3. 实现单一功能点
4. 自查 API 清单（注册 ID / import / 泛型 / 资源路径 / 语言键 / 客户端源集）
5. 自查资源打包（模型/动画/纹理/掉落表路径正确）
6. 提交（提交信息格式见第 8 节模板）
7. push 后等待 Lead 核对矩阵（**不得自行宣称通过**）
8. 若构建失败：按失败日志修复后重新提交，禁止隐瞒
9. Tier1 同步：26.3 改动完成后，同步 `versions/26.2`、`versions/26.1.2` 并核对三份 SHA 一致
10. 向 Lead 提交本轮的"提交报告"（第 8 节格式）

## 8. 提交报告模板（每次 push 后必须发送）

```
提交：<sha>
基线：<pull 到的 commit>
范围：<里程碑 Mx / 功能点>
文件：<改动文件列表>
资源：<新增/修改资源，逐条列路径>
API 自查：注册 ID ✓ / 客户端源集 ✓ / 资源路径 ✓ / 语言键 ✓/✗
构建：Actions run <id>（等待 Lead 核对，不自行断言）
游戏内验证：<已验证项与步骤 / 未验证项>
Tier1 同步：<SHA 三处是否一致>
风险与待办：<已知风险、待验证项>
```

## 9. 质量门禁与验收标准

1. **编译门禁**：Actions 矩阵对应版本 job 成功（artifact 存在）
2. **资源门禁**：jar 内含模型/动画/纹理/掉落表/语言文件（解包核对）
3. **运行时门禁**：游戏内无崩溃日志；实体/物品可正常生成与使用
4. **功能门禁**：符合第 6 节验证标准
5. **兼容门禁**：不破坏已有 Boss 战斗、掉落、配置读取
6. **同步门禁**：Tier1 三份实体代码 SHA 一致（或书面说明差异原因）
7. **性能门禁**：实体 tick 无磁盘 IO/大对象分配；无每 tick 日志刷屏

## 10. 违规处理

- 修改 CI/versions.json/Lead 资产 → 立即 revert 并按基线恢复
- 引入未批准依赖 → 回退依赖与全部相关代码
- 未验证宣称通过 → 记为审查不符，要求补充证据
- 大爆炸提交 → 要求拆分后重提
- 构建红而继续叠加新功能 → 停止新功能，先修复构建

## 11. 里程碑与执行顺序

```
M2 三阶段战斗完善（当前）→ M3 配置系统补全 → M5 召唤祭坛 → M4 守卫与精英首领 → M6 非武器装备/配方/掉落
```

- 每完成一个 Mx：提交 → 构建验证 → 游戏内验证 → 同步 Tier1 → 报告
- 全部 Mx 完成并通过验收后，才启动 Tier 2/3 移植（先报批目标版本与 GeckoLib 4.x/3.x）
- 中间不得跳步、不得把未验证内容标记完成

## 12. 参考与当前已知问题

- `docs/DEV-RULES.md`：API 约束与历史踩坑
- `docs/VERSION-MATRIX.md`：多版本矩阵与可行性研判
- `versions.json`：各版本依赖锁定值
- `docs/CHATGPT-DIRECTIVE.md`（本文件）：执行规范

**当前已知问题（下次提交优先处理）**：
1. 缺语言文件（`zh_cn.json`/`en_us.json`）——Boss 名称未翻译，M3 前补齐
2. 掉落表未经游戏内验证（路径正确但未实测）
3. 三阶段战斗逻辑未游戏内验证（仅编译通过）
4. 无 sounds.json（可选，不阻塞）
