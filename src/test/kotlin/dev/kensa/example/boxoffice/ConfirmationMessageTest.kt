package dev.kensa.example.boxoffice

import io.kotest.matchers.collections.shouldContain
import org.junit.jupiter.api.Test

class ConfirmationMessageTest : BoxOfficeTest(), WithSuiteNotes {

    @Test
    fun customerIsToldTheBookingIsConfirmed() {
        given(aScreening("Dune"))
        and(aHeldSeat("A1"))

        whenever(theCustomerPays(TicketType.Adult))

        then(theNotificationsSent()) { shouldContain(Message(ADA, "Booking B-1 confirmed: Dune at 20:00, seats A1")) }
    }

    @Test
    fun customerIsToldWhenThePaymentIsDeclined() {
        given(aScreening("Dune"))
        and(aHeldSeat("A1"))

        whenever(theCustomerPays(TicketType.Adult, card = FakePayments.DECLINED_CARD))

        then(theNotificationsSent()) { shouldContain(Message(ADA, "Payment declined: Card declined")) }
    }
}
