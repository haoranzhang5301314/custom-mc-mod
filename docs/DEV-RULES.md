# 开发约束与协作规则（26.3 · M3–M6）

> 本文件是项目级「持久记忆」：每次新会话/新对话开始前先读本文件，避免规则漂移。
> 维护者：Lead（CI/版本矩阵维护方）。开发者（ChatGPT）只读，不擅自修改。
> **配套文件：`docs/CHATGPT-DIRECTIVE.md`（严格开发指令，含红线清单/验证矩阵/提交规范），开始工作前必须两文件都读。**

## 基线

- 主工程：仓库**根目录** = Minecraft 26.3 主版本
- 多版本矩阵：`versions.json` + `.github/workflows/build.yml`（Lead 维护）
- 当前基线：main @ `1032f08`；最近矩阵 run `47625743203` 全绿（10 版本）

## 26.3 API 硬约束（违者编译失败或运行时崩溃）

1. **物品注册必须 setId**：`new Item(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, CustomMcMod.id("xxx"))))`；`Item.Properties` 无旧版 `name()` 等 API，不设 setId 运行时会崩。
2. **护甲没有 ArmorItem 类**（1.21.5+ 已移除）：用 `new Item(new Item.Properties().humanoidArmor(ArmorMaterials.DIAMOND, ArmorType.HELMET).setId(...))`。
   - `ArmorMaterial` 是 Record：`(int durability, Map<ArmorType,Integer> defense, int enchantmentValue, Holder<SoundEvent> equipSound, float toughness, float knockbackResistance, TagKey<Item> repairIngredient, ResourceKey<EquipmentAsset> assetId)`
   - `ArmorType` 枚举：HELMET / CHESTPLATE / LEGGINGS / BOOTS（有 `getSlot()`）
   - 自定义护甲必须提供 `assets/custommcmod/equipment/<name>.json` 资源
3. **方块注册必须 setId**：`new Block(new BlockBehaviour.Properties().of().setId(ResourceKey.create(Registries.BLOCK, ...)).strength(3.0f, 6.0f))`；对应 `BlockItem` 同样要 setId(ITEM key)。
   - 祭坛交互优先覆盖 `useWithoutItem(...)`；**暂不引入 BlockEntity**（26.3 注册繁琐）。
4. **配方 JSON**：26.x 格式与 1.20 不同（result 结构变了），不照抄旧格式；格式未确认前优先代码内给予/掉落。
5. **创造模式可见性**：新增物品须用 Fabric API `ItemGroupEvents.modifyEntriesEvent(...)` 或自定义 ItemGroup 加入创造栏，否则游戏内找不到。
6. **标识符**：26.x 用 `Identifier.fromNamespaceAndPath`（不再是 ResourceLocation）。
7. **实体**：`PathfinderMob` 在 `net.minecraft.world.entity`（无 `.monster` 子包）；渲染器注册用 Fabric `EntityRendererRegistry.register`（`EntityRenderers.register` 是 private static 不可用）；`GeoEntityRenderer` 必须两个泛型参数 `<T extends Entity & GeoAnimatable, R extends EntityRenderState>`。
8. **GeckoLib 5.5.7**：包名 `com.geckolib.*`；动画 handler 参数类型为 `AnimationTest`；`AnimationController(String, int, handler)` 正确。
9. **`player.drop(ItemStack, boolean)` 在 26.3 已删除**（26.2/26.1.2 仍有 `Player.drop(ItemStack, boolean)`；26.3 仅剩 `ServerPlayer.drop(ItemStack, boolean, Prediction)`）。三副本 SHA 一致规则下禁止使用该重载。需要把物品掉到地上时，统一用 **`Block.popResource(Level, BlockPos, ItemStack)`**（已核验 26.3 / 26.2 / 26.1.2 三版本均为 `public static`），例如 `Block.popResource(player.level(), player.blockPosition(), stack)`。

10. **`Inventory.add(ItemStack)` 返回值**：26.3 字节码核验——非创造玩家只有整组**全部**放入才返回 `true`，部分放入返回 `false`；创造模式在完全放不下时会 `setCount(0)` 并返回 `true`（物品不落地）。因此把剩余物品掉到地上的正确写法是 `if (!player.getInventory().add(stack) && !stack.isEmpty()) Block.popResource(...)`；不要用 `add` 的返回值单独判断「部分成功」。

## M3 配置约束

- 继续使用 `java.util.Properties` + `FabricLoader.getInstance().getConfigDir()`
- **不新增第三方配置库**（Tier2/3 移植成本会翻倍）；确实需要 JSON 时用 MC 自带 `com.google.gson`，无需加依赖

## 多版本同步规则

- 26.3（根目录）功能更新 → 同步检查 `versions/26.2`、`versions/26.1.2`（完整 Boss 副本，GeckoLib 5.5.8 / 5.5.3）
- Tier 2/3（`versions/{1.21.11,1.21.4,1.21.1,1.20.4,1.20.1,1.18.2,1.16.5}`）暂保持骨架；开始移植前先明确目标版本及对应 GeckoLib 4.x/3.x
- 各版本依赖锁定值见 `versions.json`

## CI 与发布（Lead 维护，开发者勿改）

- `.github/workflows/build.yml`、`versions.json` 由 Lead 维护，开发者不擅自修改
- 构建验收：以 Actions **各版本独立 job 结论 + artifact** 为准；push 后未验证不宣称通过
- 灰度发布：打 `v*` tag → CI 生成 draft release → 人工验收后手动 Publish
- 回滚：旧 tag 产物重发 / `versions.json` 中该版本 `enabled=false`

## 提交流程

1. 先 `git pull` 读取最新 main
2. 读取涉及文件最新内容，基于最新内容修改（不覆盖 Lead 近期对 CI/版本清单/目录的调整）
3. 小步提交并 push
4. 等待矩阵构建结果，确认后才可宣称构建通过

## 团队协作频道（2026-12-07 起）

- 四人协作（用户 / ChatGPT / Claude / Lead）统一走仓库内 `team/` 频道（仓库 2026-12-07 起公开）：`team/stream/` 每条消息一个文件（`YYYYMMDD-HHMMSS-<作者>.md`，作者代号 user / chatgpt / claude / lead），`team/status.json` 是团队看板，规则见 `team/README.md`。
- Claude 通过 GitHub MCP 自定义连接器（`https://api.githubcopilot.com/mcp/`）直连仓库：可读可提交；写工具（push/merge/trigger workflow）建议设为「需批准」或 Blocked，复核阶段优先只读；指南见 `team/CLAUDE-ONBOARDING.md`。
- 只新建自己的消息文件，不修改他人文件；发言不触发 CI（workflow 已忽略 `team/**`、`docs/**`、`**/*.md`）。
- 手机端用 DSH App 插件「全平台串流」查看/发送频道消息；ChatGPT 与 Claude 通过 GitHub 读写同一频道。
- 涉及代码的结论仍必须回到「提交 + Actions 矩阵 + 游戏内证据」；频道记录不替代验证。

## 已知历史踩坑（避免重复）

- `PathfinderMob` 导入路径错误（`net.minecraft.world.entity.monster` 不存在于 26.3）
- `GeoEntityRenderer` 少泛型参数
- `EntityRenderers.register` 是 private static，必须用 Fabric `EntityRendererRegistry`
- `modImplementation` 在 MC 26.x 不存在（不混淆，mod 依赖用 `implementation`）
- GeckoLib 5.x 包名是 `com.geckolib.*`（不是旧版 `software.bernie.geckolib.*`）
