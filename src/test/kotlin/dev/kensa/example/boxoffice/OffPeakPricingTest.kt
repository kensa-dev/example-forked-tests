package dev.kensa.example.boxoffice

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class OffPeakPricingTest : BoxOfficeTest() {

    @Test
    fun afternoonScreeningIsTwentyPercentOff() {
        given(aScreening("Dune", hour = 14))

        whenever(theCustomerRequestsAQuoteFor(TicketType.Adult))

        then(theQuotedTotal()) { shouldBe(960) }
    }

    @Test
    fun eveningScreeningIsFullPrice() {
        given(aScreening("Dune", hour = 20))

        whenever(theCustomerRequestsAQuoteFor(TicketType.Adult))

        then(theQuotedTotal()) { shouldBe(1200) }
    }
}
