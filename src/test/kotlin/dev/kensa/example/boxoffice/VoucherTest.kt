package dev.kensa.example.boxoffice

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class VoucherTest : BoxOfficeTest() {

    @Test
    fun fixedVoucherTakesFivePoundsOff() {
        given(aScreening("Dune"))

        whenever(theCustomerRequestsAnAdultQuoteWith("FIVEOFF"))

        then(theQuotedTotal()) { shouldBe(700) }
    }

    @Test
    fun percentageVoucherTakesTenPercentOff() {
        given(aScreening("Dune"))

        whenever(theCustomerRequestsAnAdultQuoteWith("TENPERCENT"))

        then(theQuotedTotal()) { shouldBe(1080) }
    }

    @Test
    fun unknownVoucherIsRejected() {
        given(aScreening("Dune"))

        whenever(theCustomerRequestsAnAdultQuoteWith("NOPE"))

        then(theRejection()) { shouldBe("Unknown voucher NOPE") }
    }

    private fun theCustomerRequestsAnAdultQuoteWith(voucher: String) =
        customerAsks("Quote Adult with voucher $voucher") { boxOffice.quote("s1", listOf(TicketType.Adult), voucher) }
}
