package dev.droid007.lab

import android.content.Context

/** Release builds never write facilitator diagnostics, even if a marker file is present. */
internal object FacilitatorA11yTraceFactory {
    fun create(context: Context): FacilitatorA11yTrace =
        object : FacilitatorA11yTrace {
            override fun record(
                screen: TraceScreen,
                event: TraceEvent,
                focus: TraceFocus?,
            ) = Unit
        }
}
