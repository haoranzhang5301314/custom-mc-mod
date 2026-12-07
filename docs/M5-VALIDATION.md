# M5 验证记录（召唤祭坛 / 猩红仪式核心）

> 状态：**构建与代码审查已通过；游戏内验证未完成。**
> 维护者：Lead（CI/版本矩阵维护方）。每次验证更新本文件。
> 基线：M5-B 修复 `de1a7b9`；M5-C `1bf1dc2`（2026-12-07）。

## 1. 构建门禁（Actions 矩阵，10 个版本）

| 里程碑 | 提交 | run | 结果 |
|---|---|---|---|
| M5-A 祭坛资源 | `c750cf0` | 47643241181 | 10/10 全绿 |
| M5-B 配置项 | `06bb0b0` | 47643675952 | 10/10 全绿 |
| M5-B 交互/召唤 | `257e401` | 47643735460 | 10/10 全绿 |
| M5-B 换行修复 | `3ea0f16` | 47644427578 | 10/10 全绿 |
| M5-B give 命令（首版） | `b8220a5` | 47644514535 | **26.3 失败**：`player.drop(ItemStack, boolean)` 在 26.3 已删除 |
| M5-B 跨版本掉落修复 | `de3b080`/`625191a`/`de1a7b9` | 47645707719（de3b080） | 10/10 全绿 |
| M5-B 最终 HEAD 认证 | `de1a7b9` | **47646240437**（workflow_dispatch 补跑） | 10/10 全绿 |
| M5-C 交互节流 | `1bf1dc2` | **47646768052** | 10/10 全绿 |
| M5 收尾小修（文案/顺序/下限/配置容错/注释/文档） | `44099f3` | **47725460136** | 10/10 全绿 |

> 过程记录：ChatGPT 为三个副本分三次 push，后两个 push run 被 GitHub 并发组取消，最终 HEAD 无有效构建证据；Lead 用 `workflow_dispatch` 在 `de1a7b9` 上补跑认证。后续规则：三副本修改合并为单次提交/push。

## 2. 代码审查结论

- **M5-B 换行修复**：`ModConfig` 配置标题 `\n` 正确，无字面反斜杠。
- **M5-B 跨堆叠材料**：`countRitualCores` 统计全背包总数，`consumeRitualCores` 跨堆叠扣减；仅召唤成功后扣除，失败不扣。
- **M5-B give 命令**：`/custommcmod give ritual_core [1..64]`，权限 2、仅玩家、背包满时 `Block.popResource` 掉落；`player.drop(ItemStack, boolean)` 在 26.3 已删除，已改为三版本均存在的 `Block.popResource(Level, BlockPos, ItemStack)`（已用官方 26.3/26.2/26.1.2 server jar 核验）。
- **M5-C 节流**：在服务端/玩家校验之后、材料/Boss/空间检查之前按玩家 UUID 节流；`altar_interaction_throttle_ticks` 默认 10、范围 0–100、0 关闭；服务端停止时清空两张内存表（顺带修复单 JVM 切换存档的残留）。
- 节流范围：按玩家 UUID 全局共享，所有祭坛共用；0.5 秒内从一座祭坛切换到另一座时，第二次点击同样会被静默忽略。这是当前设计取舍。
- 未引入 BlockEntity / Mixin / 客户端类 / 第三方依赖；资源文件未改。

## 3. 三副本一致性（Tier1：26.3 根目录 / 26.2 / 26.1.2）

| 文件 | git blob SHA（三副本相同） |
|---|---|
| `registry/ModCommands.java` | `9b6fffb78d432938b1487d3e57aba7ca38478f65`（M5-B 修复后） |
| `block/SummoningAltarBlock.java` | `d625212b85bd48419806d990c86daccba5e29dfa`（M5-C） |
| `config/ModConfig.java` | `87b2a495b5b51e1d1c2544097211629a2ae637a2`（M5-C） |

## 4. JAR 核验（M5-C，run 47646768052）

三个 Tier1 产物均确认：`SummoningAltarBlock.class` 含节流逻辑与 `ServerLifecycleEvents` 引用、`ModConfig.class` 含 `altar_interaction_throttle_ticks`、祭坛资源 7/7、依赖版本正确（26.3 geckolib>=5.5.7、26.2 >=5.5.8、26.1.2 >=5.5.3）。

## 5. 游戏内验证（未完成）

待测项与步骤见手机测试包：`/sdcard/Download/DSH-Go/MC验证-Pojav/26.1.2修复包/`。
- 最新测试包：`custommcmod-0.1.0-26.1.2-M5final.jar`（sha256 `11b34ef2…`，来自 run 47725460136，含 M5 收尾小修）
- 测试步骤：同目录 `M5-B测试步骤.md`（含 Claude 补充的 a/b/c 三项边界测试）

| 项目 | 通过标准 | 状态 |
|---|---|---|
| 祭坛放置/破坏/创造栏可见 | 26.1.2 客户端正常放置、创造栏能找到方块与核心 | 未验证 |
| 配置标题换行 | `config/custommcmod.properties` 出现 `# M5 召唤祭坛` 且换行正常 | 未验证 |
| 右键召唤 | 灵魂火粒子+音效，Boss 在祭坛上方生成，扣 1 核心 | 未验证 |
| 失败不扣材料 | 冷却中/空间不足/禁用时提示且材料不减 | 未验证 |
| 冷却提示 | 冷却中提示剩余秒数 | 未验证 |
| 重启重置 | 退出重进后冷却清零 | 未验证 |
| `/custommcmod give ritual_core` | 默认 1 个、指定数量生效、背包满时掉落（需要 OP / 开启作弊，权限等级 2） | 未验证 |
| M5-C 连点节流 | 0.5 秒内连点只处理一次、无重复提示/重复召唤/重复扣材料；0 关闭、100 为 5 秒 | 未验证 |

测试前提：
- 测试 `altar_enabled=false` 的失败不扣材料时，背包应携带至少配置要求数量的猩红仪式核心；禁用提示优先于材料检查，携带核心是为了核实失败时材料确实没有被扣除。
- `/custommcmod give ritual_core [数量]` 需要 OP 或开启作弊（权限等级 2），且只能由玩家执行。

## 6. 独立复核记录（Claude，2026-12-07）

- Claude 通过 GitHub MCP 只读接入，对 M5-B/C 做了独立复核，结论「无阻塞项」，归档于 `team/stream/20261207-085100-claude.md`；Lead 回执见 `team/stream/20261207-085300-lead.md`。
- **已驳回的疑点**：Claude 怀疑 `give` 在背包只放下一部分时丢物品。Lead 反汇编 26.3 官方 server jar 核验 `Inventory.add(int, ItemStack)`：非创造玩家只有整组全部放入才返回 `true`，部分放入返回 `false`，因此 `!add && !isEmpty → popResource` 的写法正确；剩余物品会落地。
- **采纳的非阻塞建议**：空间不足提示文案（Boss 尺寸 1.15×2.85，需上方约 3 格净空）；`altarEnabled` 检查提前到材料检查之前；`altar_max_nearby_bosses` 范围应由 0..16 改为 1..16；`ModConfig.load` 需捕获畸形 `\uXXXX` 引发的 `IllegalArgumentException`；文档补充节流为「按玩家、所有祭坛共用」。
- **补充实测项**（待用户游戏内执行）：相邻祭坛 0.5 秒内切换点击；按住右键时的失败提示频率；祭坛紧贴墙时召唤。
- 构建 job 级证据：run 47646768052（1bf1dc2）与 47716736413（04b9149）各 10 个 Build job 全部 success（Lead 本机 gh 核对）。

## 7. 注意

- Actions 成功 ≠ 功能验证；本文件只把有实际证据的项目标为已验证。
