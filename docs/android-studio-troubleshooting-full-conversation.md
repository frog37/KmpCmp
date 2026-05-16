# Android Studio 代码跳转失效 — 完整排查对话记录

**日期**: 2026/05/15  
**项目**: Kotlin Multiplatform (KMP)  
**环境**: macOS (Darwin 24.6.0), Android Studio  
**分支**: feature/coroutines-messaging

---

## 第一轮：问题描述与初步定位

### 用户提问

> 我用 Android Studio 使用一个 Kotlin 实现的 KMP 项目，现在我的代码跳转功能失效了，请问有可能是什么原因？
>
> 现在有这些特征：
> 1. 所有项目都会失效，就算是新创建了一个全新的项目也会失效
> 2. 项目可以正常运行
> 3. 我的电脑是 Mac 电脑
>
> 你可以一步一步询问我具体情况来排查这个问题

### 助手回复

代码跳转失效通常是 IDE 索引或缓存的问题。由于所有项目（包括全新项目）都受影响，这很可能是 Android Studio 本身的全局配置或缓存损坏。

**第一步：确认基础功能状态**

请检查以下几点：

1. **代码高亮是否正常？** Kotlin 代码是否有语法着色，关键字（如 `fun`, `val`, `class`）是否显示为蓝色/紫色？
2. **自动补全（Auto Completion）是否有效？** 输入一个类名的一部分然后按 `Ctrl+Space`，是否有提示？
3. **错误检查是否工作？** 故意写一行错误代码（比如调用不存在的方法），是否有红色波浪线提示？
4. **文件搜索（Double Shift）和类搜索（Cmd+O）是否正常？**

请告诉我这四个功能的状态。

---

## 第二轮：基础功能检查结果

### 用户回复

> 1、fun、val、class、modifier 是高亮，这说明什么？

### 助手回复

这说明 Android Studio 的**基础渲染功能**是正常的，但**语义分析**（理解你的代码里每个符号指向哪里）可能已经挂了。

我们继续排查。请回答下面这几个问题：

**第二步：检查索引和报错**

1. **Gradle 同步是否能正常完成？** 打开项目后，Gradle sync 是成功还是有报错？
2. **右下角有没有一直在转的进度条？** 比如 "Indexing..." 或 "Loading components..." 一直在转？
3. **Event Log（右下角铃铛图标）或 Build 窗口里有没有红色报错？** 如果有，能否复制几条关键错误信息？
4. **这个问题是突然出现的，还是你更新/安装/卸载了什么之后出现的？** 比如更新了 Android Studio、更新了 Kotlin 插件、安装了新插件等。

---

## 第三轮：Gradle 同步与警告分析

### 用户回复

> 1、同步能正常完成，sync 后报了下面这个异常。
>
> ```
> Redundant dependsOn Kotlin Source Sets found
> Redundant dependsOn edges between Kotlin Source Sets found.
> Please remove the following dependsOn invocations from your build scripts:
>  * webMain.dependsOn(commonMain)
>  * jsMain.dependsOn(webMain)
> Solution: Please remove the redundant dependsOn invocations from your build scripts.
> They are already added from Kotlin Target Hierarchy template https://kotl.in/hierarchy-template
> ```
>
> 这说明了什么？

### 助手回复

这个警告**不会导致**代码跳转失效，它只是提醒你有冗余的 `dependsOn` 配置，清理掉就行。

既然所有项目都受影响、语法高亮正常、Gradle 能同步、项目能运行，问题大概率出在 **Android Studio 的索引缓存** 或 **Kotlin 插件**上。

**第三步：关键诊断**

请检查这几个点：

1. **Go to Declaration（Cmd+B 或 Cmd+点击）完全没反应，还是跳转到了错误的地方？** 比如跳转到反编译的 class 文件，或者提示 "Cannot find declaration to go to"？
2. **Invalidate Caches 试过吗？**
   - 菜单栏 `File → Invalidate Caches / Restart...`
   - 勾选 **Invalidate and Restart**
   - 这个操作非常常见，如果你还没试过，**现在试一次**，重启后看是否恢复。
3. **Android Studio 是什么版本？** 比如 `Android Studio Ladybug | 2024.2.1` 这种。可以在 `Android Studio → About Android Studio` 里看到。
4. **这个问题是今天突然出现的吗？** 昨天还是正常的吗？有没有升级过 Android Studio、Kotlin 插件、或者 macOS 系统？

---

## 第四轮：详细症状确认

### 用户回复

> 1、完全没反应，甚至鼠标遇到方法名的地方的时候也不会变成手指的形状，也没有任何提示。这说明什么？

### 助手回复

这说明 IDE 的**代码洞察（Code Insight）**功能被关闭了，而基础的文本高亮还在工作。

最常见的原因就是 **省电模式（Power Save Mode）** 被开启了，或者 **Kotlin 插件**出了问题。

**第四步：检查这几个设置**

**1. 检查省电模式（最可能的原因）**
- 菜单栏点击 `File`，看看 **`Power Save Mode`** 前面是否有个 **✓**
- 如果有，点击它取消勾选，然后等待几秒，看跳转是否恢复。

**2. 检查 Kotlin 插件状态**
- `Android Studio → Settings → Plugins → Installed`
- 搜索 **Kotlin**，看看它是否是：
  - **灰色的（Disabled）**？如果是，点击启用并重启。
  - **标红的（Needs Restart/Error）**？如果是，说明插件损坏了。

**3. 右下角状态栏**
- 看看是否有 **`Indexing...`** 一直在转？如果有，等它完成。

请先检查第1点（Power Save Mode），这是最有可能的。告诉我结果。

---

## 第五轮：关键日志出现

### 用户回复

> 刚刚说的不够准确，鼠标移到变量名的时候是报了 [Image #4] No usages found in Project Files 的错误的，然后点击 find options 的时候右下角又冒出来 idea internal errors 的错误。
>
> 点开 error 之后出现了下面的日志：

```java
java.lang.NoSuchMethodError: 'java.util.stream.Stream com.intellij.openapi.extensions.ExtensionPoint.extensions()'
    at app.cash.sqldelight.dialects.sqlite_3_18.SqliteDialect.registerTypeHolder(SqliteDialect.kt:50)
    at app.cash.sqldelight.dialects.sqlite_3_18.SqliteDialect.setup(SqliteDialect.kt:31)
    at app.cash.sqldelight.core.lang.ParserUtil.initializeDialect(ParserUtil.kt:23)
    at app.cash.sqldelight.core.lang.SqlDelightParserDefinition.createParser(SqlDelightParserDefinition.kt:51)
    at app.cash.sqldelight.core.lang.SqlDelightParserDefinition.createParser(SqlDelightParserDefinition.kt:28)
    at com.intellij.psi.tree.ILightStubFileElementType.parseContentsLight(ILightStubFileElementType.java:41)
    at com.intellij.psi.stubs.LightLanguageStubDefinitionAdapter.parseContentsLight(CoreStubElementRegistryServiceImpl.kt:144)
    at com.intellij.psi.impl.source.tree.FileElement.getLighterAST(FileElement.java:51)
    at com.intellij.util.indexing.FileContentImpl.getLighterAST(FileContentImpl.java:59)
    at com.intellij.psi.stubs.StubTreeBuilder.lambda$buildStubTree$3(StubTreeBuilder.java:143)
    at com.intellij.psi.impl.PsiManagerImpl.runInBatchFilesMode(PsiManagerImpl.java:571)
    at com.intellij.psi.stubs.StubTreeBuilder.buildStubTree(StubTreeBuilder.java:134)
    at com.intellij.psi.stubs.StubUpdatingIndex$2.computeValue(StubUpdatingIndex.java:209)
    at com.intellij.psi.stubs.StubUpdatingIndex$2.computeValue(StubUpdatingIndex.java:187)
    at com.intellij.psi.stubs.StubUpdatingIndex$2.computeValue(StubUpdatingIndex.java:156)
    at com.intellij.util.indexing.SingleEntryIndexer.map(SingleEntryIndexer.java:29)
    at com.intellij.util.indexing.SingleEntryIndexer.map(SingleEntryIndexer.java:19)
    at com.intellij.util.indexing.impl.MapReduceIndex.mapByIndexer(MapReduceIndex.java:363)
    at com.intellij.util.indexing.impl.MapReduceIndex.mapInput(MapReduceIndex.java:354)
    at com.intellij.util.indexing.impl.MapReduceIndex.mapInputAndPrepareUpdate(MapReduceIndex.java:279)
    at com.intellij.psi.stubs.StubUpdatingIndexStorage.mapInputAndPrepareUpdate(StubUpdatingIndexStorage.java:62)
    at com.intellij.psi.stubs.StubUpdatingIndexStorage.mapInputAndPrepareUpdate(StubUpdatingIndexStorage.java:21)
    at com.intellij.util.indexing.FileBasedIndexImpl.createSingleIndexValueApplier(FileBasedIndexImpl.java:1674)
    at com.intellij.util.indexing.FileBasedIndexImpl.lambda$doIndexFileContent$21(FileBasedIndexImpl.java:1544)
    at com.intellij.openapi.fileTypes.impl.FileTypeManagerImpl.lambda$freezeFileTypeTemporarilyWithProvidedValueIn$15(FileTypeManagerImpl.java:775)
    at com.intellij.openapi.fileTypes.impl.FileTypeManagerImpl.cacheFileTypesInside(FileTypeManagerImpl.java:846)
    at com.intellij.openapi.fileTypes.impl.FileTypeManagerImpl.freezeFileTypeTemporarilyWithProvidedValueIn(FileTypeManagerImpl.java:771)
    at com.intellij.util.indexing.FileBasedIndexImpl.doIndexFileContent(FileBasedIndexImpl.java:1497)
    at com.intellij.util.indexing.FileBasedIndexImpl.indexFileContent(FileBasedIndexImpl.java:1472)
    at com.intellij.util.indexing.FileBasedIndexImpl.processRefreshedFile(FileBasedIndexImpl.java:1412)
    at com.intellij.util.indexing.FileBasedIndexImpl$VirtualFileUpdateTask.doProcess(FileBasedIndexImpl.java:1798)
    at com.intellij.util.indexing.FileBasedIndexImpl$VirtualFileUpdateTask.doProcess(FileBasedIndexImpl.java:1792)
    at com.intellij.util.indexing.UpdateTask.process(UpdateTask.java:65)
    at com.intellij.util.indexing.UpdateTask.processAll(UpdateTask.java:34)
    at com.intellij.util.indexing.FileBasedIndexImpl.forceUpdate(FileBasedIndexImpl.java:1818)
    at com.intellij.util.indexing.FileBasedIndexImpl.ensureUpToDate(FileBasedIndexImpl.java:878)
    at com.intellij.util.indexing.FileBasedIndexEx.ensureUpToDate(FileBasedIndexEx.java:537)
    at com.intellij.util.indexing.FileBasedIndexEx.getIndexModificationStamp(FileBasedIndexEx.java:325)
    at com.android.tools.idea.databinding.index.BindingXmlIndexModificationTracker.getModificationCount(BindingXmlIndex.kt:438)
    at com.android.tools.idea.databinding.project.ProjectLayoutResourcesModificationTracker.getModificationCount(ProjectLayoutResourcesModificationTracker.kt:46)
    at com.intellij.util.CachedValueBase.getTimeStamp(CachedValueBase.java:155)
    at com.intellij.psi.impl.PsiCachedValue.getTimeStamp(PsiCachedValue.java:106)
    at com.intellij.util.CachedValueBase.computeData(CachedValueBase.java:47)
    at com.intellij.util.CachedValueBase.lambda$getValueWithLock$4(CachedValueBase.java:299)
    at com.intellij.openapi.util.RecursionManager$1.computePreventingRecursion(RecursionManager.java:113)
    at com.intellij.openapi.util.RecursionGuard.doPreventingRecursion(RecursionGuard.java:28)
    at com.intellij.openapi.util.RecursionManager.doPreventingRecursion(RecursionManager.java:68)
    at com.intellij.util.CachedValueBase.getValueWithLock(CachedValueBase.java:300)
    at com.intellij.psi.impl.AbstractPsiCachedValue.getValue(PsiCachedValueImpl.kt:15)
    at com.android.tools.idea.databinding.finders.BindingClassFinder._init_$lambda$1(BindingClassFinder.kt:66)
    at com.intellij.psi.impl.AbstractPsiCachedValue.doCompute(PsiCachedValueImpl.kt:21)
    at com.intellij.util.CachedValueBase.lambda$getValueWithLock$3(CachedValueBase.java:299)
    at com.intellij.util.CachedValueBase.computeData(CachedValueBase.java:37)
    at com.intellij.util.CachedValueBase.lambda$getValueWithLock$4(CachedValueBase.java:299)
    at com.intellij.openapi.util.RecursionManager$1.computePreventingRecursion(RecursionManager.java:113)
    at com.intellij.openapi.util.RecursionGuard.doPreventingRecursion(RecursionGuard.java:28)
    at com.intellij.openapi.util.RecursionManager.doPreventingRecursion(RecursionManager.java:68)
    at com.intellij.util.CachedValueBase.getValueWithLock(CachedValueBase.java:300)
    at com.intellij.psi.impl.AbstractPsiCachedValue.getValue(PsiCachedValueImpl.kt:15)
    at com.android.tools.idea.databinding.finders.BindingClassFinder.findClass(BindingClassFinder.kt:82)
    at com.intellij.psi.impl.JavaPsiFacadeImpl.doFindClass(JavaPsiFacadeImpl.java:110)
    at com.intellij.psi.impl.JavaPsiFacadeImpl.findClass(JavaPsiFacadeImpl.java:88)
    at com.android.tools.idea.lang.androidSql.room.RoomDependencyChecker.calculateIsRoomPresent(RoomDependencyChecker.kt:45)
    at com.android.tools.idea.lang.androidSql.room.RoomDependencyChecker.isRoomPresent$lambda$0(RoomDependencyChecker.kt:36)
    at com.intellij.psi.impl.AbstractPsiCachedValue.doCompute(PsiCachedValueImpl.kt:21)
    at com.intellij.util.CachedValueBase.lambda$getValueWithLock$3(CachedValueBase.java:299)
    at com.intellij.util.CachedValueBase.computeData(CachedValueBase.java:37)
    at com.intellij.util.CachedValueBase.lambda$getValueWithLock$4(CachedValueBase.java:299)
    at com.intellij.openapi.util.RecursionManager$1.computePreventingRecursion(RecursionManager.java:113)
    at com.intellij.openapi.util.RecursionGuard.doPreventingRecursion(RecursionGuard.java:28)
    at com.intellij.openapi.util.RecursionManager.doPreventingRecursion(RecursionManager.java:68)
    at com.intellij.util.CachedValueBase.getValueWithLock(CachedValueBase.java:300)
    at com.intellij.psi.impl.AbstractPsiCachedValue.getValue(PsiCachedValueImpl.kt:15)
    at com.intellij.util.CachedValuesManagerImpl.getCachedValue(CachedValuesManagerImpl.java:83)
    at com.intellij.psi.util.CachedValuesManager.getCachedValue(CachedValuesManager.java:126)
    at com.android.tools.idea.lang.androidSql.room.RoomDependencyChecker.isRoomPresent(RoomDependencyChecker.kt:35)
    at com.android.tools.idea.lang.androidSql.room.RoomUseScopeEnlarger.getAdditionalUseScope(RoomUseScopeEnlarger.kt:37)
    at com.intellij.psi.impl.search.PsiSearchHelperImpl.getUseScope(PsiSearchHelperImpl.java:101)
    at com.intellij.psi.impl.search.PsiSearchHelperImpl.getUseScope(PsiSearchHelperImpl.java:85)
    at com.intellij.find.findUsages.CommonFindUsagesDialog.lambda$isInFileOnly$0(CommonFindUsagesDialog.java:57)
    at com.intellij.openapi.application.impl.AppImplKt$rethrowCheckedExceptions$2.invoke(appImpl.kt:126)
    at com.intellij.platform.locking.impl.NestedLocksThreadingSupport.runReadAction(NestedLocksThreadingSupport.kt:855)
    at com.intellij.openapi.application.impl.ApplicationImpl.runReadAction(ApplicationImpl.java:1069)
    at com.intellij.openapi.application.ReadAction.compute(ReadAction.java:66)
    at com.intellij.find.findUsages.CommonFindUsagesDialog.isInFileOnly(CommonFindUsagesDialog.java:55)
    at com.intellij.find.findUsages.AbstractFindUsagesDialog.createSearchScopePanel(AbstractFindUsagesDialog.java:282)
    at com.intellij.find.findUsages.AbstractFindUsagesDialog.createAllOptionsPanel(AbstractFindUsagesDialog.java:243)
    at com.intellij.find.findUsages.AbstractFindUsagesDialog.createCenterPanel(AbstractFindUsagesDialog.java:116)
    at com.intellij.openapi.ui.DialogWrapper.init(DialogWrapper.java:1395)
    at com.intellij.find.findUsages.AbstractFindUsagesDialog.init(AbstractFindUsagesDialog.java:145)
    at com.intellij.find.findUsages.JavaFindUsagesDialog.init(JavaFindUsagesDialog.java:38)
    at com.intellij.find.findUsages.CommonFindUsagesDialog.<init>(CommonFindUsagesDialog.java:44)
    at com.intellij.find.findUsages.JavaFindUsagesDialog.<init>(JavaFindUsagesDialog.java:32)
    at org.jetbrains.kotlin.idea.base.searching.usages.dialogs.KotlinFindPropertyUsagesDialog.<init>(KotlinFindPropertyUsagesDialog.java:37)
    at org.jetbrains.kotlin.idea.base.searching.usages.handlers.KotlinFindMemberUsagesHandler$Property.getFindUsagesDialog(KotlinFindMemberUsagesHandler.kt:193)
    at com.intellij.find.actions.ShowUsagesAction.showDialog(ShowUsagesAction.java:886)
    at com.intellij.find.actions.ShowUsagesAction$2.showDialog(ShowUsagesAction.java:426)
    at com.intellij.find.actions.ShowUsagesAction.showDialogAndRestart(ShowUsagesAction.java:1734)
    at com.intellij.find.actions.ShowUsagesAction$12.hyperlinkActivated(ShowUsagesAction.java:1566)
    at com.intellij.ui.HyperlinkAdapter.hyperlinkUpdate(HyperlinkAdapter.java:14)
    at java.desktop/javax.swing.JEditorPane.fireHyperlinkUpdate(Unknown Source)
    at java.desktop/javax.swing.text.html.HTMLEditorKit$LinkController.activateLink(Unknown Source)
    at java.desktop/javax.swing.text.html.HTMLEditorKit$LinkController.mouseClicked(Unknown Source)
    at java.desktop/java.awt.AWTEventMulticaster.mouseClicked(Unknown Source)
    at java.desktop/java.awt.Component.processMouseEvent(Unknown Source)
    at java.desktop/javax.swing.JComponent.processMouseEvent(Unknown Source)
    at java.desktop/java.awt.Component.processEvent(Unknown Source)
    at java.desktop/java.awt.Container.processEvent(Unknown Source)
    at java.desktop/java.awt.Component.dispatchEventImpl(Unknown Source)
    at java.desktop/java.awt.Container.dispatchEventImpl(Unknown Source)
    at java.desktop/java.awt.Component.dispatchEvent(Unknown Source)
    at java.desktop/java.awt.LightweightDispatcher.retargetMouseEvent(Unknown Source)
    at java.desktop/java.awt.LightweightDispatcher.processMouseEvent(Unknown Source)
    at java.desktop/java.awt.LightweightDispatcher.dispatchEvent(Unknown Source)
    at java.desktop/java.awt.Container.dispatchEventImpl(Unknown Source)
    at java.desktop/java.awt.Window.dispatchEventImpl(Unknown Source)
    at java.desktop/java.awt.Component.dispatchEvent(Unknown Source)
    at java.desktop/java.awt.EventQueue.dispatchEventImpl(Unknown Source)
    at java.desktop/java.awt.EventQueue$4.run(Unknown Source)
    at java.desktop/java.awt.EventQueue$4.run(Unknown Source)
    at java.base/java.security.AccessController.doPrivileged(Unknown Source)
    at java.base/java.security.ProtectionDomain$JavaSecurityAccessImpl.doIntersectionPrivilege(Unknown Source)
    at java.base/java.security.ProtectionDomain$JavaSecurityAccessImpl.doIntersectionPrivilege(Unknown Source)
    at java.desktop/java.awt.EventQueue$5.run(Unknown Source)
    at java.desktop/java.awt.EventQueue$5.run(Unknown Source)
    at java.base/java.security.AccessController.doPrivileged(Unknown Source)
    at java.base/java.security.ProtectionDomain$JavaSecurityAccessImpl.doIntersectionPrivilege(Unknown Source)
    at java.desktop/java.awt.EventQueue.dispatchEvent(Unknown Source)
    at com.intellij.ide.IdeEventQueue.defaultDispatchEvent(IdeEventQueue.kt:664)
    at com.intellij.ide.IdeEventQueue.dispatchMouseEvent(IdeEventQueue.kt:570)
    at com.intellij.ide.IdeEventQueue._dispatchEvent$lambda$2(IdeEventQueue.kt:508)
    at com.intellij.platform.locking.impl.NestedLocksThreadingSupport.doRunWriteIntentReadAction(NestedLocksThreadingSupport.kt:736)
    at com.intellij.platform.locking.impl.NestedLocksThreadingSupport.runPreventiveWriteIntentReadAction(NestedLocksThreadingSupport.kt:710)
    at com.intellij.ide.IdeEventQueue._dispatchEvent(IdeEventQueue.kt:508)
    at com.intellij.ide.IdeEventQueue.dispatchEvent$lambda$0$0$0$0(IdeEventQueue.kt:337)
    at com.intellij.openapi.progress.impl.CoreProgressManager.computePrioritized(CoreProgressManager.java:901)
    at com.intellij.ide.IdeEventQueue.dispatchEvent$lambda$0$0$0(IdeEventQueue.kt:336)
    at com.intellij.ide.IdeEventQueueKt.performActivity$lambda$1(IdeEventQueue.kt:1065)
    at com.intellij.openapi.application.TransactionGuardImpl.performActivity(TransactionGuardImpl.java:117)
    at com.intellij.ide.IdeEventQueueKt.performActivity(IdeEventQueue.kt:1065)
    at com.intellij.ide.IdeEventQueue.dispatchEvent$lambda$0(IdeEventQueue.kt:331)
    at com.intellij.ide.IdeEventQueue.dispatchEvent(IdeEventQueue.kt:371)
    at java.desktop/java.awt.EventDispatchThread.pumpOneEventForFilters(Unknown Source)
    at java.desktop/java.awt.EventDispatchThread.pumpEventsForFilter(Unknown Source)
    at java.desktop/java.awt.EventDispatchThread.pumpEventsForHierarchy(Unknown Source)
    at java.desktop/java.awt.EventDispatchThread.pumpEvents(Unknown Source)
    at java.desktop/java.awt.EventDispatchThread.pumpEvents(Unknown Source)
    at java.desktop/java.awt.EventDispatchThread.run(Unknown Source)
```

**附截图信息**:
- 图片显示代码编辑器中变量上方弹出提示框：`No usages found in Project Files`
- 提示框中有 `Press ⌥⌘F7 again to search in 'Project and Frameworks'`
- 以及蓝色链接 `Find Options... (⌥⇧⌘F7)`
- 右下角弹出红色通知：`IDE error occurred` — `See details and submit report`

---

## 第六轮：根因定位与解决方案

### 助手回复

找到原因了！这是一个 **SQLDelight 插件版本不兼容** 导致的 IDE 索引崩溃问题。

#### 根因分析

错误日志的核心是：
```
java.lang.NoSuchMethodError: 'java.util.stream.Stream com.intellij.openapi.extensions.ExtensionPoint.extensions()'
    at app.cash.sqldelight.dialects.sqlite_3_18.SqliteDialect.registerTypeHolder(...)
```

这说明你安装的 **SQLDelight 插件** 调用了当前 Android Studio 版本里**不存在**的 API。这个错误发生在 IDE 构建代码索引（Index/Stub）的过程中，索引一崩溃，所有依赖它的功能（**代码跳转、Find Usages、自动补全、重构**）就全部失效了。

为什么新项目也受影响？因为插件是**全局安装**的，跟项目无关。

#### 解决方案（按优先级）

**方案 1：禁用/卸载 SQLDelight 插件（最快）**
如果你当前项目没有使用 SQLDelight：
1. `Android Studio → Settings → Plugins → Installed`
2. 搜索 **SQLDelight**，点击右侧下拉箭头，选择 **Disable**（禁用）或 **Uninstall**（卸载）
3. 重启 Android Studio
4. 等待索引重建完成（右下角可能有进度条），然后测试 Cmd+点击 是否恢复

**方案 2：升级 SQLDelight 插件**
如果你确实需要 SQLDelight：
1. `Settings → Plugins → Installed → SQLDelight`
2. 点击 **Update**（如果有更新的话）
3. 或者去 SQLDelight GitHub Releases 查找兼容你 Android Studio 版本的插件版本

**方案 3：降级 Android Studio / 升级 IDE**
如果 SQLDelight 没有更新，而你是最近升级了 Android Studio 才出现这个问题的，可以考虑回退到之前的 Android Studio 版本。

#### 建议操作

请先执行 **方案 1（禁用 SQLDelight 插件）**，重启后验证代码跳转是否恢复。这是最直接的验证方式。

---

## 第七轮：文档输出请求

### 用户请求

> 请把我们这次的对话总结成一个 md 文档。

### 助手操作

已生成总结文档 `troubleshooting-android-studio-navigation.md`，包含排查过程、根因分析（SQLDelight 插件版本不兼容导致索引崩溃）以及三种解决方案。

---

## 第八轮：完整对话输出请求

### 用户请求

> 请把我们的对话完整地输出成一个 md 文档。

### 助手操作

生成本文档（`android-studio-troubleshooting-full-conversation.md`），完整还原从问题描述到根因定位的全部问答过程。

---

## 最终结论

| 项目 | 内容 |
|------|------|
| **根因** | SQLDelight 插件与当前 Android Studio 版本不兼容 |
| **触发点** | 插件在索引阶段调用 `ExtensionPoint.extensions()` 方法，该方法在当前 IDE 平台中不存在 |
| **影响范围** | 所有项目（全局插件问题） |
| **失效功能** | Go to Declaration、Find Usages、自动补全、重构等依赖索引的功能 |
| **正常功能** | 语法高亮、Gradle 同步、项目编译运行 |
| **推荐修复** | 禁用/卸载 SQLDelight 插件，或升级至兼容版本 |

## 关键经验

1. **全局插件问题会影响所有项目**：当所有项目（包括新项目）都出现同一问题时，优先考虑 IDE 全局配置或插件冲突。
2. **基础高亮 ≠ 语义分析正常**：语法高亮仅依赖词法分析，而代码跳转依赖完整的语义索引。
3. **IDE Internal Error 是关键线索**：出现 "IDE internal errors" 时应立即查看堆栈，通常能快速定位到具体插件。
4. **`NoSuchMethodError` 在插件中的含义**：在 IDE 插件开发中，`NoSuchMethodError` 几乎总是意味着**插件版本与 IDE 平台版本不兼容**。
