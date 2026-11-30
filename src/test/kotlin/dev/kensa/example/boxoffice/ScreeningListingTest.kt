package dev.kensa.example.boxoffice

import dev.kensa.StateCollector
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class ScreeningListingTest : BoxOfficeTest() {

    @Test
    fun listsEveryScreening() {
        given(aScreening("Dune"))
        and(aScreening("Alien", id = "s2"))

        whenever(theCustomerViewsTheListings())

        then(theListedFilms()) { shouldContainExactly("Dune", "Alien") }
    }

    @Test
    fun showsHowManySeatsAreLeft() {
        given(aScreening("Dune", seats = 10))

        whenever(theCustomerViewsTheListings())

        then(theSeatsLeft()) { shouldBe(10) }
    }

    private fun theCustomerViewsTheListings() = customerAsks("List screenings") { boxOffice.listings() }

    private fun theListedFilms() = StateCollector { (reply as List<*>).map { (it as Listing).film } }
}
