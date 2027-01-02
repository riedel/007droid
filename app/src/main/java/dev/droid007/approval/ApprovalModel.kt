package dev.droid007.approval

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

/**
 * Destination and key labels displayed for an approval.
 *
 * Production agent requests populate destination fields from host-bound SSH verification; debug previews may
 * supply local sample values.
 */
internal data class VerifiedIdentity(
    val host: String,
    val username: String,
    val fingerprint: String,
    val hop: String? = null,
    val keyName: String? = null,
)

/** A uniquely identified approval prompt with an absolute deadline in the model's clock domain. */
internal data class ApprovalRequest(
    val id: Long,
    val identity: VerifiedIdentity,
    val reportedCaller: String?,
    val deadlineMillis: Long,
)

internal enum class ApprovalResult { Approved, Denied, Expired, Cancelled }

/** UI-facing state for the current request; replacing a pending request invalidates its old ID. */
internal sealed interface ApprovalState {
    data object Idle : ApprovalState

    data class Pending(
        val request: ApprovalRequest,
    ) : ApprovalState

    data class Finished(
        val result: ApprovalResult,
    ) : ApprovalState
}

/**
 * Main-thread state for a single live request. Nothing survives process death.
 *
 * Lifecycle examples: `ApprovalModelTest.replacingARequestInvalidatesItsDecisionCancellationAndTimer`,
 * `ApprovalModelTest.decisionAtDeadlineExpiresWithoutWaitingForTheTimer`.
 */
internal class ApprovalModel(
    private val nowMillis: () -> Long,
) : ViewModel() {
    var state: ApprovalState by mutableStateOf(ApprovalState.Idle)
        private set

    private var nextId = 0L
    var lastKeyName: String? = null
        private set

    /** Replaces any pending prompt and returns the ID required to decide or expire this request. */
    fun receive(
        identity: VerifiedIdentity,
        reportedCaller: String?,
        lifetimeMillis: Long,
    ): Long {
        require(lifetimeMillis > 0)
        lastKeyName = identity.keyName
        state =
            ApprovalState.Pending(
                ApprovalRequest(++nextId, identity, reportedCaller, nowMillis() + lifetimeMillis),
            )
        return nextId
    }

    /** Finishes only the matching live request; a request at its deadline expires instead. */
    fun decide(
        id: Long,
        approve: Boolean,
    ) {
        finish(id, if (approve) ApprovalResult.Approved else ApprovalResult.Denied)
    }

    /** Cancels only the matching live request. */
    fun cancel(id: Long) = finish(id, ApprovalResult.Cancelled)

    /** Returns the non-negative time remaining according to this model's clock. */
    fun remainingMillis(request: ApprovalRequest): Long = (request.deadlineMillis - nowMillis()).coerceAtLeast(0)

    /** Expires the matching request only once its deadline has elapsed. */
    fun expire(id: Long) = finish(id, ApprovalResult.Expired)

    /** Ends a pending request when the caller's timeout fired, even if monotonic clocks disagree slightly. */
    fun expireAfterTimeout(id: Long) {
        val request = (state as? ApprovalState.Pending)?.request ?: return
        if (request.id != id) return
        state = ApprovalState.Finished(ApprovalResult.Expired)
    }

    private fun finish(
        id: Long,
        result: ApprovalResult,
    ) {
        val request = (state as? ApprovalState.Pending)?.request ?: return
        if (request.id != id) return

        if (remainingMillis(request) == 0L) {
            state = ApprovalState.Finished(ApprovalResult.Expired)
        } else if (result != ApprovalResult.Expired) {
            state = ApprovalState.Finished(result)
        }
    }
}
