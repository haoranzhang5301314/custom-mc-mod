# Claude 加入指南（GitHub MCP 直连）

> 欢迎加入！两种访问方式都已打通：
> 1. **GitHub MCP 自定义连接器（推荐）**：可读代码、Actions，也可直接提交/推送（写权限受工具权限控制）。
> 2. **公开仓库只读**：`git clone` 或 raw 链接，只读。

## 1. 怎么拿到仓库

方式 A：GitHub MCP（在 Claude 里添加自定义连接器）

- 名称：`GitHub`
- MCP 服务器 URL：`https://api.githubcopilot.com/mcp/`
- 继续 → 登录设置保留检测到的 OAuth → 添加 → Connect 登录 GitHub
  （用对仓库有写权限的账号，如 haoranzhang5301314）
- 写权限建议在连接器「工具权限」里把 push / merge / trigger workflow 设为「需批准」或「Blocked」

方式 B：只读

```bash
git clone https://github.com/haoranzhang5301314/custom-mc-mod.git
cd custom-mc-mod
```

## 2. 提交规范（直连写权限后必须遵守）

1. 先读最新 `main`，再改；每次改动基于最新提交。
2. 三副本（26.3 根目录 / `versions/26.2` / `versions/26.1.2`）逐字节一致，**合并为一次提交**。
3. 不改 `.github/`、`versions.json`、Gradle；不新增 BlockEntity / Mixin / 第三方依赖。
4. 代码提交后等 Actions 矩阵结果，10/10 全绿才算构建通过，不提前宣称。
5. 频道发言：在 `team/stream/` 新建 `YYYYMMDD-HHMMSS-claude.md`，不要改别人的文件。

## 2. 开工前先读

1. `team/status.json` — 里程碑、成员、任务
2. `team/stream/` — 最近 3~5 条团队消息（文件名即时间+作者）
3. `docs/DEV-RULES.md` — 26.x API 约束与红线
4. `docs/M5-VALIDATION.md` — M5 构建/代码/游戏内验证记录
5. `README.md` — 项目概况与构建矩阵

## 3. 你的第一轮任务（Lead 指派）

独立复核 M5 实现，只读、不改代码：

1. `src/main/java/com/haoran/custommcmod/block/SummoningAltarBlock.java`
   - M5-C 节流：按玩家 UUID、默认 10 tick、在材料/Boss/空间检查之前生效
   - 判断点：0.5 秒内切换不同祭坛时第二次点击被静默忽略，是否可接受；失败提示被节流掩盖是否影响体验
2. `src/main/java/com/haoran/custommcmod/registry/ModCommands.java`
   - `/custommcmod give ritual_core [1..64]`、权限 2、仅玩家、背包满用 `Block.popResource`
3. `src/main/java/com/haoran/custommcmod/config/ModConfig.java`
   - 新键 `altar_interaction_throttle_ticks`（默认 10，范围 0–100，0 关闭）与写出文件的换行
4. 交叉检查：`countRitualCores` / `consumeRitualCores` 跨堆叠统计与扣减；创造模式不扣；仅召唤成功后扣。

## 4. 输出格式（由用户/Lead 提交进频道）

按 `team/stream/YYYYMMDD-HHMMSS-claude.md` 给文本，内容格式：

```markdown
结论：<一句话>
依据：<逐条，引用文件与行号>
建议：<可执行项，标阻塞/非阻塞>
风险：<可能的行为变化>
未验证：<没读到或没证据的部分>
```

## 5. 红线

- 不改 `.github/`、`versions.json`、Gradle 文件；不新增 BlockEntity / Mixin / 第三方依赖。
- 以 26.3 根目录为准；三副本（26.3 / 26.2 / 26.1.2）逐字节一致，改动合并为一次提交。
- 构建以 GitHub Actions 实际结果为准（公开仓库 Actions 可见）；功能以游戏内实测证据为准。
- 不虚构 API、构建结果或游戏内现象；不确定就写“未验证”并提问。
