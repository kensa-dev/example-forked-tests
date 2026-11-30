package dev.kensa.example.boxoffice

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class PartialRefundTest : BoxOfficeTest() {

    @Test
    fun returningOneSeatRefundsItsShare() {
        given(aScreening("Dune"))
        and(aPaidBooking("A1", "A2"))

        whenever(theCustomerReturnsSeat("A2"))

        then(theBooking()) { refundedPence shouldBe 1200 }
    }

    @Test
    fun returnedSeatGoesBackOnSale() {
        given(aScreening("Dune", seats = 10))
        and(aPaidBooking("A1", "A2"))

        whenever(theCustomerReturnsSeat("A2"))

        then(theSeatsLeft()) { shouldBe(9) }
    }

    private fun theCustomerReturnsSeat(label: String) =
        customerAsks("Refund seat $label on booking ${booking?.id}") { boxOffice.refundSeats(booking!!.id, listOf(label)) }
}
