package dev.kensa.example.boxoffice

import dev.kensa.Action
import dev.kensa.ActionContext
import dev.kensa.GivensContext
import dev.kensa.KensaTab
import dev.kensa.KensaTabScope
import dev.kensa.StateCollector
import dev.kensa.junit.KensaTest
import dev.kensa.kotest.WithKotest
import dev.kensa.state.CapturedInteractionBuilder.Companion.from
import dev.kensa.state.Party
import dev.kensa.tabs.KensaTabContext
import dev.kensa.tabs.KensaTabRenderer
import java.time.Duration
import java.time.Instant
import java.time.LocalTime

enum class BoxOfficeParty : Party {
    Customer,
    BoxOffice,
    Payments,
    Notifications;

    override fun asString() = name
}

class SuiteNotesRenderer : KensaTabRenderer {
    override fun render(ctx: KensaTabContext) = "Cinema box office example. In-process Kotlin, no network."
}

@KensaTab(name = "About", renderer = SuiteNotesRenderer::class, scope = KensaTabScope.PerSuite)
interface WithSuiteNotes

data class Message(val customer: String, val text: String)

class Exchange(val name: String, val request: String, val response: String)

class FakePayments : Payments {
    val exchanges = mutableListOf<Exchange>()
    val refunds = mutableListOf<Int>()
    private var sequence = 0

    override fun charge(customer: String, pence: Int, card: String): PaymentResult {
        val result = if (card == DECLINED_CARD) PaymentResult.Declined("Card declined") else PaymentResult.Approved("PAY-${++sequence}")
        exchanges += Exchange("Charge", "Charge ${pounds(pence)} to $card for $customer", result.toString())
        return result
    }

    override fun refund(paymentReference: String, pence: Int) {
        refunds += pence
        exchanges += Exchange("Refund", "Refund ${pounds(pence)} on $paymentReference", "Refunded")
    }

    companion object {
        const val GOOD_CARD = "4242-4242-4242-4242"
        const val DECLINED_CARD = "4000-0000-0000-0002"
    }
}

class FakeNotifications : Notifications {
    val sent = mutableListOf<Message>()

    override fun send(customer: String, message: String) {
        sent += Message(customer, message)
    }
}

abstract class BoxOfficeTest : KensaTest, WithKotest {
    protected val payments = FakePayments()
    protected val notifications = FakeNotifications()
    protected var now: Instant = Instant.parse("2026-11-30T18:00:00Z")
    protected val boxOffice = BoxOffice(payments, notifications) { now }

    protected var reply: Any? = null
    protected var reservation: Reservation? = null
    protected var booking: Booking? = null

    protected fun aScreening(film: String, id: String = "s1", hour: Int = 20, seats: Int = 10, accessible: Set<String> = emptySet()) =
        Action<GivensContext> {
            val grid = (0 until seats).map { Seat('A' + it / 5, it % 5 + 1) }.map { it.copy(accessible = it.label in accessible) }
            boxOffice.add(Screening(id, film, LocalTime.of(hour, 0), grid))
        }

    protected fun aPaidBooking(vararg labels: String, customer: String = ADA, screeningId: String = "s1") =
        Action<GivensContext> {
            reservation = (boxOffice.reserve(screeningId, customer, labels.toList()) as Outcome.Ok).value
            booking = (boxOffice.pay(reservation!!.id, labels.map { TicketType.Adult }, null, FakePayments.GOOD_CARD) as Outcome.Ok).value
        }

    protected fun aHeldSeat(label: String, customer: String = ADA) =
        Action<GivensContext> {
            reservation = (boxOffice.reserve("s1", customer, listOf(label)) as Outcome.Ok).value
        }

    protected fun aHeldSeats(vararg labels: String) =
        Action<GivensContext> {
            reservation = (boxOffice.reserve("s1", ADA, labels.toList()) as Outcome.Ok).value
        }

    protected fun minutesPass(minutes: Long) =
        Action<GivensContext> { now += Duration.ofMinutes(minutes) }

    protected fun theCustomerReserves(vararg labels: String, customer: String = ADA, screeningId: String = "s1") =
        customerAsks("Reserve ${labels.joinToString()} at $screeningId") {
            boxOffice.reserve(screeningId, customer, labels.toList()).also { if (it is Outcome.Ok) reservation = it.value }
        }

    protected fun theCustomerPays(vararg tickets: TicketType, voucher: String? = null, card: String = FakePayments.GOOD_CARD) =
        customerAsks("Pay for ${tickets.joinToString()} with card $card") {
            boxOffice.pay(reservation!!.id, tickets.toList(), voucher, card).also { if (it is Outcome.Ok) booking = it.value }
        }

    protected fun theCustomerCancelsTheBooking() =
        customerAsks("Cancel booking ${booking?.id}") { boxOffice.cancelBooking(booking!!.id) }

    protected fun theCustomerRequestsAQuoteFor(vararg tickets: TicketType) =
        customerAsks("Quote ${tickets.joinToString()}") { boxOffice.quote("s1", tickets.toList()) }

    protected fun customerAsks(request: String, call: () -> Any) = Action<ActionContext> { (_, interactions) ->
        val paymentsBefore = payments.exchanges.size
        val messagesBefore = notifications.sent.size
        interactions.capture(from(BoxOfficeParty.Customer).to(BoxOfficeParty.BoxOffice).with(request, "Request"))
        reply = call()
        payments.exchanges.drop(paymentsBefore).forEach {
            interactions.capture(from(BoxOfficeParty.BoxOffice).to(BoxOfficeParty.Payments).with(it.request, "${it.name} Request"))
            interactions.capture(from(BoxOfficeParty.Payments).to(BoxOfficeParty.BoxOffice).with(it.response, "${it.name} Response"))
        }
        notifications.sent.drop(messagesBefore).forEach {
            interactions.capture(from(BoxOfficeParty.BoxOffice).to(BoxOfficeParty.Notifications).with("To ${it.customer}: ${it.text}", "Notification"))
        }
        interactions.capture(from(BoxOfficeParty.BoxOffice).to(BoxOfficeParty.Customer).with(reply.toString(), "Response"))
    }

    protected fun theReply() = StateCollector { reply }

    protected fun theRejection() = StateCollector { (reply as Outcome.Rejected).reason }

    protected fun theBooking() = StateCollector { booking!! }

    protected fun theQuotedTotal() = StateCollector { ((reply as Outcome.Ok<*>).value as Quote).totalPence }

    protected fun theNotificationsSent() = StateCollector { notifications.sent.toList() }

    protected fun theSeatsLeft(screeningId: String = "s1") =
        StateCollector { boxOffice.listings().first { it.screeningId == screeningId }.seatsLeft }

    protected fun theLoyaltyPoints() = StateCollector { boxOffice.loyaltyPoints(ADA) }

    companion object {
        const val ADA = "Ada"
        const val GRACE = "Grace"
    }
}
