# Android Studio 代码跳转失效排查记录

## 问题概述

在 Android Studio 中开发 Kotlin Multiplatform (KMP) 项目时，**代码跳转（Go to Declaration）功能完全失效**。具体表现为：

- `Cmd + 点击` / `Cmd + B` 无反应
- 鼠标悬停在变量/方法名上时不会变成手指形状
- 显示 "No usages found in Project Files"
- 项目可以正常编译运行
- **所有项目都受影响**（包括全新创建的项目）

## 环境信息

- **操作系统**: macOS (Darwin 24.6.0)
- **IDE**: Android Studio
- **项目类型**: Kotlin Multiplatform (KMP)

## 排查过程

### 1. 确认基础 IDE 功能

**检查项**:
- 语法高亮是否正常？
- 自动补全是否有效？
- 错误检查是否工作？
- 文件/类搜索是否正常？

**结果**: `fun`, `val`, `class`, `modifier` 等关键字高亮正常，说明基础渲染功能正常，但语义分析已失效。

### 2. 检查 Gradle 同步

**现象**: Gradle Sync 能正常完成，但报了以下警告：

```
Redundant dependsOn Kotlin Source Sets found
Redundant dependsOn edges between Kotlin Source Sets found.
Please remove the following dependsOn invocations from your build scripts:
 * webMain.dependsOn(commonMain)
 * jsMain.dependsOn(webMain)
```

**结论**: 此警告与代码跳转失效无关，仅提示存在冗余的 `dependsOn` 配置。

### 3. 详细症状确认

**用户反馈**:
- 鼠标移到变量名时显示：`No usages found in Project Files`
- 点击 "Find Options" 后，右下角弹出 **IDE internal errors**

### 4. 查看错误日志

点击错误详情后，发现核心异常：

```java
java.lang.NoSuchMethodError: 'java.util.stream.Stream com.intellij.openapi.extensions.ExtensionPoint.extensions()'
    at app.cash.sqldelight.dialects.sqlite_3_18.SqliteDialect.registerTypeHolder(SqliteDialect.kt:50)
    at app.cash.sqldelight.dialects.sqlite_3_18.SqliteDialect.setup(SqliteDialect.kt:31)
    at app.cash.sqldelight.core.lang.ParserUtil.initializeDialect(ParserUtil.kt:23)
    ...
    at com.intellij.psi.stubs.StubTreeBuilder.buildStubTree(StubTreeBuilder.java:134)
    at com.intellij.util.indexing.FileBasedIndexImpl.doIndexFileContent(FileBasedIndexImpl.java:1497)
    ...
```

**关键调用链分析**:
1. 错误起源于 `app.cash.sqldelight` (SQLDelight 插件)
2. 发生在 `StubTreeBuilder.buildStubTree` —— IDE 构建代码索引的过程中
3. `NoSuchMethodError` 表明 SQLDelight 插件调用了当前 Android Studio 版本中**不存在的 API**
4. 索引构建崩溃后，所有依赖索引的功能（跳转、查找引用、重构）全部失效

## 根因分析

**根本原因**: **SQLDelight 插件版本与当前 Android Studio 版本不兼容**。

- SQLDelight 插件在初始化时尝试调用 `ExtensionPoint.extensions()` 方法
- 当前 Android Studio 版本的 IntelliJ 平台中不存在该方法签名
- 插件在索引阶段抛出 `NoSuchMethodError`，导致整个 IDE 的代码索引系统崩溃
- 由于插件是**全局安装**的，因此所有项目（包括新项目）都受到影响

## 解决方案

### 方案一：禁用/卸载 SQLDelight 插件（推荐，最快）

如果当前项目没有使用 SQLDelight：

1. 打开 `Android Studio → Settings → Plugins → Installed`
2. 搜索 **SQLDelight**
3. 点击下拉箭头，选择 **Disable**（禁用）或 **Uninstall**（卸载）
4. 重启 Android Studio
5. 等待索引重建完成，测试代码跳转是否恢复

### 方案二：升级 SQLDelight 插件

如果项目确实依赖 SQLDelight：

1. `Settings → Plugins → Installed → SQLDelight`
2. 点击 **Update**（如果有可用更新）
3. 或前往 [SQLDelight GitHub Releases](https://github.com/sqldelight/sqldelight/releases) 手动下载兼容版本

### 方案三：降级 Android Studio

如果是近期升级 Android Studio 后出现的问题，且 SQLDelight 暂无更新，可考虑回退到之前的 Android Studio 版本。

## 经验总结

1. **全局插件问题会影响所有项目**：当所有项目（包括新项目）都出现同一问题时，优先考虑 IDE 全局配置或插件冲突。
2. **基础高亮 ≠ 语义分析正常**：语法高亮仅依赖词法分析，而代码跳转依赖完整的语义索引。
3. **IDE Internal Error 是关键线索**：出现 "IDE internal errors" 时应立即查看堆栈，通常能快速定位到具体插件。
4. **NoSuchMethodError 在插件中的含义**：在 IDE 插件开发中，`NoSuchMethodError` 几乎总是意味着**插件版本与 IDE 平台版本不兼容**。
