package com.shoetrack.domain.model

import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

/** How an open layaway is doing, judged by the days since its last payment. */
enum class LayawayHealth { OnTime, Late, Lost }

/** Late from [lateAfterDays] days without a payment, lost from [lostAfterDays] days. */
class DashboardPolicy(val lateAfterDays: Int = 30, val lostAfterDays: Int = 90) {
    init {
        require(lostAfterDays > lateAfterDays) { "A layaway is lost later than it is late" }
    }

    fun healthOf(lastPaymentAt: Instant, now: Instant): LayawayHealth {
        val days = (now - lastPaymentAt).inWholeDays
        return when {
            days >= lostAfterDays -> LayawayHealth.Lost
            days >= lateAfterDays -> LayawayHealth.Late
            else -> LayawayHealth.OnTime
        }
    }
}

/** How many open layaways are in one health group and what they still owe. */
data class HealthBucket(val count: Int, val balance: Money)

/**
 * What the store's owner wants to see at a glance.
 *
 * - [income]: every payment received. [incomeLast30Days] is the part from the last 30 days.
 * - [sales]: total price of the layaways that were not cancelled.
 * - [portfolio]: what customers still owe on open layaways.
 */
data class DashboardSummary(
    val income: Money,
    val incomeLast30Days: Money,
    val paymentCount: Int,
    val sales: Money,
    val portfolio: Money,
    val onTime: HealthBucket,
    val late: HealthBucket,
    val lost: HealthBucket,
    val completedCount: Int,
    val policy: DashboardPolicy,
) {
    val openCount: Int get() = onTime.count + late.count + lost.count

    /** The part of [sales] already paid, from 0 to 1. */
    val collectedFraction: Float
        get() =
            if (sales.isPositive) {
                ((sales - portfolio).cents.toFloat() / sales.cents).coerceIn(0f, 1f)
            } else {
                0f
            }
}

private const val RECENT_INCOME_DAYS = 30

fun buildDashboard(
    summaries: List<LayawaySummary>,
    payments: List<Payment>,
    now: Instant,
    policy: DashboardPolicy = DashboardPolicy(),
): DashboardSummary {
    val recentFrom = now - RECENT_INCOME_DAYS.days
    val open = summaries.filter { it.state == LayawayState.Active || it.state == LayawayState.Overdue }
    val byHealth = open.groupBy { policy.healthOf(it.lastPaymentAt, now) }

    fun bucket(health: LayawayHealth): HealthBucket {
        val group = byHealth[health].orEmpty()
        return HealthBucket(group.size, group.fold(Money.ZERO) { total, layaway -> total + layaway.remainingBalance })
    }

    return DashboardSummary(
        income = payments.fold(Money.ZERO) { total, payment -> total + payment.amount },
        incomeLast30Days = payments.filter { it.paidAt >= recentFrom }.fold(Money.ZERO) { total, payment -> total + payment.amount },
        paymentCount = payments.size,
        sales = summaries.filter { it.state != LayawayState.Cancelled }.fold(Money.ZERO) { total, layaway -> total + layaway.totalPrice },
        portfolio = open.fold(Money.ZERO) { total, layaway -> total + layaway.remainingBalance },
        onTime = bucket(LayawayHealth.OnTime),
        late = bucket(LayawayHealth.Late),
        lost = bucket(LayawayHealth.Lost),
        completedCount = summaries.count { it.state == LayawayState.Completed },
        policy = policy,
    )
}
