package dev.kensa.example.boxoffice

import dev.kensa.StateCollector
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ReserveSeatTest : BoxOfficeTest() {

    @Test
    fun customerCanReserveASeat() {
        given(aScreening("Dune"))

        whenever(theCustomerReserves("A1"))

        then(theReservedSeats()) { shouldContainExactly("A1") }
    }

    @Test
    fun reservedSeatLeavesTheFreePool() {
        given(aScreening("Dune", seats = 10))

        whenever(theCustomerReserves("A1", "A2"))

        then(theSeatsLeft()) { shouldBe(8) }
    }

    private fun theReservedSeats() = StateCollector { reservation!!.seats.map { it.label } }
}
