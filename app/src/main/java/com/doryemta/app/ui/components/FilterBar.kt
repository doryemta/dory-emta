package com.doryemta.app.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.doryemta.app.ui.Destination
import com.doryemta.app.ui.UiState

/** شريط الفلاتر: بحث، اختيار البنك، تابات المناطق، وفلتر "فيه فلوس بس". */
@Composable
fun FilterBar(
    state: UiState,
    onQueryChange: (String) -> Unit,
    onBankSelected: (String?) -> Unit,
    onAreaSelected: (String?) -> Unit,
    onToggleCashOnly: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            placeholder = { Text("دوّر على مكان أو بنك") },
            leadingIcon = {
                Icon(imageVector = Icons.Filled.Search, contentDescription = null)
            },
            trailingIcon = {
                if (state.query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(imageVector = Icons.Filled.Clear, contentDescription = "امسح البحث")
                    }
                }
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BankSelector(
                banks = state.banks,
                selected = state.selectedBank,
                onSelected = onBankSelected
            )
            if (state.destination == Destination.ATM) {
                FilterChip(
                    selected = state.cashOnly,
                    onClick = onToggleCashOnly,
                    label = { Text("فيه فلوس بس") }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = state.selectedAreaId == null,
                onClick = { onAreaSelected(null) },
                label = { Text("كل المناطق") }
            )
            state.areas.forEach { (areaId, areaName) ->
                FilterChip(
                    selected = state.selectedAreaId == areaId,
                    onClick = { onAreaSelected(areaId) },
                    label = { Text(areaName) }
                )
            }
        }
    }
}

@Composable
private fun BankSelector(
    banks: List<String>,
    selected: String?,
    onSelected: (String?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            onClick = { expanded = true },
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(
                text = selected ?: "كل البنوك",
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(150.dp),
                style = MaterialTheme.typography.labelLarge
            )
            Text(" ▾", style = MaterialTheme.typography.labelLarge)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("كل البنوك") },
                onClick = {
                    expanded = false
                    onSelected(null)
                }
            )
            banks.forEach { bank ->
                DropdownMenuItem(
                    text = { Text(bank) },
                    onClick = {
                        expanded = false
                        onSelected(bank)
                    }
                )
            }
        }
    }
}
