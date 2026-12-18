package com.doryemta.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.doryemta.app.data.PlaceItem
import com.doryemta.app.data.PlaceKind
import com.doryemta.app.data.ReportValue
import com.doryemta.app.ui.theme.AmberMedium
import com.doryemta.app.ui.theme.GreenOk
import com.doryemta.app.ui.theme.GreyMuted
import com.doryemta.app.ui.theme.RedBusy
import com.doryemta.app.util.formatDistance

/** شيت البلاغ: بيختار المستخدم حالة المكان، والبلاغ بيتسجل بعد فحص القرب والمدة. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportSheet(
    item: PlaceItem,
    onDismiss: () -> Unit,
    onPick: (ReportValue) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val place = item.place

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = place.name, style = MaterialTheme.typography.titleLarge)
            Text(
                text = "${place.bank} • ${place.area}",
                style = MaterialTheme.typography.bodyMedium,
                color = GreyMuted
            )
            Text(
                text = if (place.kind == PlaceKind.ATM) {
                    "الماكينة فيها فلوس دلوقتي؟"
                } else {
                    "الفرع زحمته إيه دلوقتي؟"
                },
                style = MaterialTheme.typography.titleMedium
            )

            val distance = formatDistance(item.meters)
            Text(
                text = if (distance != null) {
                    "انت على بعد $distance من المكان. البلاغ بيتقبل من ٣٠٠ متر أو أقل."
                } else {
                    "شغّل الموقع عشان نعرف إنك قريب من المكان ونقبل البلاغ."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = GreyMuted
            )

            if (place.kind == PlaceKind.ATM) {
                ReportButton("فيها فلوس", GreenOk) { onPick(ReportValue.HAS_CASH) }
                ReportButton("فاضية", RedBusy) { onPick(ReportValue.NO_CASH) }
            } else {
                ReportButton("فاضي", GreenOk) { onPick(ReportValue.QUIET) }
                ReportButton("متوسط", AmberMedium) { onPick(ReportValue.MEDIUM) }
                ReportButton("زحمة", RedBusy) { onPick(ReportValue.CROWDED) }
            }

            Text(
                text = "بلاغ واحد لكل مكان في الساعة، والبلاغ بيعدي بعد ساعتين.",
                style = MaterialTheme.typography.bodyMedium,
                color = GreyMuted
            )
        }
    }
}

@Composable
private fun ReportButton(label: String, color: Color, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Button(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = color,
                contentColor = Color.White
            )
        ) {
            Text(text = label, style = MaterialTheme.typography.labelLarge)
        }
    }
}
