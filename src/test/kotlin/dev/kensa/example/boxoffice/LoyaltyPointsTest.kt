package dev.kensa.example.boxoffice

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class LoyaltyPointsTest : BoxOfficeTest() {

    @Test
    fun customerEarnsAPointPerPoundSpent() {
        given(aScreening("Dune"))
        and(aHeldSeats("A1", "A2"))

        whenever(theCustomerPays(TicketType.Adult, TicketType.Adult))

        then(theLoyaltyPoints()) { shouldBe(24) }
    }

    @Test
    fun declinedPaymentEarnsNothing() {
        given(aScreening("Dune"))
        and(aHeldSeats("A1", "A2"))

        whenever(theCustomerPays(TicketType.Adult, TicketType.Adult, card = FakePayments.DECLINED_CARD))

        then(theLoyaltyPoints()) { shouldBe(0) }
    }
}
