package dev.kensa.example.boxoffice

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class DoubleBookingTest : BoxOfficeTest() {

    @Test
    fun bookedSeatCannotBeReservedAgain() {
        given(aScreening("Dune"))
        and(aPaidBooking("A1", customer = GRACE))

        whenever(theCustomerReserves("A1"))

        then(theRejection()) { shouldBe("Seat A1 already taken") }
    }

    @Test
    fun heldSeatCannotBeReservedByAnotherCustomer() {
        given(aScreening("Dune"))
        and(aHeldSeat("B2", customer = GRACE))

        whenever(theCustomerReserves("A1", "B2"))

        then(theRejection()) { shouldBe("Seat B2 already taken") }
    }
}
