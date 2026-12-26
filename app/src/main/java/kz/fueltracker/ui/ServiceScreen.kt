package kz.fueltracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.fueltracker.R
import kz.fueltracker.data.local.ServiceRecord
import kz.fueltracker.data.local.ServiceType
import kz.fueltracker.data.repository.MaintenanceItem
import kz.fueltracker.domain.InputError

@Composable
fun ServiceScreen(viewModel: ServiceViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    val planForm by viewModel.planForm.collectAsStateWithLifecycle()
    val oilCost by viewModel.oilCost.collectAsStateWithLifecycle()
    var deleteId by rememberSaveable { mutableStateOf<Long?>(null) }

    Box(Modifier.fillMaxSize()) {
        if (state.loading) {
            CircularProgressIndicator(Modifier.align(Alignment.Center))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = ListPadding,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item { OilCard(state.engineLiters, state.oil, viewModel::openOilCost) }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.plan_title),
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        TextButton(onClick = { viewModel.openPlan() }) { Text(stringResource(R.string.plan_setup)) }
                    }
                }
                items(state.overview.maintenance.filter { it.plan.enabled }, key = { it.plan.type.name }) { item ->
                    PlanCard(
                        item = item,
                        onSetup = { viewModel.openPlan(item.plan.type) },
                        onDone = { viewModel.addWork(item.plan.type) },
                    )
                }
                item {
                    Text(
                        stringResource(R.string.history_title),
                        Modifier.padding(top = 12.dp),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                if (state.overview.service.isEmpty()) {
                    item {
                        Text(
                            stringResource(R.string.history_empty),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(state.overview.service, key = { it.id }) { record ->
                    RecordCard(record, onClick = { viewModel.editWork(record) }, onDelete = { deleteId = record.id })
                }
            }
            ExtendedFloatingActionButton(
                text = { Text(stringResource(R.string.add_work)) },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                onClick = { viewModel.addWork(ServiceType.OIL) },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            )
        }
    }

    form?.let { WorkFormDialog(it, viewModel::updateForm, viewModel::save, viewModel::closeForm) }
    planForm?.let {
        PlanFormDialog(it, viewModel::openPlan, viewModel::updatePlan, viewModel::savePlan, viewModel::closePlan)
    }
    oilCost?.let {
        OilCostDialog(it, viewModel::updateOilCost, viewModel::oilCostToRecord, viewModel::closeOilCost)
    }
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

@Composable
private fun PlanCard(item: MaintenanceItem, onSetup: () -> Unit, onDone: () -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp)) {
            MaintenanceRow(item)
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onSetup) { Text(stringResource(R.string.plan_setup)) }
                FilledTonalButton(onClick = onDone, modifier = Modifier.padding(start = 8.dp)) {
                    Text(stringResource(R.string.done))
                }
            }
        }
    }
}

@Composable
private fun RecordCard(record: ServiceRecord, onClick: () -> Unit, onDelete: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Row(
            Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconCircle(record.type.icon())
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(record.type.label()), style = MaterialTheme.typography.titleMedium)
                if (record.cost > 0) Text(stringResource(R.string.money_value, formatNumber(record.cost, 0)))
                Text(
                    formatDate(record.epochDay) + " · " +
                        stringResource(R.string.km_value, formatNumber(record.odometerKm)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (record.note.isNotBlank()) Text(record.note, style = MaterialTheme.typography.bodyMedium)
            }
            IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, stringResource(R.string.delete)) }
        }
    }
}

@Composable
private fun WorkFormDialog(
    form: ServiceForm,
    onChange: (ServiceForm) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val title = if (form.id == 0L) R.string.add_work else R.string.edit_work
    FormDialog(stringResource(title), onSave, onDismiss) {
        ChipRow(ServiceType.entries, form.type, { stringResource(it.label()) }) { onChange(form.copy(type = it)) }
        Text(stringResource(form.type.label()), style = MaterialTheme.typography.titleMedium)
        DateField(form.epochDay, InputError.FUTURE_DATE in form.errors) { onChange(form.copy(epochDay = it)) }
        FormField(
            form.odometer, { onChange(form.copy(odometer = it)) }, R.string.odometer,
            KeyboardType.Number, form.errors, setOf(InputError.ODOMETER),
        )
        FormField(
            form.cost, { onChange(form.copy(cost = it)) }, R.string.service_cost,
            KeyboardType.Decimal, form.errors, setOf(InputError.COST),
        )
        FormField(form.note, { onChange(form.copy(note = it)) }, R.string.service_note)
    }
}

@Composable
private fun PlanFormDialog(
    form: PlanForm,
    onPick: (ServiceType) -> Unit,
    onChange: (PlanForm) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    FormDialog(stringResource(R.string.plan_dialog_title), onSave, onDismiss) {
        ChipRow(ServiceType.entries.filter { it != ServiceType.OTHER }, form.type, { stringResource(it.label()) }, onPick)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(form.type.label()),
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )
            Switch(checked = form.enabled, onCheckedChange = { onChange(form.copy(enabled = it)) })
        }
        FormField(
            form.km, { onChange(form.copy(km = it)) }, R.string.interval_km,
            KeyboardType.Number, form.errors, setOf(InputError.INTERVAL),
        )
        FormField(
            form.months, { onChange(form.copy(months = it)) }, R.string.interval_months,
            KeyboardType.Number, form.errors, setOf(InputError.INTERVAL),
        )
        Text(
            stringResource(R.string.plan_dialog_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
