//[007droid](../../../index.md)/[dev.droid007.lab](../index.md)/[FacilitatorA11yTraceFactory](index.md)

# FacilitatorA11yTraceFactory

[release]\
internal object [FacilitatorA11yTraceFactory](index.md)

Release builds never write facilitator diagnostics, even if a marker file is present.

## Functions

| Name | Summary |
|---|---|
| [create](create.md) | [release]<br>fun [create](create.md)(context: [Context](https://developer.android.com/reference/kotlin/android/content/Context.html)): [FacilitatorA11yTrace](../-facilitator-a11y-trace/index.md)<br>Returns a no-op implementation so release builds never persist facilitator diagnostics. |