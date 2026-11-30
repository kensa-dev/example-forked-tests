package dev.kensa.example.boxoffice

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class StandardPricingTest : BoxOfficeTest() {

    @Test
    fun adultTicketCostsTwelvePounds() {
        given(aScreening("Dune"))

        whenever(theCustomerRequestsAQuoteFor(TicketType.Adult))

        then(theQuotedTotal()) { shouldBe(1200) }
    }

    @Test
    fun pairOfAdultTicketsCostsTwentyFourPounds() {
        given(aScreening("Dune"))

        whenever(theCustomerRequestsAQuoteFor(TicketType.Adult, TicketType.Adult))

        then(theQuotedTotal()) { shouldBe(2400) }
    }
}
