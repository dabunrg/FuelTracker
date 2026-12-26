package kz.fueltracker.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.abs
import kz.fueltracker.R
import kz.fueltracker.data.local.Car
import kz.fueltracker.data.local.FuelType
import kz.fueltracker.data.repository.MaintenanceItem
import kz.fueltracker.domain.InputError

@Composable
fun DashboardScreen(viewModel: DashboardViewModel, onOpenFuel: () -> Unit, onOpenService: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    val catalogOpen by viewModel.catalogOpen.collectAsStateWithLifecycle()
    val exampleSuffix = stringResource(R.string.example_suffix)

    if (state.loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CarHeader(state.cars, state.overview.car, viewModel::selectCar, viewModel::addCar, viewModel::openCatalog, viewModel::editCar)
        HeroCard(state)
        if (state.showStart) {
            StartCard(
                state = state,
                onCar = viewModel::editCar,
                onFuel = onOpenFuel,
                onOil = onOpenService,
                onDemo = viewModel::openCatalog,
            )
        }
        MaintenanceCard(state.nextWorks, onOpenService, viewModel::checkReminders)
        SectionCard(stringResource(R.string.expenses_title)) {
            if (state.months.any { it.total > 0 }) {
                ExpenseChart(state.months)
            } else {
                Text(
                    stringResource(R.string.expenses_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        val points = state.stats.segments.map { ChartPoint(it.endEpochDay, it.litersPer100Km) }
            .sortedBy { it.day }.takeLast(12)
        if (points.size >= 2 && points.first().day < points.last().day) {
            SectionCard(stringResource(R.string.consumption_chart)) { LineChart(points) }
        }
    }

    form?.let {
        CarFormDialog(
            form = it,
            onChange = viewModel::updateForm,
            onSave = { viewModel.saveForm { name -> "$name ($exampleSuffix)" } },
            onDismiss = viewModel::closeForm,
            onDelete = viewModel::deleteCar,
            onCatalog = viewModel::openCatalog,
        )
    }
    if (catalogOpen) CarCatalogDialog(viewModel::pickModel, viewModel::closeCatalog)
}

@Composable
private fun CarHeader(
    cars: List<Car>,
    current: Car,
    onSelect: (Long) -> Unit,
    onAdd: () -> Unit,
    onCatalog: () -> Unit,
    onEdit: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val unnamed = stringResource(R.string.my_car)

    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            Row(
                Modifier.clip(RoundedCornerShape(12.dp)).clickable { open = true }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IconCircle(painterResource(R.drawable.ic_car))
                Column(Modifier.weight(1f, fill = false)) {
                    Text(
                        current.name.ifBlank { unnamed },
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        stringResource(current.fuelType.label()),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                cars.forEach { car ->
                    DropdownMenuItem(
                        text = { Text(car.name.ifBlank { unnamed }) },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_car), contentDescription = null) },
                        onClick = {
                            open = false
                            onSelect(car.id)
                        },
                    )
                }
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.add_car)) },
                    leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    onClick = {
                        open = false
                        onAdd()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.catalog_example)) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    onClick = {
                        open = false
                        onCatalog()
                    },
                )
            }
        }
        IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, stringResource(R.string.car_settings)) }
    }
}

@Composable
private fun HeroCard(state: DashboardUiState) {
    val average = state.stats.averageLitersPer100Km
    val last = state.stats.lastLitersPer100Km

    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(HeroColors))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(stringResource(R.string.average_consumption), color = Color.White)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (average == null) "–" else formatNumber(average),
                style = MaterialTheme.typography.displayMedium,
                color = Color.White,
            )
            Text(
                stringResource(R.string.liters_per_100_unit),
                Modifier.padding(bottom = 8.dp),
                color = Color.White,
            )
        }
        val note = if (average == null || last == null) {
            stringResource(R.string.consumption_wait)
        } else {
            val text = when {
                abs(last - average) < 0.05 -> R.string.last_same
                last < average -> R.string.last_better
                else -> R.string.last_worse
            }
            stringResource(text, formatNumber(last))
        }
        Text(note, style = MaterialTheme.typography.bodyMedium, color = Color.White)

        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val monthTotal = state.months.lastOrNull()?.total ?: 0.0
            HeroStat(
                stringResource(R.string.this_month),
                stringResource(R.string.money_value, formatNumber(monthTotal, 0)),
                Modifier.weight(1f),
            )
            HeroStat(
                stringResource(R.string.cost_per_km),
                state.stats.costPerKm?.let { stringResource(R.string.money_value, formatNumber(it)) } ?: "–",
                Modifier.weight(1f),
            )
            HeroStat(
                stringResource(R.string.current_odometer),
                stringResource(R.string.km_value, formatNumber(state.overview.odometerKm)),
                Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun HeroStat(label: String, value: String, modifier: Modifier) {
    Column(
        modifier.background(Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp)).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1)
        Text(value, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 2)
    }
}

/** Жаңа пайдаланушыға арналған үш қадам. Бәрі орындалғанда карточка өзі жоғалады. */
@Composable
private fun StartCard(
    state: DashboardUiState,
    onCar: () -> Unit,
    onFuel: () -> Unit,
    onOil: () -> Unit,
    onDemo: () -> Unit,
) {
    SectionCard(stringResource(R.string.start_title)) {
        StartStep(1, stringResource(R.string.start_car), state.hasCar, onCar)
        StartStep(2, stringResource(R.string.start_fuel), state.hasFuel, onFuel)
        StartStep(3, stringResource(R.string.start_oil), state.hasOil, onOil)
        if (!state.hasFuel) {
            OutlinedButton(onClick = onDemo, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.catalog_example))
            }
            Text(
                stringResource(R.string.start_demo_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StartStep(number: Int, text: String, done: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(enabled = !done, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (done) {
            IconCircle(rememberVectorPainter(Icons.Filled.CheckCircle))
        } else {
            Box(
                Modifier.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(22.dp))
                    .padding(horizontal = 17.dp, vertical = 10.dp),
            ) {
                Text(number.toString(), color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
        Text(
            text,
            Modifier.weight(1f),
            color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun MaintenanceCard(works: List<MaintenanceItem>, onOpen: () -> Unit, onGranted: () -> Unit) {
    SectionCard(stringResource(R.string.maintenance_title)) {
        if (works.isEmpty()) {
            Text(stringResource(R.string.maintenance_none), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        works.forEach { MaintenanceRow(it) }
        NotificationWarning(onGranted)
        TextButton(onClick = onOpen) { Text(stringResource(R.string.open_service)) }
    }
}

/** Бір ТО жұмысы: белгіше, қалған мерзім және жолақ. Сервис экранында да қолданылады. */
@Composable
fun MaintenanceRow(item: MaintenanceItem) {
    val color = item.status.state.color()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        IconCircle(item.plan.type.icon(), color)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(item.plan.type.label()), style = MaterialTheme.typography.titleSmall)
            Text(item.status.text(), style = MaterialTheme.typography.bodySmall, color = color)
            LinearProgressIndicator(
                progress = { item.status.usedFraction },
                modifier = Modifier.fillMaxWidth(),
                color = color,
                trackColor = color.copy(alpha = 0.15f),
            )
        }
    }
}

@Composable
private fun NotificationWarning(onGranted: () -> Unit) {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(true) }
    // Пайдаланушы рұқсатты жүйе баптауында өзгертіп қайтуы мүмкін
    LifecycleResumeEffect(Unit) {
        enabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        onPauseOrDispose { }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        enabled = granted
        if (granted) onGranted()
    }
    if (enabled) return
    Text(
        stringResource(R.string.notifications_off),
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
    )
    if (Build.VERSION.SDK_INT >= 33) {
        OutlinedButton(onClick = { permission.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
            Text(stringResource(R.string.notifications_enable))
        }
    }
}

@Composable
private fun CarFormDialog(
    form: CarForm,
    onChange: (CarForm) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    onDelete: (Long) -> Unit,
    onCatalog: () -> Unit,
) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val title = if (form.id == 0L) R.string.new_car else R.string.car_settings
    FormDialog(stringResource(title), onSave, onDismiss) {
        OutlinedButton(onClick = onCatalog, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.catalog_pick))
        }
        FormField(form.name, { onChange(form.copy(name = it)) }, R.string.car_name)
        Text(stringResource(R.string.fuel_type), style = MaterialTheme.typography.labelLarge)
        ChipRow(FuelType.entries, form.fuelType, { stringResource(it.label()) }) {
            onChange(form.copy(fuelType = it))
        }
        FormField(
            form.odometer, { onChange(form.copy(odometer = it)) }, R.string.odometer,
            KeyboardType.Number, form.errors, setOf(InputError.ODOMETER),
        )
        FormField(
            form.engine, { onChange(form.copy(engine = it)) }, R.string.engine_volume,
            KeyboardType.Decimal, form.errors, setOf(InputError.ENGINE), hint = stringResource(R.string.engine_hint),
        )
        FormField(
            form.oil, { onChange(form.copy(oil = it)) }, R.string.oil_manual,
            KeyboardType.Decimal, form.errors, setOf(InputError.OIL), hint = stringResource(R.string.oil_manual_hint),
        )
        if (form.id == 0L) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.example_switch))
                    Text(
                        stringResource(R.string.example_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = form.withExample, onCheckedChange = { onChange(form.copy(withExample = it)) })
            }
        }
        if (form.id != 0L) {
            TextButton(onClick = { confirmDelete = true }) {
                Text(stringResource(R.string.delete_car), color = MaterialTheme.colorScheme.error)
            }
        }
    }
    if (confirmDelete) {
        DeleteDialog(
            onConfirm = { onDelete(form.id) },
            onDismiss = { confirmDelete = false },
            title = R.string.delete_car_question,
            text = R.string.delete_car_warning,
        )
    }
}
