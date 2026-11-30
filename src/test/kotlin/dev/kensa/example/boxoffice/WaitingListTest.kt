package dev.kensa.example.boxoffice

import dev.kensa.Action
import dev.kensa.GivensContext
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class WaitingListTest : BoxOfficeTest() {

    @Test
    fun customerJoinsTheQueueForASoldOutScreening() {
        given(aScreening("Dune", seats = 2))
        and(aPaidBooking("A1", "A2", customer = GRACE))

        whenever(theCustomerJoinsTheWaitingList())

        then(theReply()) { shouldBe(Outcome.Ok(1)) }
    }

    @Test
    fun firstInQueueIsToldWhenASeatFrees() {
        given(aScreening("Dune", seats = 2))
        and(aPaidBooking("A1", "A2"))
        and(graceIsOnTheWaitingList())

        whenever(theCustomerCancelsTheBooking())

        then(theNotificationsSent()) { shouldContain(Message(GRACE, "A seat is now available for Dune")) }
    }

    private fun theCustomerJoinsTheWaitingList() = customerAsks("Join waiting list for s1") { boxOffice.joinWaitingList("s1", ADA) }

    private fun graceIsOnTheWaitingList() = Action<GivensContext> { boxOffice.joinWaitingList("s1", GRACE) }
}
