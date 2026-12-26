package kz.fueltracker.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kz.fueltracker.R
import kz.fueltracker.domain.CarCatalog
import kz.fueltracker.domain.CarModel
import kz.fueltracker.domain.OilAmount
import kz.fueltracker.domain.OilVolume

/** «4,5 л» немесе «шамамен 4–5 л». */
@Composable
fun OilAmount.text(): String = if (exact) {
    stringResource(R.string.oil_exact, formatLiters(minLiters))
} else {
    stringResource(R.string.oil_range, formatLiters(minLiters), formatLiters(maxLiters))
}

/** 3.75 толық, ал 4.0 «4» болып шығады. */
private fun formatLiters(value: Double): String = when {
    value % 1 == 0.0 -> formatNumber(value, 0)
    (value * 10) % 1 == 0.0 -> formatNumber(value, 1)
    else -> formatNumber(value, 2)
}

@Composable
fun CarCatalogDialog(onPick: (CarModel) -> Unit, onDismiss: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val found = CarCatalog.search(query)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.catalog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FormField(query, { query = it }, R.string.catalog_search)
                LazyColumn(Modifier.height(360.dp)) {
                    if (found.isEmpty()) item { Text(stringResource(R.string.catalog_empty)) }
                    items(found, key = { it.name }) { model -> ModelRow(model) { onPick(model) } }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun ModelRow(model: CarModel, onClick: () -> Unit) {
    val oil = OilVolume.resolve(model.engineLiters, model.oilLiters)
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconCircle(painterResource(R.drawable.ic_car))
        Column(Modifier.weight(1f)) {
            Text(model.name, style = MaterialTheme.typography.titleMedium)
            Text(
                listOfNotNull(
                    stringResource(R.string.engine_value, formatNumber(model.engineLiters)),
                    stringResource(model.fuelType.label()),
                    oil?.let { stringResource(R.string.oil_short, it.text()) },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
