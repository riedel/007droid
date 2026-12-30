package dev.droid007.approval

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ApprovalModelTest {
    private var now = 100L
    private val model = ApprovalModel { now }
    private val identity = VerifiedIdentity("lab.example.test", "qa", "SHA256:fixture")

    @Test
    fun approvesOnlyOnce() {
        assertEquals(ApprovalState.Idle, model.state)
        val request = receive()

        model.decide(request.id, approve = true)
        model.decide(request.id, approve = false)
        model.cancel(request.id)

        assertEquals(ApprovalState.Finished(ApprovalResult.Approved), model.state)
    }

    @Test
    fun denialCannotBecomeApproval() {
        val request = receive()
        model.decide(request.id, approve = false)
        model.decide(request.id, approve = true)
        assertEquals(ApprovalState.Finished(ApprovalResult.Denied), model.state)
    }

    @Test
    fun replacingARequestInvalidatesItsDecisionCancellationAndTimer() {
        val previous = receive()
        now += 10
        val current = receive()
        assertNotEquals(previous.id, current.id)

        now = previous.deadlineMillis
        model.decide(previous.id, approve = true)
        model.cancel(previous.id)
        model.expire(previous.id)

        assertEquals(ApprovalState.Pending(current), model.state)
        model.decide(current.id, approve = false)
        assertEquals(ApprovalState.Finished(ApprovalResult.Denied), model.state)
    }

    @Test
    fun cancellationIsTerminal() {
        val request = receive()
        model.cancel(request.id)
        model.decide(request.id, approve = true)
        assertEquals(ApprovalState.Finished(ApprovalResult.Cancelled), model.state)
    }

    @Test
    fun decisionAtDeadlineExpiresWithoutWaitingForTheTimer() {
        val request = receive()
        now = request.deadlineMillis
        model.decide(request.id, approve = true)
        assertEquals(ApprovalState.Finished(ApprovalResult.Expired), model.state)
    }

    @Test
    fun timerCannotExpireEarly() {
        val request = receive()
        now = request.deadlineMillis - 1
        model.expire(request.id)
        assertEquals(1L, model.remainingMillis(request))
        assertEquals(ApprovalState.Pending(request), model.state)

        now = request.deadlineMillis
        model.expire(request.id)
        model.decide(request.id, approve = true)
        assertEquals(ApprovalState.Finished(ApprovalResult.Expired), model.state)
    }

    private fun receive(): ApprovalRequest {
        model.receive(identity, "Unverified fixture", lifetimeMillis = 50)
        return (model.state as ApprovalState.Pending).request
    }
}
