# KMP/CMP 多需求并行开发流程（git branch + git worktree）

本文总结在同一个仓库内，使用 **git 分支 + git worktree** 同时开发两个需求（两个 demo），并在完成后合并回 `main` 的完整流程。

适用场景：
- 需要并行开发多个功能/修复
- 希望每个需求有独立工作区，避免未提交改动互相污染
- 希望模拟企业常见的 feature 分支协作方式

> 术语说明：
> - **分支（branch）**：代码历史的分叉（最终合并的是分支）。
> - **工作树（worktree）**：同一仓库的另一个检出目录（用于隔离工作区）。

---

## 0. 前置检查（在主项目目录执行）

进入仓库主目录（即当前项目根目录）：

```bash
git status --short
git branch --show-current
git worktree list
```

建议：开始前让 `main` 工作区干净（不要带未提交改动），避免后续难以判断改动属于哪个需求。

---

## 1. 创建两个 feature 分支

以两个 demo 为例：
- demo A：Ktor networking
- demo B：Coroutines messaging

从 `main` 创建分支：

```bash
git checkout main

# demo A
git checkout -b feature/ktor-networking

# 回到 main 再建 demo B
git checkout main
git checkout -b feature/coroutines-messaging

# 回到 main 保持主工作区用于合并
git checkout main
```

> 注意：如果你们有远程仓库并要求“先拉最新 main”，且 main 已设置 upstream，可以：
> 
> ```bash
> git checkout main
> git pull --ff-only
> ```

---

## 2. 为每个分支创建独立 worktree 目录

推荐把 worktree 放到项目的 `.claude/worktrees/` 下（也可以换成你喜欢的路径）。

```bash
# 为 demo A 创建 worktree（目录名可自定义）
git worktree add .claude/worktrees/ktor-networking feature/ktor-networking

# 为 demo B 创建 worktree
git worktree add .claude/worktrees/coroutines-messaging feature/coroutines-messaging

# 验证 worktree 列表
git worktree list
```

此时目录结构大致如下：

- `<repo-root>/`（主工作区，保持在 main）
- `<repo-root>/.claude/worktrees/ktor-networking/`（feature/ktor-networking）
- `<repo-root>/.claude/worktrees/coroutines-messaging/`（feature/coroutines-messaging）

---

## 3. 在 worktree 中启动 Claude/开发（两个 agent 并行）

### 方式 1：两个终端（推荐）

终端 A（Ktor demo）：
```bash
cd .claude/worktrees/ktor-networking
claude
```

终端 B（Coroutines demo）：
```bash
cd .claude/worktrees/coroutines-messaging
claude
```

Claude 会以“当前目录”为项目根来工作，因此两个会话不会互相改到同一个工作区。

### 验证当前 worktree 的分支是否正确
在各自 worktree 里执行：

```bash
git branch --show-current
git status --short
```

---

## 4. 开发与提交（在各自 worktree 内完成）

在各自 worktree 内独立开发、测试、提交：

```bash
# 查看改动
git status --short

# 暂存（建议精确 add 文件）
git add path/to/file1 path/to/file2

# 提交
git commit -m "feat: <your demo description>"
```

建议：
- 每个 demo 保持“最小可运行”
- 提交粒度不要太大（便于冲突处理与回滚）

---

## 5. 合并回 main（在主项目目录执行）

合并发生在“主工作区”（repo root）更直观：

```bash
cd <repo-root>
git checkout main
```

如果有远程并且 main 有 upstream：
```bash
git pull --ff-only
```

### 合并顺序
- 如果两个 demo 互不依赖：哪个先合都可以
- 如果 demo A 依赖 demo B：先合 B 再合 A

### 合并命令（merge commit 模式，便于保留分支痕迹）

```bash
# 先合 coroutines demo
git merge --no-ff feature/coroutines-messaging

# 再合 ktor demo
git merge --no-ff feature/ktor-networking
```

遇到冲突：
1) 手动解决冲突文件
2) `git add <resolved-files>`
3) `git commit`

合并后建议快速检查：

```bash
git status --short
git log --oneline -10
```

如果需要推送远程：
```bash
git push origin main
```

---

## 6. 收尾：清理 worktree 与 feature 分支（可选）

确认两个 demo 都已合并进 main 且不再需要继续开发后：

```bash
# 删除 worktree 目录（会解除关联，不会影响 main）
git worktree remove .claude/worktrees/ktor-networking
git worktree remove .claude/worktrees/coroutines-messaging

# 删除本地分支（如果已经合并）
git branch -d feature/ktor-networking
git branch -d feature/coroutines-messaging

# 最终确认
git worktree list
git branch --list
```

---

## 常见问题

### Q1：worktree 和分支到底合并哪个？
合并的是 **分支**。worktree 只是分支对应的“另一个目录”。

### Q2：为什么要保留主目录在 main？
主目录作为“集成工作区”，用来：
- 合并两个 feature 分支
- 解决冲突
- 跑最终联调/检查

### Q3：如果 main 没有 upstream，`git pull` 报错怎么办？
这说明当前 `main` 没绑定远程跟踪分支。
- 如果你不需要拉远程：可以直接跳过 `git pull`
- 如果需要：你需要指定 remote/branch，例如：
  ```bash
  git pull origin main
  ```

