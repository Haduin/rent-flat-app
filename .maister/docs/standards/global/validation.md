## Validation

### Server-Side Always
Validate on the server; client-side validation alone is insufficient for security and data integrity.

### Client-Side for Feedback
Use client-side validation for immediate user feedback, but duplicate checks server-side.

### Validate Early
Check inputs as early as possible and reject invalid data before processing.

### Specific Errors
Provide clear, field-specific messages that help users correct their input.

### Allowlists Over Blocklists
Define what's allowed rather than trying to block everything else.

### Type and Format Checks
Validate data types, formats, ranges, and required fields systematically.

### Input Sanitization
Sanitize user input to prevent injection attacks (SQL, XSS, command injection).

### Business Rules
Validate business logic (sufficient balance, valid dates) at the appropriate layer.

### Money Amounts in Grosze
Compare, sum and subtract PLN amounts as integer grosze (`Long`/integer = `round(x * 100)`), never as raw floating-point `Double`/`number`. This covers validation bounds (min/max amount, "remaining", "already paid"), paid/remaining sums and any equality check on money.
Binary floating point drifts: `1234.56 - 450.45 = 784.1099999999999`, so a correctly rounded "784,11" input would fail a `<= remaining` check.
On Android reuse `toGrosze`/`fromGrosze` from `android/app/src/main/kotlin/pl/chodan/mieszkania/ui/format/MoneyFormat.kt` (as `ui/form/Validators.kt` `maxAmount`/`minAmount` and `payments/PaymentForms.kt` do) instead of ad-hoc rounding. The same rule applies to the web frontend.
Display-only totals may stay floating point if formatted with proper rounding.
```kotlin
// Good
if (toGrosze(amount) > toGrosze(remaining)) error("Kwota przekracza pozostałą sumę")
// Bad: floating-point drift rejects valid input
if (amount > remaining) error("Kwota przekracza pozostałą sumę")
```

### Consistent Enforcement
Apply validation uniformly across all entry points (forms, APIs, background jobs).
