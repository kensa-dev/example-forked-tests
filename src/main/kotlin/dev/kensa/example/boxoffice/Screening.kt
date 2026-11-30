package dev.kensa.example.boxoffice

import java.time.Instant
import java.time.LocalTime

class Screening(val id: String, val film: String, val startsAt: LocalTime, val seats: List<Seat>) {
    var cancelled = false
        internal set

    private val holds = mutableMapOf<Seat, Instant>()
    private val sold = mutableSetOf<Seat>()

    fun seat(label: String) = seats.firstOrNull { it.label == label }

    fun isFree(seat: Seat, at: Instant) = seat !in sold && (holds[seat]?.let { it <= at } ?: true)

    fun freeSeats(at: Instant) = seats.filter { isFree(it, at) }

    internal fun hold(held: List<Seat>, until: Instant) = held.forEach { holds[it] = until }

    internal fun sell(bought: List<Seat>) {
        sold += bought
        holds -= bought.toSet()
    }

    internal fun release(freed: List<Seat>) {
        sold -= freed.toSet()
        holds -= freed.toSet()
    }
}
