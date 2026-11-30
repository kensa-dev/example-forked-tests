package dev.kensa.example.boxoffice

import dev.kensa.Action
import dev.kensa.GivensContext
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class CancelledScreeningTest : BoxOfficeTest() {

    @Test
    fun reservationIsRejected() {
        given(aScreening("Dune"))
        and(theScreeningIsCancelled())

        whenever(theCustomerReserves("A1"))

        then(theRejection()) { shouldBe("Screening cancelled") }
    }

    @Test
    fun existingBookingsAreRefunded() {
        given(aScreening("Dune"))
        and(aPaidBooking("A1", "A2"))

        whenever(theBoxOfficeCancelsTheScreening())

        then(theNotificationsSent()) { shouldContain(Message(ADA, "Dune at 20:00 is cancelled, refunded £24.00")) }
    }

    private fun theScreeningIsCancelled() = Action<GivensContext> { boxOffice.cancelScreening("s1") }

    private fun theBoxOfficeCancelsTheScreening() = customerAsks("Cancel screening s1") { boxOffice.cancelScreening("s1") }
}
