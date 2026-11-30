package dev.kensa.example.boxoffice

import dev.kensa.example.boxoffice.Outcome.Ok
import dev.kensa.example.boxoffice.Outcome.Rejected
import dev.kensa.example.boxoffice.PaymentResult.Approved
import dev.kensa.example.boxoffice.PaymentResult.Declined
import java.time.Duration
import java.time.Instant
import java.time.LocalTime

class BoxOffice(
    private val payments: Payments,
    private val notifications: Notifications,
    private val now: () -> Instant,
) {
    private val screenings = linkedMapOf<String, Screening>()
    private val reservations = mutableMapOf<String, Reservation>()
    private val bookings = linkedMapOf<String, Booking>()
    private val waitingLists = mutableMapOf<String, MutableList<String>>()
    private val points = mutableMapOf<String, Int>()
    private var reservationSequence = 0
    private var bookingSequence = 0

    fun add(screening: Screening) {
        screenings[screening.id] = screening
    }

    fun listings() = screenings.values.map { listing(it) }

    fun accessibleSeats(screeningId: String) =
        screenings[screeningId]?.freeSeats(now())?.filter { it.accessible }.orEmpty()

    fun loyaltyPoints(customer: String) = points[customer] ?: 0

    fun reserve(screeningId: String, customer: String, labels: List<String>): Outcome<Reservation> {
        val screening = screenings[screeningId] ?: return Rejected("Unknown screening")
        if (screening.cancelled) return Rejected("Screening cancelled")
        val at = now()
        if (screening.freeSeats(at).isEmpty()) return Rejected("Sold out")
        val seats = labels.map { screening.seat(it) ?: return Rejected("No such seat $it") }
        val taken = seats.filterNot { screening.isFree(it, at) }
        if (taken.isNotEmpty()) return Rejected("Seat ${taken.labels()} already taken")

        val expiresAt = at + HOLD
        screening.hold(seats, expiresAt)
        val reservation = Reservation("R-${++reservationSequence}", screeningId, customer, seats, expiresAt)
        reservations[reservation.id] = reservation
        return Ok(reservation)
    }

    fun quote(screeningId: String, tickets: List<TicketType>, voucher: String? = null): Outcome<Quote> {
        val screening = screenings[screeningId] ?: return Rejected("Unknown screening")
        val subtotal = tickets.sumOf { it.pence }
        val discounts = mutableListOf<Discount>()
        if (screening.startsAt < OFF_PEAK_BEFORE) discounts += Discount("Off-peak", subtotal / 5)
        if (tickets.size >= GROUP_SIZE) discounts += Discount("Group", (subtotal - discounts.sumOf { it.pence }) / 10)
        if (voucher != null) {
            val value = VOUCHERS[voucher] ?: return Rejected("Unknown voucher $voucher")
            val remaining = subtotal - discounts.sumOf { it.pence }
            discounts += Discount("Voucher $voucher", minOf(value(remaining), remaining))
        }
        return Ok(Quote(subtotal, discounts))
    }

    fun pay(reservationId: String, tickets: List<TicketType>, voucher: String?, card: String): Outcome<Booking> {
        val reservation = reservations[reservationId] ?: return Rejected("Unknown reservation")
        if (now() >= reservation.expiresAt) return Rejected("Hold expired")
        if (tickets.size != reservation.seats.size) return Rejected("One ticket type per seat")
        val quote = when (val quoted = quote(reservation.screeningId, tickets, voucher)) {
            is Ok -> quoted.value
            is Rejected -> return quoted
        }

        return when (val result = payments.charge(reservation.customer, quote.totalPence, card)) {
            is Declined -> {
                notifications.send(reservation.customer, "Payment declined: ${result.reason}")
                Rejected("Payment declined: ${result.reason}")
            }

            is Approved -> {
                val screening = screenings.getValue(reservation.screeningId)
                screening.sell(reservation.seats)
                reservations.remove(reservationId)
                val booking = Booking("B-${++bookingSequence}", screening.id, reservation.customer, reservation.seats.toMutableList(), quote.totalPence, result.reference)
                bookings[booking.id] = booking
                points.merge(booking.customer, quote.totalPence / 100, Int::plus)
                notifications.send(booking.customer, "Booking ${booking.id} confirmed: ${screening.film} at ${screening.startsAt}, seats ${booking.seats.labels()}")
                Ok(booking)
            }
        }
    }

    fun cancelBooking(bookingId: String): Outcome<Booking> {
        val booking = bookings[bookingId] ?: return Rejected("Unknown booking")
        val screening = screenings.getValue(booking.screeningId)
        refund(booking, booking.outstandingPence)
        screening.release(booking.seats)
        booking.seats.clear()
        bookings.remove(bookingId)
        notifications.send(booking.customer, "Booking ${booking.id} cancelled, refunded ${pounds(booking.refundedPence)}")
        offerFreedSeats(screening)
        return Ok(booking)
    }

    fun refundSeats(bookingId: String, labels: List<String>): Outcome<Booking> {
        val booking = bookings[bookingId] ?: return Rejected("Unknown booking")
        val returned = labels.map { label -> booking.seats.firstOrNull { it.label == label } ?: return Rejected("Seat $label is not on booking $bookingId") }
        val screening = screenings.getValue(booking.screeningId)
        refund(booking, booking.sharePence * returned.size)
        screening.release(returned)
        booking.seats.removeAll(returned.toSet())
        notifications.send(booking.customer, "Seats ${returned.labels()} refunded ${pounds(booking.sharePence * returned.size)}")
        offerFreedSeats(screening)
        return Ok(booking)
    }

    fun exchange(bookingId: String, newScreeningId: String): Outcome<Booking> {
        val booking = bookings[bookingId] ?: return Rejected("Unknown booking")
        val target = screenings[newScreeningId] ?: return Rejected("Unknown screening")
        if (target.cancelled) return Rejected("Screening cancelled")
        val seats = booking.seats.map { target.seat(it.label) }
        if (seats.any { it == null || !target.isFree(it, now()) }) return Rejected("Seats not available at the new screening")

        val previous = screenings.getValue(booking.screeningId)
        previous.release(booking.seats)
        target.sell(seats.filterNotNull())
        booking.screeningId = target.id
        notifications.send(booking.customer, "Booking ${booking.id} moved to ${target.film} at ${target.startsAt}")
        offerFreedSeats(previous)
        return Ok(booking)
    }

    fun joinWaitingList(screeningId: String, customer: String): Outcome<Int> {
        val screening = screenings[screeningId] ?: return Rejected("Unknown screening")
        if (screening.freeSeats(now()).isNotEmpty()) return Rejected("Seats still available")
        val list = waitingLists.getOrPut(screeningId) { mutableListOf() }
        list += customer
        return Ok(list.size)
    }

    fun cancelScreening(screeningId: String): Outcome<Int> {
        val screening = screenings[screeningId] ?: return Rejected("Unknown screening")
        screening.cancelled = true
        val affected = bookings.values.filter { it.screeningId == screeningId }
        affected.forEach { booking ->
            refund(booking, booking.outstandingPence)
            screening.release(booking.seats)
            bookings.remove(booking.id)
            notifications.send(booking.customer, "${screening.film} at ${screening.startsAt} is cancelled, refunded ${pounds(booking.refundedPence)}")
        }
        return Ok(affected.size)
    }

    private fun refund(booking: Booking, pence: Int) {
        payments.refund(booking.paymentRef, pence)
        booking.refundedPence += pence
        points.computeIfPresent(booking.customer) { _, current -> maxOf(0, current - pence / 100) }
    }

    private fun offerFreedSeats(screening: Screening) {
        val next = waitingLists[screening.id]?.removeFirstOrNull() ?: return
        notifications.send(next, "A seat is now available for ${screening.film}")
    }

    private fun listing(screening: Screening): Listing {
        val seatsLeft = screening.freeSeats(now()).size
        val state = when {
            screening.cancelled -> ListingState.Cancelled
            seatsLeft == 0 -> ListingState.SoldOut
            else -> ListingState.Open
        }
        return Listing(screening.id, screening.film, screening.startsAt, seatsLeft, state)
    }

    private fun List<Seat>.labels() = joinToString { it.label }

    private companion object {
        val HOLD: Duration = Duration.ofMinutes(10)
        val OFF_PEAK_BEFORE: LocalTime = LocalTime.of(17, 0)
        const val GROUP_SIZE = 8
        val VOUCHERS = mapOf<String, (Int) -> Int>(
            "FIVEOFF" to { 500 },
            "TENPERCENT" to { it / 10 },
        )
    }
}
