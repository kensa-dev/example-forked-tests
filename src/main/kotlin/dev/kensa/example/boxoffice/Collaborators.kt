package dev.kensa.example.boxoffice

sealed interface PaymentResult {
    data class Approved(val reference: String) : PaymentResult
    data class Declined(val reason: String) : PaymentResult
}

interface Payments {
    fun charge(customer: String, pence: Int, card: String): PaymentResult
    fun refund(paymentReference: String, pence: Int)
}

interface Notifications {
    fun send(customer: String, message: String)
}
