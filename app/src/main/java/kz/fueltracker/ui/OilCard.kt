package kz.fueltracker.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import kz.fueltracker.R
import kz.fueltracker.domain.OilAmount

/** Моторға қанша май керегін айтады. Мөлшер белгісіз болса, оны қайдан жазуды көрсетеді. */
@Composable
fun OilCard(engineLiters: Double, oil: OilAmount?, onCalculate: () -> Unit) {
    SectionCard(stringResource(R.string.oil_card_title)) {
        if (oil == null) {
            Text(stringResource(R.string.oil_unknown), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Text(
                oil.text(),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            if (engineLiters > 0) Text(stringResource(R.string.engine_value, formatNumber(engineLiters)))
            Text(
                stringResource(if (oil.exact) R.string.oil_exact_note else R.string.oil_range_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(R.string.oil_safety),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        FilledTonalButton(onClick = onCalculate, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.oil_cost_open))
        }
    }
}

@Composable
fun OilCostDialog(
    form: OilCostForm,
    onChange: (OilCostForm) -> Unit,
    onRecord: () -> Unit,
    onDismiss: () -> Unit,
) {
    FormDialog(stringResource(R.string.oil_cost_title), onRecord, onDismiss) {
        FormField(form.liters, { onChange(form.copy(liters = it)) }, R.string.liters, KeyboardType.Decimal)
        FormField(
            form.pricePerLiter, { onChange(form.copy(pricePerLiter = it)) }, R.string.oil_price,
            KeyboardType.Decimal, hint = stringResource(R.string.oil_price_hint),
        )
        FormField(form.filter, { onChange(form.copy(filter = it)) }, R.string.oil_filter_price, KeyboardType.Decimal)
        FormField(form.work, { onChange(form.copy(work = it)) }, R.string.oil_work_price, KeyboardType.Decimal)
        val total = form.total
        Text(
            if (total == null) {
                stringResource(R.string.oil_cost_wait)
            } else {
                stringResource(R.string.oil_cost_total, formatNumber(total, 0))
            },
            style = MaterialTheme.typography.titleMedium,
        )
    }
}
