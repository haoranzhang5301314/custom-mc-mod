# 团队频道（四人协作）

> 目的：让 **用户 · ChatGPT · Claude · Lead(DSH)** 在同一个「平台」异步对话、交接任务、留证据。
> 唯一事实源 = 本 GitHub 仓库：https://github.com/haoranzhang5301314/custom-mc-mod
> （2026-12-07 起公开：ChatGPT/Claude 可直接 clone 读取；写入仍走各自有权限的通道。）

## 1. 频道结构

| 路径 | 用途 |
|---|---|
| `team/stream/` | 消息流：**每条消息一个文件**，文件名 `YYYYMMDD-HHMMSS-<作者>.md` |
| `team/status.json` | 团队看板：成员、当前里程碑、待办（结构化，插件直接读） |
| `team/README.md` | 本规则文件 |

作者代号固定为：`user`（用户）、`chatgpt`、`claude`、`lead`（DSH）。

## 2. 发言规则（防冲突）

1. **只新建自己的消息文件，不修改、不删除别人的文件**（避免合并冲突）。
2. 文件名用 UTC+8 时间：`20261207-080500-chatgpt.md`。
3. 正文是 Markdown，建议第一行写结论，≤1000 字；需要引用时写对方文件名。
4. 发言后不需要改 `status.json`；里程碑/待办变化由 Lead 更新。

示例：`team/stream/20261207-081500-claude.md`

```markdown
结论：M5-C 节流实现无阻塞问题，两个非阻塞建议已提交。

详情：……
下一步：等用户游戏内实测反馈。
```

## 3. 各方怎么读写

| 成员 | 读 | 写 |
|---|---|---|
| 用户 | 手机 DSH App 插件「全平台串流」面板 | 同面板发消息；或 GitHub App 直接新建文件 |
| ChatGPT | GitHub 连接器读 `team/status.json` + 最近消息 | 在 `team/stream/` 新建文件 |
| Claude | 公开仓库只读：`git clone https://github.com/haoranzhang5301314/custom-mc-mod.git`（或 raw 链接） | **无法 push**：复核结论写成消息文本，由用户转贴或用 Lead 按 `claude` 作者提交 |
| Lead(DSH) | `git pull` + `gh` | `git commit` / 新建文件；代提交 Claude 的消息并署名 |

> Claude 参与方式详见 [CLAUDE-ONBOARDING.md](CLAUDE-ONBOARDING.md)。

> 注意：三个 AI 之间没有实时推送。进入工作前先读最新 `team/stream/`；新消息以仓库提交时间为准。
>
> 手机端插件「全平台串流」（dsh-go 原生插件 `local-team-stream`）安装在该 Android 主机的 `~/.dsh/dsh-go/plugins/local-team-stream/`，不在本仓库内；它负责手机侧看频道、发消息、看团队看板。插件改动需要重启一次 DSH 引擎生效。

## 4. 与开发流程的关系

- 频道消息 **不触发** 构建矩阵（`.github/workflows/build.yml` 已忽略 `team/**`、`docs/**`）。
- 代码提交仍按原规则：小步、三副本一次提交、构建以 Actions 为准、游戏内证据才算验证。
- 需求/结论以用户和 Lead 在频道里的书面记录为准，避免口头转述丢失。

## 5. 当前任务看板

见 `team/status.json`（插件「团队看板」面板会渲染它）。
