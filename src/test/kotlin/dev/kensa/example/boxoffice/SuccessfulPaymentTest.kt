package dev.kensa.example.boxoffice

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class SuccessfulPaymentTest : BoxOfficeTest(), WithSuiteNotes {

    @Test
    fun paymentTurnsTheReservationIntoABooking() {
        given(aScreening("Dune"))
        and(aHeldSeat("A1"))

        whenever(theCustomerPays(TicketType.Adult))

        then(theBooking()) { paidPence shouldBe 1200 }
    }

    @Test
    fun paidSeatStaysOffTheFreePool() {
        given(aScreening("Dune", seats = 10))
        and(aHeldSeat("A1"))

        whenever(theCustomerPays(TicketType.Adult))

        then(theSeatsLeft()) { shouldBe(9) }
    }
}
