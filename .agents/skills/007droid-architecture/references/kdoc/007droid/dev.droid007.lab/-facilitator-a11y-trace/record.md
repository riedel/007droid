//[007droid](../../../index.md)/[dev.droid007.lab](../index.md)/[FacilitatorA11yTrace](index.md)/[record](record.md)

# record

[release]\
abstract fun [record](record.md)(screen: [TraceScreen](../-trace-screen/index.md), event: [TraceEvent](../-trace-event/index.md), focus: [TraceFocus](../-trace-focus/index.md)? = null)

Records one allowlisted interaction without accepting user-controlled labels or identifiers.

Implementations may discard the event; callers must not depend on tracing for UI behavior.