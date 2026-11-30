package dev.kensa.example.boxoffice

import dev.kensa.StateCollector
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import org.junit.jupiter.api.Test

class AccessibleSeatsTest : BoxOfficeTest() {

    @Test
    fun listsTheFreeAccessibleSeats() {
        given(aScreening("Dune", accessible = setOf("A1", "A2")))

        whenever(theCustomerAsksForAccessibleSeats())

        then(theListedSeats()) { shouldContainExactlyInAnyOrder("A1", "A2") }
    }

    @Test
    fun reservedAccessibleSeatIsNoLongerOffered() {
        given(aScreening("Dune", accessible = setOf("A1", "A2")))
        and(aHeldSeat("A1", customer = GRACE))

        whenever(theCustomerAsksForAccessibleSeats())

        then(theListedSeats()) { shouldContainExactly("A2") }
    }

    private fun theCustomerAsksForAccessibleSeats() = customerAsks("List accessible seats") { boxOffice.accessibleSeats("s1") }

    private fun theListedSeats() = StateCollector { (reply as List<*>).map { (it as Seat).label } }
}
