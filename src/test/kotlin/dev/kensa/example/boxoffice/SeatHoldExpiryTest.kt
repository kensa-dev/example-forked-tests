package dev.kensa.example.boxoffice

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class SeatHoldExpiryTest : BoxOfficeTest() {

    @Test
    fun paymentAfterTheHoldExpiredIsRejected() {
        given(aScreening("Dune"))
        and(aHeldSeat("A1"))
        and(minutesPass(11))

        whenever(theCustomerPays(TicketType.Adult))

        then(theRejection()) { shouldBe("Hold expired") }
    }

    @Test
    fun expiredHoldFreesTheSeatForSomeoneElse() {
        given(aScreening("Dune"))
        and(aHeldSeat("A1", customer = GRACE))
        and(minutesPass(11))

        whenever(theCustomerReserves("A1"))

        then(theReply()) { shouldBe(Outcome.Ok(reservation!!)) }
    }
}
