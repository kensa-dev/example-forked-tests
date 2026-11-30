package dev.kensa.example.boxoffice

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ChildAndSeniorPricingTest : BoxOfficeTest() {

    @Test
    fun childTicketCostsSevenPounds() {
        given(aScreening("Dune"))

        whenever(theCustomerRequestsAQuoteFor(TicketType.Child))

        then(theQuotedTotal()) { shouldBe(700) }
    }

    @Test
    fun seniorTicketCostsEightPounds() {
        given(aScreening("Dune"))

        whenever(theCustomerRequestsAQuoteFor(TicketType.Senior))

        then(theQuotedTotal()) { shouldBe(800) }
    }

    @Test
    fun familyPaysTheMixedRate() {
        given(aScreening("Dune"))

        whenever(theCustomerRequestsAQuoteFor(TicketType.Adult, TicketType.Child, TicketType.Child))

        then(theQuotedTotal()) { shouldBe(2600) }
    }
}
