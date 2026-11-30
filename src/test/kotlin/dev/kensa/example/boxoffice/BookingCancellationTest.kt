package dev.kensa.example.boxoffice

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class BookingCancellationTest : BoxOfficeTest() {

    @Test
    fun cancelledSeatsAreFreedAgain() {
        given(aScreening("Dune", seats = 10))
        and(aPaidBooking("A1", "A2"))

        whenever(theCustomerCancelsTheBooking())

        then(theSeatsLeft()) { shouldBe(10) }
    }

    @Test
    fun loyaltyPointsAreTakenBack() {
        given(aScreening("Dune"))
        and(aPaidBooking("A1", "A2"))

        whenever(theCustomerCancelsTheBooking())

        then(theLoyaltyPoints()) { shouldBe(0) }
    }
}
