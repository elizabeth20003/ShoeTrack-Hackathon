package com.shoetrack.domain.usecase

import com.shoetrack.domain.model.DashboardPolicy
import com.shoetrack.domain.model.DashboardSummary
import com.shoetrack.domain.model.buildDashboard
import com.shoetrack.domain.repository.LayawayRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlin.time.Clock

/** The dashboard figures, recalculated whenever a layaway or a payment changes. */
class ObserveDashboardUseCase(
    private val layawayRepository: LayawayRepository,
    private val policy: DashboardPolicy,
    private val clock: Clock,
) {
    operator fun invoke(): Flow<DashboardSummary> = combine(
        layawayRepository.observeSummaries(),
        layawayRepository.observePayments(),
    ) { summaries, payments -> buildDashboard(summaries, payments, clock.now(), policy) }
}
