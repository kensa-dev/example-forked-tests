package dev.kensa.example.boxoffice

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class DeclinedPaymentTest : BoxOfficeTest() {

    @Test
    fun declinedCardIsRejected() {
        given(aScreening("Dune"))
        and(aHeldSeat("A1"))

        whenever(theCustomerPays(TicketType.Adult, card = FakePayments.DECLINED_CARD))

        then(theRejection()) { shouldBe("Payment declined: Card declined") }
    }

    @Test
    fun seatStaysHeldForARetry() {
        given(aScreening("Dune", seats = 10))
        and(aHeldSeat("A1"))

        whenever(theCustomerPays(TicketType.Adult, card = FakePayments.DECLINED_CARD))

        then(theSeatsLeft()) { shouldBe(9) }
    }
}
