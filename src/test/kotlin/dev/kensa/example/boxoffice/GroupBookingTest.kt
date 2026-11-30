package dev.kensa.example.boxoffice

import dev.kensa.StateCollector
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class GroupBookingTest : BoxOfficeTest() {

    @Test
    fun groupCanReserveManySeatsTogether() {
        given(aScreening("Dune", seats = 20))

        whenever(theCustomerReserves("A1", "A2", "A3", "A4", "A5", "B1", "B2", "B3"))

        then(theReservedSeatCount()) { shouldBe(8) }
    }

    @Test
    fun groupOfEightGetsTenPercentOff() {
        given(aScreening("Dune", seats = 20))
        and(aHeldSeats("A1", "A2", "A3", "A4", "A5", "B1", "B2", "B3"))

        whenever(theCustomerPays(*Array(8) { TicketType.Adult }))

        then(theBooking()) { paidPence shouldBe 8640 }
    }

    private fun theReservedSeatCount() = StateCollector { reservation!!.seats.size }
}
