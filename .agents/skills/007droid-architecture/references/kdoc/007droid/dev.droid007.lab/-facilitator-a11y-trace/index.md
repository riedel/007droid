//[007droid](../../../index.md)/[dev.droid007.lab](../index.md)/[FacilitatorA11yTrace](index.md)

# FacilitatorA11yTrace

[release]\
internal interface [FacilitatorA11yTrace](index.md)

Allowlisted diagnostics for facilitator-led accessibility sessions.

The API intentionally accepts enums rather than UI text, item identifiers, or state objects.

## Functions

| Name | Summary |
|---|---|
| [record](record.md) | [release]<br>abstract fun [record](record.md)(screen: [TraceScreen](../-trace-screen/index.md), event: [TraceEvent](../-trace-event/index.md), focus: [TraceFocus](../-trace-focus/index.md)? = null)<br>Records one allowlisted interaction without accepting user-controlled labels or identifiers. |