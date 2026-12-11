package com.shoetrack.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

class DashboardTest {
    private val now = Instant.parse("2026-12-01T00:00:00Z")

    private fun summary(id: String, daysSincePayment: Int, remaining: Long, total: Long = 100_000, state: LayawayState = LayawayState.Active) =
        LayawaySummary(
            id = id,
            customerName = "Customer $id",
            productDescription = "Shoes",
            productPhotoPath = "",
            remainingBalance = Money(remaining),
            totalPrice = Money(total),
            state = state,
            lastPaymentAt = now - daysSincePayment.days,
        )

    private fun payment(id: String, amount: Long, daysAgo: Int) =
        Payment(id, "layaway", Money(amount), now - daysAgo.days, "device")

    @Test
    fun groupsOpenLayawaysByDaysSinceTheirLastPayment() {
        val result =
            buildDashboard(
                summaries =
                listOf(
                    summary("a", daysSincePayment = 5, remaining = 10_000),
                    summary("b", daysSincePayment = 30, remaining = 20_000, state = LayawayState.Overdue),
                    summary("c", daysSincePayment = 89, remaining = 30_000, state = LayawayState.Overdue),
                    summary("d", daysSincePayment = 90, remaining = 40_000, state = LayawayState.Overdue),
                ),
                payments = emptyList(),
                now = now,
            )

        assertEquals(HealthBucket(1, Money(10_000)), result.onTime)
        assertEquals(HealthBucket(2, Money(50_000)), result.late)
        assertEquals(HealthBucket(1, Money(40_000)), result.lost)
        assertEquals(Money(100_000), result.portfolio)
    }

    @Test
    fun paidAndCancelledLayawaysAreNotPartOfThePortfolio() {
        val result =
            buildDashboard(
                summaries =
                listOf(
                    summary("open", daysSincePayment = 1, remaining = 25_000),
                    summary("paid", daysSincePayment = 100, remaining = 0, state = LayawayState.Completed),
                    summary("cancelled", daysSincePayment = 200, remaining = 60_000, state = LayawayState.Cancelled),
                ),
                payments = emptyList(),
                now = now,
            )

        assertEquals(1, result.openCount)
        assertEquals(Money(25_000), result.portfolio)
        assertEquals(1, result.completedCount)
        assertEquals(Money(200_000), result.sales)
    }

    @Test
    fun addsUpIncomeAndTheLast30DaysSeparately() {
        val result =
            buildDashboard(
                summaries = emptyList(),
                payments = listOf(payment("1", 50_000, daysAgo = 2), payment("2", 30_000, daysAgo = 29), payment("3", 20_000, daysAgo = 60)),
                now = now,
            )

        assertEquals(Money(100_000), result.income)
        assertEquals(Money(80_000), result.incomeLast30Days)
        assertEquals(3, result.paymentCount)
    }

    @Test
    fun collectedFractionIsWhatIsAlreadyPaidOfTheSales() {
        val result =
            buildDashboard(
                summaries = listOf(summary("a", daysSincePayment = 1, remaining = 25_000, total = 100_000)),
                payments = emptyList(),
                now = now,
            )

        assertEquals(0.75f, result.collectedFraction)
    }

    @Test
    fun anEmptyStoreHasZeroEverywhere() {
        val result = buildDashboard(emptyList(), emptyList(), now)

        assertEquals(Money.ZERO, result.income)
        assertEquals(0, result.openCount)
        assertEquals(0f, result.collectedFraction)
    }
}
