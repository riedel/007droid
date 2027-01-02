package dev.droid007.lab

/**
 * Allowlisted diagnostics for facilitator-led accessibility sessions.
 *
 * The API intentionally accepts enums rather than UI text, item identifiers, or state objects.
 */
internal interface FacilitatorA11yTrace {
    /**
     * Records one allowlisted interaction without accepting user-controlled labels or identifiers.
     *
     * Implementations may discard the event; callers must not depend on tracing for UI behavior.
     */
    fun record(
        screen: TraceScreen,
        event: TraceEvent,
        focus: TraceFocus? = null,
    )
}

/** Stable screen categories used by facilitator accessibility diagnostics. */
internal enum class TraceScreen {
    KEYS,
    MACHINES,
    ACTIVITY,
    KEY_DELETE_DIALOG,
}

/** Allowlisted interaction categories; these values are serialized as diagnostic tokens. */
internal enum class TraceEvent {
    SCREEN_SHOWN,
    FOCUS_ENTERED,
    KEY_ACTIONS_EXPANDED,
    KEY_ACTIONS_COLLAPSED,
    KEY_ACTION_ACTIVATED,
    KEY_TAB,
    KEY_ENTER,
    KEY_BACK,
    DIALOG_SHOWN,
    DIALOG_DISMISSED,
    DELETE_CONFIRMED,
}

/** Allowlisted focus targets; these values intentionally identify categories, not individual items. */
internal enum class TraceFocus {
    KEY_ROW,
    GLOBAL_MENU,
    ADD_ACTION,
    TAB_KEYS,
    TAB_MACHINES,
    TAB_ACTIVITY,
    KEY_COPY,
    KEY_BINDINGS,
    KEY_DELETE,
    DELETE_CONFIRM,
    DELETE_CANCEL,
}
