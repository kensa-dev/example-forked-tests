package dev.kensa.example.boxoffice

import dev.kensa.StateCollector
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class RefundTest : BoxOfficeTest() {

    @Test
    fun cancellingRefundsTheFullAmount() {
        given(aScreening("Dune"))
        and(aPaidBooking("A1", "A2"))

        whenever(theCustomerCancelsTheBooking())

        then(theRefundedAmount()) { shouldBe(2400) }
    }

    @Test
    fun paymentsReceivesOneRefund() {
        given(aScreening("Dune"))
        and(aPaidBooking("A1"))

        whenever(theCustomerCancelsTheBooking())

        then(theRefundsRequested()) { shouldContainExactly(1200) }
    }

    private fun theRefundedAmount() = StateCollector { booking!!.refundedPence }

    private fun theRefundsRequested() = StateCollector { payments.refunds.toList() }
}
