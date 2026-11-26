package pl.chodan.mieszkania.shell

/** The selected tab and one never-empty back stack per tab. Every change goes through the pure functions below. */
data class TabsState(
    val selectedTab: Tab = Tab.Dashboard,
    val stacks: Map<Tab, List<ShellKey>> = Tab.entries.associateWith { listOf(it.root) },
) {
    val visibleStack: List<ShellKey> get() = stack(selectedTab)
    val visibleKey: ShellKey get() = visibleStack.last()

    fun stack(tab: Tab): List<ShellKey> = stacks.getValue(tab)
}

/** Another tab keeps its stack; re-selecting the active tab pops it to its root. Więcej is opened only via [openMoreSection]. */
fun TabsState.selectTab(tab: Tab): TabsState {
    require(Tab.More != tab) { "The Więcej tab is selected through openMoreSection" }
    return if (tab == selectedTab) withStack(tab, listOf(tab.root)) else copy(selectedTab = tab)
}

/** Selects Więcej with [section] as its root: the current section pops to root, another replaces the stack. */
fun TabsState.openMoreSection(section: ShellKey): TabsState {
    require(section in MORE_SECTIONS) { "$section is not a Więcej section" }
    return withStack(Tab.More, listOf(section)).copy(selectedTab = Tab.More)
}

/** A key already on top is not pushed again, so a double tap opens one screen (Nav3 needs unique keys on a stack). */
fun TabsState.push(key: ShellKey): TabsState = if (key == visibleKey) this else withStack(selectedTab, visibleStack + key)

/** Pops within the tab; on another tab's root goes to the Dashboard; null on the Dashboard root, where the app exits. */
fun TabsState.pop(): TabsState? = when {
    1 < visibleStack.size -> withStack(selectedTab, visibleStack.dropLast(1))
    Tab.Dashboard != selectedTab -> copy(selectedTab = Tab.Dashboard)
    else -> null
}

private fun TabsState.withStack(tab: Tab, stack: List<ShellKey>): TabsState = copy(stacks = stacks + (tab to stack))
