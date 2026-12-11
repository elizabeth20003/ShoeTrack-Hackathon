package com.shoetrack.presentation.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shoetrack.domain.model.DashboardSummary
import com.shoetrack.domain.model.HealthBucket
import com.shoetrack.presentation.components.BackButton
import com.shoetrack.presentation.format.format
import com.shoetrack.presentation.format.formatAsPercent
import com.shoetrack.presentation.theme.ShoeTrackTheme
import org.jetbrains.compose.resources.stringResource
import shoetrack.shared.generated.resources.Res
import shoetrack.shared.generated.resources.dashboard_collected
import shoetrack.shared.generated.resources.dashboard_completed
import shoetrack.shared.generated.resources.dashboard_income
import shoetrack.shared.generated.resources.dashboard_last_30_days
import shoetrack.shared.generated.resources.dashboard_payments_count
import shoetrack.shared.generated.resources.dashboard_portfolio
import shoetrack.shared.generated.resources.dashboard_sales
import shoetrack.shared.generated.resources.dashboard_status_title
import shoetrack.shared.generated.resources.dashboard_title
import shoetrack.shared.generated.resources.error_load_failed
import shoetrack.shared.generated.resources.health_late
import shoetrack.shared.generated.resources.health_late_desc
import shoetrack.shared.generated.resources.health_lost
import shoetrack.shared.generated.resources.health_lost_desc
import shoetrack.shared.generated.resources.health_on_time
import shoetrack.shared.generated.resources.health_on_time_desc

@Composable
fun DashboardScreen(viewModel: DashboardViewModel, onBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    DashboardContent(uiState, onBack)
}

@Composable
internal fun DashboardContent(uiState: DashboardUiState, onBack: () -> Unit) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 8.dp, top = 8.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BackButton(
                    onBack = onBack,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.width(12.dp))
                Text(stringResource(Res.string.dashboard_title), style = MaterialTheme.typography.headlineMedium)
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (uiState) {
                    DashboardUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                    DashboardUiState.Error ->
                        Text(
                            text = stringResource(Res.string.error_load_failed),
                            modifier = Modifier.align(Alignment.Center).padding(32.dp),
                        )

                    is DashboardUiState.Loaded -> DashboardBody(uiState.summary)
                }
            }
        }
    }
}

@Composable
private fun DashboardBody(summary: DashboardSummary) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { IncomeCard(summary) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard(stringResource(Res.string.dashboard_sales), summary.sales.format(), Modifier.weight(1f))
                StatCard(stringResource(Res.string.dashboard_portfolio), summary.portfolio.format(), Modifier.weight(1f))
            }
        }
        item { CollectedCard(summary) }
        item {
            Text(
                text = stringResource(Res.string.dashboard_status_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        item { StatusBar(summary) }
        item {
            HealthRow(
                color = MaterialTheme.colorScheme.tertiary,
                label = stringResource(Res.string.health_on_time),
                description = stringResource(Res.string.health_on_time_desc, summary.policy.lateAfterDays),
                bucket = summary.onTime,
            )
        }
        item {
            HealthRow(
                color = ShoeTrackTheme.colors.sun,
                label = stringResource(Res.string.health_late),
                description =
                stringResource(Res.string.health_late_desc, summary.policy.lateAfterDays, summary.policy.lostAfterDays - 1),
                bucket = summary.late,
            )
        }
        item {
            HealthRow(
                color = MaterialTheme.colorScheme.error,
                label = stringResource(Res.string.health_lost),
                description = stringResource(Res.string.health_lost_desc, summary.policy.lostAfterDays),
                bucket = summary.lost,
            )
        }
        item {
            Text(
                text = stringResource(Res.string.dashboard_completed, summary.completedCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun IncomeCard(summary: DashboardSummary) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = ShoeTrackTheme.colors.hero),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                text = stringResource(Res.string.dashboard_income),
                style = MaterialTheme.typography.titleMedium,
                color = ShoeTrackTheme.colors.onHero,
            )
            Text(
                text = summary.income.format(),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = ShoeTrackTheme.colors.onHero,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(Res.string.dashboard_last_30_days, summary.incomeLast30Days.format()),
                style = MaterialTheme.typography.bodyLarge,
                color = ShoeTrackTheme.colors.onHero,
            )
            Text(
                text = stringResource(Res.string.dashboard_payments_count, summary.paymentCount),
                style = MaterialTheme.typography.bodyMedium,
                color = ShoeTrackTheme.colors.onHero,
            )
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier,
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CollectedCard(summary: DashboardSummary) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(Res.string.dashboard_collected, summary.collectedFraction.formatAsPercent()),
                style = MaterialTheme.typography.titleMedium,
            )
            LinearProgressIndicator(
                progress = { summary.collectedFraction },
                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                color = MaterialTheme.colorScheme.tertiary,
                trackColor = ShoeTrackTheme.colors.progressTrack,
            )
        }
    }
}

/** One bar split in three by how many open layaways are on time, late and lost. */
@Composable
private fun StatusBar(summary: DashboardSummary) {
    val parts =
        listOf(
            summary.onTime.count to MaterialTheme.colorScheme.tertiary,
            summary.late.count to ShoeTrackTheme.colors.sun,
            summary.lost.count to MaterialTheme.colorScheme.error,
        ).filter { (count, _) -> count > 0 }
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .height(16.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(ShoeTrackTheme.colors.progressTrack),
    ) {
        parts.forEach { (count, color) -> Box(Modifier.weight(count.toFloat()).fillMaxSize().background(color)) }
    }
}

@Composable
private fun HealthRow(color: Color, label: String, description: String, bucket: HealthBucket) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(14.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleMedium)
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(bucket.count.toString(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    bucket.balance.format(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
