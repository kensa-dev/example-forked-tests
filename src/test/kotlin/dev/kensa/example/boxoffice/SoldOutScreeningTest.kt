package dev.kensa.example.boxoffice

import dev.kensa.StateCollector
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class SoldOutScreeningTest : BoxOfficeTest() {

    @Test
    fun listingShowsSoldOut() {
        given(aScreening("Dune", seats = 2))
        and(aPaidBooking("A1", "A2", customer = GRACE))

        whenever(theCustomerReserves("A1"))

        then(theListedState()) { shouldBe(ListingState.SoldOut) }
    }

    @Test
    fun reservationIsRejected() {
        given(aScreening("Dune", seats = 2))
        and(aPaidBooking("A1", "A2", customer = GRACE))

        whenever(theCustomerReserves("A1"))

        then(theRejection()) { shouldBe("Sold out") }
    }

    private fun theListedState() = StateCollector { boxOffice.listings().single().state }
}
