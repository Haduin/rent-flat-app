## Android Error Handling

Applies to the Android client in `android/app/src/main/kotlin/pl/chodan/mieszkania/`. The result type lives in
`network/ApiResult.kt`; the shared failure handling in `ui/state/FailureText.kt`, `ui/state/ScreenLoader.kt`,
`ui/state/ActionReporter.kt` and `ui/form/FormSubmitController.kt`.

### Exhaustive ApiResult Classification

Classify an `ApiResult` with `when (result)` that names every case: `is ApiResult.Success`, `ApiResult.SessionExpired`
and `is ApiResult.Failure` (the sealed interface over `NetworkError` and `ServerError`). Never add a catch-all `else`:
without it, a new `ApiResult` case is a compile error at every call site, and each branch keeps its smart cast.
Guards are allowed when one failure needs different handling (`is ApiResult.Failure if silent -> …` followed by
`is ApiResult.Failure -> …`); guard conditions in `when` need Kotlin 2.2 or newer (the project uses 2.4.21).
See `ScreenLoader.load` and `ActionReporter.report`.

```kotlin
// Good
when (result) {
    is ApiResult.Success -> mutableState.value = contentState(result.data)
    ApiResult.SessionExpired -> onSessionExpired()
    is ApiResult.Failure if silent -> mutableMessages.send(failureMessage(summary, result))
    is ApiResult.Failure -> mutableState.value = LoadState.Error(errorKind(result))
}

// Bad: a new case compiles silently and the failure branch loses its type
when (result) {
    is ApiResult.Success -> show(result.data)
    else -> showError()
}
```

### Failure Helpers Take ApiResult.Failure

Helpers that only make sense for a failure take `ApiResult.Failure`, not any `ApiResult`: `failureDetail`,
`failureMessage`, `submitFailure`, `ScreenLoader.errorKind`, `SubmittableForm.failed` and the failure mappers passed
to `ActionReporter.report`. Inside them, `when (failure)` covers only `ServerError` and `NetworkError`, so no
impossible branch is needed. An expired session is not a failure: the caller always handles it explicitly
(`ApiResult.SessionExpired -> authRepository.expireSession()`, or the `onSessionExpired` passed to `ScreenLoader`,
`FormSubmitController` and `ActionReporter`), never through a null or `else` fallback.

```kotlin
fun failureDetail(failure: ApiResult.Failure): UiText = when (failure) {
    is ApiResult.ServerError -> failure.message?.let(UiText::Raw) ?: UiText.Resource(R.string.common_unexpected_error)
    ApiResult.NetworkError -> UiText.Resource(R.string.network_error)
}

when (val result = loadNonResidents()) {
    is ApiResult.Success -> formController.update { it.withTenants(result.data) }
    ApiResult.SessionExpired -> authRepository.expireSession()
    is ApiResult.Failure -> Unit
}
```
