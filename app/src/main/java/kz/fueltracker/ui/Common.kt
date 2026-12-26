package kz.fueltracker.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.util.concurrent.TimeUnit
import kz.fueltracker.R
import kz.fueltracker.data.local.FuelType
import kz.fueltracker.data.local.ServiceType
import kz.fueltracker.domain.DueState
import kz.fueltracker.domain.DueStatus
import kz.fueltracker.domain.InputError

@StringRes
fun FuelType.label(): Int = when (this) {
    FuelType.AI_92 -> R.string.fuel_ai92
    FuelType.AI_95 -> R.string.fuel_ai95
    FuelType.AI_98 -> R.string.fuel_ai98
    FuelType.DIESEL -> R.string.fuel_diesel
    FuelType.LPG -> R.string.fuel_lpg
}

@StringRes
fun ServiceType.label(): Int = when (this) {
    ServiceType.OIL -> R.string.service_oil
    ServiceType.FILTERS -> R.string.service_filters
    ServiceType.BRAKES -> R.string.service_brakes
    ServiceType.SPARK_PLUGS -> R.string.service_spark_plugs
    ServiceType.COOLANT -> R.string.service_coolant
    ServiceType.TIRES -> R.string.service_tires
    ServiceType.BATTERY -> R.string.service_battery
    ServiceType.INSPECTION -> R.string.service_inspection
    ServiceType.OTHER -> R.string.service_other
}

@Composable
fun ServiceType.icon(): Painter = when (this) {
    ServiceType.OIL, ServiceType.COOLANT -> painterResource(R.drawable.ic_oil)
    ServiceType.INSPECTION -> rememberVectorPainter(Icons.Filled.DateRange)
    else -> rememberVectorPainter(Icons.Filled.Build)
}

@StringRes
fun InputError.message(): Int = when (this) {
    InputError.ODOMETER -> R.string.error_odometer
    InputError.ODOMETER_ORDER -> R.string.error_odometer_order
    InputError.LITERS -> R.string.error_liters
    InputError.PRICE -> R.string.error_price
    InputError.COST -> R.string.error_cost
    InputError.FUTURE_DATE -> R.string.error_future_date
    InputError.INTERVAL -> R.string.error_interval
    InputError.ENGINE -> R.string.error_engine
    InputError.OIL -> R.string.error_oil
}

/** «Қалды: 1 200 км немесе 45 күн» */
@Composable
fun DueStatus.text(): String {
    val km = remainingKm?.let { stringResource(R.string.km_value, formatNumber(it)) }
    val days = remainingDays?.let { stringResource(R.string.days_value, it.toString()) }
    val left = listOfNotNull(km, days).joinToString(stringResource(R.string.or_word))
    return when (state) {
        DueState.NO_DATA -> stringResource(R.string.due_no_data)
        DueState.OK -> stringResource(R.string.due_ok, left)
        DueState.SOON -> stringResource(R.string.due_soon, left)
        DueState.OVERDUE -> stringResource(R.string.due_overdue)
    }
}

@Composable
fun DueState.color(): Color = when (this) {
    DueState.OVERDUE -> MaterialTheme.colorScheme.error
    DueState.SOON -> MaterialTheme.colorScheme.secondary
    DueState.OK -> MaterialTheme.colorScheme.primary
    DueState.NO_DATA -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
fun IconCircle(painter: Painter, tint: Color = MaterialTheme.colorScheme.primary) {
    Box(
        Modifier.size(44.dp).background(tint.copy(alpha = 0.14f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painter, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
    }
}

/** Бос экран: не үшін керегін айтады және бірінші қадамның батырмасын береді. */
@Composable
fun EmptyState(painter: Painter, title: String, text: String, action: String, onAction: () -> Unit, modifier: Modifier) {
    Column(
        modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(88.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painter, null, Modifier.size(44.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Button(onClick = onAction) { Text(action) }
    }
}

/** Барлық формаға ортақ терезе. */
@Composable
fun FormDialog(
    title: String,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = content,
            )
        },
        confirmButton = { Button(onClick = onSave) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** [errors] ішінде [shown] қателерінің бірі болса, өріс астында көмек мәтіннің орнына сол шығады. */
@Composable
fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    @StringRes label: Int,
    keyboardType: KeyboardType = KeyboardType.Text,
    errors: Set<InputError> = emptySet(),
    shown: Set<InputError> = emptySet(),
    hint: String? = null,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    val error = errors.firstOrNull { it in shown }
    val support = if (error != null) stringResource(error.message()) else hint
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(label), maxLines = 1) },
        singleLine = true,
        isError = error != null,
        supportingText = if (support == null) null else ({ Text(support) }),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier,
    )
}

@Composable
fun <T> ChipRow(options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            FilterChip(
                selected = option == selected,
                onClick = { onSelect(option) },
                label = { Text(label(option)) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(epochDay: Long, isError: Boolean, onChange: (Long) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.date, formatDate(epochDay)))
    }
    if (isError) {
        Text(
            stringResource(R.string.error_future_date),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
        )
    }
    if (open) {
        // DatePicker UTC түн ортасын береді, сондықтан epochDay-ге дәл бөлінеді
        val state = rememberDatePickerState(initialSelectedDateMillis = TimeUnit.DAYS.toMillis(epochDay))
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onChange(TimeUnit.MILLISECONDS.toDays(it)) }
                    open = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { open = false }) { Text(stringResource(R.string.cancel)) }
            },
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
fun DeleteDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    @StringRes title: Int = R.string.delete_question,
    @StringRes text: Int = R.string.delete_warning,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = { Text(stringResource(text)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
