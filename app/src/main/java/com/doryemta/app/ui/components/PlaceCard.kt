package com.doryemta.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.doryemta.app.data.PlaceItem
import com.doryemta.app.data.ReportRules
import com.doryemta.app.data.ReportValue
import com.doryemta.app.ui.theme.AmberContainer
import com.doryemta.app.ui.theme.AmberMedium
import com.doryemta.app.ui.theme.GreenContainer
import com.doryemta.app.ui.theme.GreenOk
import com.doryemta.app.ui.theme.GreyContainer
import com.doryemta.app.ui.theme.GreyMuted
import com.doryemta.app.ui.theme.RedBusy
import com.doryemta.app.ui.theme.RedBusyContainer
import com.doryemta.app.util.formatDistance
import com.doryemta.app.util.formatReportAge

/** كارت المكان: الاسم، البنك، المنطقة، آخر بلاغ وعمره، والمسافة. */
@Composable
fun PlaceCard(
    item: PlaceItem,
    now: Long,
    onReport: () -> Unit,
    onDirections: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val place = item.place
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${place.bank} • ${place.area}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = GreyMuted
                    )
                    if (place.address.isNotBlank()) {
                        Text(
                            text = place.address,
                            style = MaterialTheme.typography.bodyMedium,
                            color = GreyMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (item.favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (item.favorite) "شيل من المفضلة" else "ضيف للمفضلة",
                        tint = if (item.favorite) RedBusy else GreyMuted
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusChip(item)
                val distance = formatDistance(item.meters)
                if (distance != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = GreyContainer
                    ) {
                        Text(
                            text = distance,
                            style = MaterialTheme.typography.labelMedium,
                            color = GreyMuted,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                val report = item.report
                if (report != null) {
                    Text(
                        text = formatReportAge(
                            timestamp = report.timestamp,
                            now = now,
                            staleAfterMs = ReportRules.REPORT_TTL_MS
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = GreyMuted
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onReport,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("بلّغ")
                }
                OutlinedButton(
                    onClick = onDirections,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Place,
                        contentDescription = null,
                        modifier = Modifier.width(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("الاتجاهات")
                }
            }
        }
    }
}

@Composable
private fun StatusChip(item: PlaceItem) {
    val report = item.report
    val (label, container, content) = when {
        report == null -> Triple("لسه مفيش بلاغات", GreyContainer, GreyMuted)
        report.value == ReportValue.HAS_CASH -> Triple("فيها فلوس", GreenContainer, GreenOk)
        report.value == ReportValue.NO_CASH -> Triple("فاضية", RedBusyContainer, RedBusy)
        report.value == ReportValue.QUIET -> Triple("فاضي", GreenContainer, GreenOk)
        report.value == ReportValue.MEDIUM -> Triple("متوسط", AmberContainer, AmberMedium)
        else -> Triple("زحمة", RedBusyContainer, RedBusy)
    }
    Surface(shape = RoundedCornerShape(50), color = container) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (item.reportIsStale) GreyMuted else content,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
