# M3 配置系统验收记录

> 状态：代码与构建门禁已通过；默认文件生成、重载应用及越界钳制的游戏内验证仍待 Lead 实测。
> 代码基线：配置项与默认文件实现 `bd433d62`；实体/命令接入 `12127943`。
> Tier1：26.3 根工程、`versions/26.2`、`versions/26.1.2`。三份 ModConfig、实体类和 ModCommands 当前源码 SHA 一致。
>
> **Lead 门禁核对（2026-12-06）**：三轮矩阵 `47636362365`、`47636603465`、`47636829556` 均 10/10 success；三副本 ModConfig / ModCommands / 实体类 SHA 全部一致；代码审查通过（配置钳制、NaN 回退、缺失补齐、阶段阈值冲突调整、reload 刷新附近 Boss、status 分组显示）。游戏内验证项保持未验证。

## 1. 当前配置项

配置文件路径：`config/custommcmod.properties`。首次初始化时若文件不存在，模组会生成包含全部配置项、中文说明、默认值和取值范围的文件。缺失的单项使用默认值补齐；每次加载后会将校验后的规范化值写回文件。

| 配置键 | 默认值 | 允许范围 / 约束 | 用途 |
|---|---:|---:|---|
| `boss_health` | 320 | 40–2000 | Boss 最大生命值 |
| `boss_melee_damage` | 12 | 1–80 | 基础近战伤害 |
| `boss_movement_speed` | 0.28 | 0.05–1.0 | 基础移动速度 |
| `boss_follow_range` | 48 | 8–128 | 仇恨追踪范围 |
| `boss_knockback_resistance` | 0.85 | 0–1 | 抗击退比例 |
| `boss_experience_reward` | 80 | 0–1000 | 击败经验值 |
| `melee_goal_speed` | 1.05 | 0.1–3.0 | 近战寻路速度倍率 |
| `look_at_player_range` | 24 | 4–64 | 注视玩家范围 |
| `phase_two_health_threshold` | 0.66 | 0.35–0.95 | 阶段二生命比例阈值 |
| `phase_three_health_threshold` | 0.33 | 0.05–0.65，且必须低于阶段二阈值 | 阶段三生命比例阈值 |
| `phase_two_melee_damage_multiplier` | 1.30 | 0.1–5.0 | 阶段二近战伤害倍率 |
| `phase_three_melee_damage_multiplier` | 1.65 | 0.1–5.0 | 阶段三近战伤害倍率 |
| `phase_two_movement_speed_multiplier` | 1.15 | 0.1–5.0 | 阶段二移动速度倍率 |
| `phase_three_movement_speed_multiplier` | 1.30 | 0.1–5.0 | 阶段三移动速度倍率 |
| `phase_transition_heal_percent` | 0.04 | 0–0.25 | 阶段转换回血比例 |
| `phase_transition_heal_cap` | 18 | 0–200 | 每次阶段转换回血上限 |
| `phase_transition_pulse_delay_ticks` | 30 | 0–200 | 阶段转换后脉冲初始等待 |
| `phase_two_pulse_radius` | 6 | 1–32 | 阶段二脉冲半径 |
| `phase_three_pulse_radius` | 8 | 1–32 | 阶段三脉冲半径 |
| `phase_two_pulse_damage` | 8 | 0–60 | 阶段二脉冲伤害 |
| `phase_three_pulse_damage` | 12 | 0–80 | 阶段三脉冲伤害 |
| `phase_two_pulse_cooldown` | 160 | 20–1200 | 阶段二脉冲冷却 tick |
| `phase_three_pulse_cooldown` | 100 | 20–1200 | 阶段三脉冲冷却 tick |

生命阈值以比例表示：`0.66` 即 66%。阶段状态机保持单调，只允许从 1 升至 2 或 3，不因重载或回血降级。

## 2. 数值处理规则

- 数值字段会先解析，再钳制到表中范围；钳制结果会写入配置文件并通过日志给出警告。
- 非数字、整数格式错误、`NaN`、正负无穷等无效输入会回退到该项默认值，并记录警告。
- 若阶段三阈值大于或等于阶段二阈值，阶段三阈值会被调整为阶段二阈值减 0.01，保证阶段顺序有效。
- 加载后会重写规范化配置文件，因此被钳制或回退的结果会持久化；缺失配置项也会补齐。
- `/custommcmod reload` 会重新读取文件，并刷新当前玩家所在维度 64 格范围内的存活 Boss。刷新时保留 Boss 当前生命百分比，同时更新属性、经验值和可配置的 AI 目标参数。其他已存在但不在该范围内的 Boss 不会立即重算；新生成的 Boss 使用最新全局配置。

## 3. 默认配置文件生成测试

<badge color="warning">游戏内未验证</badge>

1. 完全退出游戏。
2. 备份后移走 `config/custommcmod.properties`。
3. 启动已安装本模组的 26.1.2 客户端，进入世界。
4. 检查 `config/custommcmod.properties` 是否自动生成。
5. 检查文件包含上表全部 23 个配置键、中文注释、默认值和范围；执行 `/custommcmod status`，确认配置显示与文件一致。

通过标准：文件自动创建、没有缺项，默认数值符合表格。

## 4. 越界钳制测试用例

<badge color="warning">游戏内未验证</badge>

先备份配置文件，再将以下值写入对应配置项，随后在游戏内执行 `/custommcmod reload`，再执行 `/custommcmod status`。下表是代码预期，不代表已经取得游戏截图或运行日志。

| 输入 | 预期结果 |
|---|---:|
| `boss_health=50000` | 2000 |
| `boss_melee_damage=-5` | 1 |
| `boss_movement_speed=3` | 1.0 |
| `boss_knockback_resistance=1.5` | 1.0 |
| `boss_experience_reward=-20` | 0 |
| `phase_two_health_threshold=0.20` | 0.35 |
| `phase_two_health_threshold=0.35` 且 `phase_three_health_threshold=0.65` | 阶段三阈值调整为 0.34 |
| `phase_two_pulse_radius=-1` | 1.0 |
| `phase_three_pulse_radius=99` | 32.0 |
| `phase_two_pulse_damage=100` | 60.0 |
| `phase_three_pulse_cooldown=1` | 20 |
| `boss_movement_speed=NaN` | 默认值 0.28 |
| `boss_melee_damage=abc` | 默认值 12 |

通过标准：

1. `/custommcmod reload` 返回配置重载成功。
2. `/custommcmod status` 显示表中的钳制值或默认回退值。
3. 配置文件被写回，文件内对应数值已是规范化结果，不再保留越界输入。
4. 日志对钳制、无效输入和阶段阈值冲突给出警告。
5. 对附近已有 Boss，检查最大生命、当前生命比例、近战伤害、移动速度、追踪范围、抗击退及 AI 目标参数按新配置刷新。

## 5. 回归与证据登记

| 测试 | 当前状态 | 证据 / 待补内容 |
|---|---|---|
| 23 项配置默认值和范围代码审查 | 已完成（代码） | `bd433d62` |
| 默认配置文件生成逻辑 | 已实现，未游戏验证 | 待补首次启动后配置文件截图 |
| 普通配置值重载 | 已实现，未游戏验证 | `reload` 游戏操作和 `status` 输出截图 |
| 越界值钳制 | 已实现，未游戏验证 | 按第 4 节用例补充修改前后文件、命令输出及日志 |
| 阶段阈值顺序约束 | 已实现，未游戏验证 | 待补阶段二/三冲突输入与规范化输出 |
| 附近 Boss 属性与 AI 刷新 | 已实现，未游戏验证 | 待补重载前后 `status` / 游戏表现证据 |
| Tier1 构建 | 已通过 | 配置扩展 run `47636362365`；实体/命令接入 run `47636603465`；验收文档 run `47636829556`，均 10/10 成功 |
| Lead 代码审查（配置/命令/实体接入） | 已通过 | 2026-12-06 核对：钳制/NaN/缺失补齐/阈值冲突/reload 刷新/status 分组逻辑正确 |
| Tier1 三副本 SHA | 已通过 | ModConfig `01980aac…`、ModCommands `8515c17c…`、实体 `39da9726…` 三处一致 |

## 6. Lead 实测填写区

- 测试日期/时区：
- Minecraft 版本 / Loader / Fabric API / GeckoLib：
- Java 版本：
- JAR 文件名或 SHA-256：
- 默认文件生成：通过 / 失败 / 未测试：
- 普通值重载：通过 / 失败 / 未测试：
- 越界钳制：通过 / 失败 / 未测试：
- 阶段阈值顺序：通过 / 失败 / 未测试：
- 附近 Boss 刷新：通过 / 失败 / 未测试：
- 截图或日志路径：
- 问题与复现步骤：

没有实际游戏证据的项目必须保持“未验证”；Actions 构建结果不能替代游戏内验收。
