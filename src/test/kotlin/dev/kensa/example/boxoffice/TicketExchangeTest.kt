package dev.kensa.example.boxoffice

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class TicketExchangeTest : BoxOfficeTest() {

    @Test
    fun bookingMovesToTheLaterScreening() {
        given(aScreening("Dune"))
        and(aScreening("Dune", id = "s2", hour = 22))
        and(aPaidBooking("A1"))

        whenever(theCustomerExchangesTheBookingFor("s2"))

        then(theBooking()) { screeningId shouldBe "s2" }
    }

    @Test
    fun exchangeIsRejectedWhenTheSeatIsTaken() {
        given(aScreening("Dune"))
        and(aScreening("Dune", id = "s2", hour = 22))
        and(aPaidBooking("A1", screeningId = "s2", customer = GRACE))
        and(aPaidBooking("A1"))

        whenever(theCustomerExchangesTheBookingFor("s2"))

        then(theRejection()) { shouldBe("Seats not available at the new screening") }
    }

    private fun theCustomerExchangesTheBookingFor(screeningId: String) =
        customerAsks("Exchange booking ${booking?.id} for $screeningId") { boxOffice.exchange(booking!!.id, screeningId) }
}
