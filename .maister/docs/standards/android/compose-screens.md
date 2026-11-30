## Compose Screens

Applies to the Jetpack Compose UI of the Android client in `android/app/src/main/kotlin/pl/chodan/mieszkania/`.
Reference screens: `login/LoginScreen.kt` (`LoginScreen` / `LoginForm`) and `expenses/ExpensesScreen.kt`
(`ExpensesScreen` / `ExpensesContent`).

### Screen / Content Split

Every data screen is two composables. `XxxScreen(viewModel, …)` does the wiring only: collects the ViewModel's
StateFlows (`collectAsStateWithLifecycle`) and event flows, runs `LifecycleResumeEffect`, `CollectUserMessages` and
navigation events, and shows the form dialogs. The stateless `XxxContent(state, callbacks…, modifier: Modifier =
Modifier)` only renders immutable state and invokes callbacks, so it can be called with sample state and no Hilt.

```kotlin
@Composable
fun ExpensesScreen(viewModel: ExpensesViewModel, month: YearMonth) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel, month) { viewModel.onVisible(month); onPauseOrDispose {} }
    CollectUserMessages(viewModel.messages)
    ExpensesContent(state = state, month = month, actions = ExpensesActions(onRefresh = viewModel::refresh, …))
}
```

### No ViewModel Below the Screen

Only the `XxxScreen` composable receives a ViewModel. Forms, sections, headers and field groups take state plus
typed callbacks (form field groups also take an `onFieldBlur(field)` callback), never a ViewModel, so each piece
stays previewable and reusable.

```kotlin
// Good
@Composable
private fun LoginForm(state: LoginUiState, onUsernameChange: (String) -> Unit, onSubmit: () -> Unit)

// Bad
@Composable
private fun LoginForm(viewModel: LoginViewModel)
```

### Callback Grouping

Up to 6 callbacks are passed as plain parameters. With more than 6, group them in a public
`data class XxxActions` of lambdas and build it in the screen from bound function references
(`ExpensesActions(onRefresh = viewModel::refresh, …)`). Bound references to the same ViewModel compare equal across
recompositions, so the data class compares equal too and the content stays skippable.

```kotlin
data class ExpensesActions(
    val onRefresh: () -> Unit,
    val onRetry: () -> Unit,
    val onAdd: () -> Unit,
    val onEdit: (ExpenseItem) -> Unit,
    val onDelete: (ExpenseItem) -> Unit,
    // …
)
```

### Modifier Parameter

Reusable composables accept `modifier: Modifier = Modifier` and apply it first, on a single root element; internal modifiers are chained after it, never applied to several children.

```kotlin
@Composable
fun ExpensesContent(state: LoadState<List<ExpenseItem>>, actions: ExpensesActions, modifier: Modifier = Modifier) {
    RefreshableList(state = state, onRefresh = actions.onRefresh, modifier = modifier, …)
}
```
