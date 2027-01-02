package dev.droid007.lab

import android.content.Context

/** Release builds never write facilitator diagnostics, even if a marker file is present. */
internal object FacilitatorA11yTraceFactory {
    /** Returns a no-op implementation so release builds never persist facilitator diagnostics. */
    fun create(context: Context): FacilitatorA11yTrace =
        object : FacilitatorA11yTrace {
            override fun record(
                screen: TraceScreen,
                event: TraceEvent,
                focus: TraceFocus?,
            ) = Unit
        }
}
