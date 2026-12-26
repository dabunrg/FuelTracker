package kz.fueltracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.fueltracker.R
import kz.fueltracker.data.local.FuelEntry
import kz.fueltracker.domain.FuelForm
import kz.fueltracker.domain.FuelFormMath
import kz.fueltracker.domain.InputError

@Composable
fun FuelScreen(viewModel: FuelViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    var deleteId by rememberSaveable { mutableStateOf<Long?>(null) }

    Box(Modifier.fillMaxSize()) {
        when {
            state.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            state.entries.isEmpty() -> EmptyState(
                painter = painterResource(R.drawable.ic_fuel),
                title = stringResource(R.string.fuel_empty_title),
                text = stringResource(R.string.fuel_empty_text),
                action = stringResource(R.string.add_fuel),
                onAction = viewModel::addNew,
                modifier = Modifier.align(Alignment.Center),
            )
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = ListPadding,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        SectionCard(stringResource(R.string.fuel_total_title)) {
                            val liters = formatNumber(state.entries.sumOf { it.liters })
                            val money = formatNumber(state.entries.sumOf { it.totalCost }, 0)
                            Text(stringResource(R.string.fuel_total, liters, money))
                        }
                    }
                    items(state.entries, key = { it.id }) { entry ->
                        FuelCard(
                            entry = entry,
                            consumption = state.consumption[entry.id],
                            onClick = { viewModel.edit(entry) },
                            onDelete = { deleteId = entry.id },
                        )
                    }
                }
                ExtendedFloatingActionButton(
                    text = { Text(stringResource(R.string.add_fuel)) },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    onClick = viewModel::addNew,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
                )
            }
        }
    }

    form?.let { FuelFormDialog(it, state.odometerKm, viewModel::updateForm, viewModel::save, viewModel::closeForm) }
    deleteId?.let { id ->
        DeleteDialog(
            onConfirm = {
                viewModel.delete(id)
                deleteId = null
            },
            onDismiss = { deleteId = null },
        )
    }
}

/** Төменгі бос орын соңғы карточканы «қосу» батырмасы жаппауы үшін керек. */
val ListPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp)

@Composable
private fun FuelCard(entry: FuelEntry, consumption: Double?, onClick: () -> Unit, onDelete: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Row(
            Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconCircle(painterResource(R.drawable.ic_fuel))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    stringResource(R.string.money_value, formatNumber(entry.totalCost, 0)),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    stringResource(
                        R.string.fuel_line,
                        formatNumber(entry.liters),
                        formatNumber(entry.pricePerLiter),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    listOf(
                        formatDate(entry.epochDay),
                        stringResource(R.string.km_value, formatNumber(entry.odometerKm)),
                        entry.station,
                    ).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val status = when {
                    consumption != null -> stringResource(R.string.liters_per_100, formatNumber(consumption))
                    !entry.fullTank -> stringResource(R.string.partial_tank)
                    else -> null
                }
                if (status != null) {
                    Text(
                        status,
                        Modifier.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, stringResource(R.string.delete)) }
        }
    }
}

@Composable
private fun FuelFormDialog(
    form: FuelForm,
    lastOdometer: Int,
    onChange: (FuelForm) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val title = if (form.id == 0L) R.string.add_fuel else R.string.edit_fuel
    FormDialog(stringResource(title), onSave, onDismiss) {
        DateField(form.epochDay, InputError.FUTURE_DATE in form.errors) { onChange(form.copy(epochDay = it)) }
        FormField(
            form.odometer, { onChange(form.copy(odometer = it)) }, R.string.odometer,
            KeyboardType.Number, form.errors, setOf(InputError.ODOMETER, InputError.ODOMETER_ORDER),
            hint = if (lastOdometer > 0) stringResource(R.string.last_odometer, formatNumber(lastOdometer)) else null,
        )
        FormField(
            form.price, { onChange(FuelFormMath.withPrice(form, it)) }, R.string.price_per_liter,
            KeyboardType.Decimal, form.errors, setOf(InputError.PRICE),
        )
        FormField(
            form.liters, { onChange(FuelFormMath.withLiters(form, it)) }, R.string.liters,
            KeyboardType.Decimal, form.errors, setOf(InputError.LITERS),
        )
        FormField(
            form.total, { onChange(FuelFormMath.withTotal(form, it)) }, R.string.total_sum,
            KeyboardType.Decimal, hint = stringResource(R.string.total_hint),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.full_tank))
                Text(
                    stringResource(R.string.full_tank_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = form.fullTank, onCheckedChange = { onChange(form.copy(fullTank = it)) })
        }
        FormField(form.station, { onChange(form.copy(station = it)) }, R.string.station)
    }
}
