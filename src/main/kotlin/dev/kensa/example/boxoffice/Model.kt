package dev.kensa.example.boxoffice

import java.time.Instant
import java.time.LocalTime

enum class TicketType(val pence: Int) {
    Adult(1200),
    Child(700),
    Senior(800)
}

enum class ListingState { Open, SoldOut, Cancelled }

data class Seat(val row: Char, val number: Int, val accessible: Boolean = false) {
    val label get() = "$row$number"
}

data class Listing(val screeningId: String, val film: String, val startsAt: LocalTime, val seatsLeft: Int, val state: ListingState)

data class Reservation(val id: String, val screeningId: String, val customer: String, val seats: List<Seat>, val expiresAt: Instant)

class Booking(
    val id: String,
    var screeningId: String,
    val customer: String,
    val seats: MutableList<Seat>,
    val paidPence: Int,
    val paymentRef: String,
) {
    private val originalSeatCount = seats.size
    var refundedPence = 0
        internal set

    internal val sharePence get() = paidPence / originalSeatCount
    internal val outstandingPence get() = paidPence - refundedPence
}

data class Discount(val name: String, val pence: Int)

data class Quote(val subtotalPence: Int, val discounts: List<Discount>) {
    val totalPence get() = subtotalPence - discounts.sumOf { it.pence }
}

sealed interface Outcome<out T> {
    data class Ok<T>(val value: T) : Outcome<T>
    data class Rejected(val reason: String) : Outcome<Nothing>
}

fun pounds(pence: Int) = "£%d.%02d".format(pence / 100, pence % 100)
