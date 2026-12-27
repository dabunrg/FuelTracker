package kz.fueltracker.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import kz.fueltracker.R
import kz.fueltracker.data.local.Car
import kz.fueltracker.data.local.FuelType
import kz.fueltracker.data.repository.MaintenanceItem
import kz.fueltracker.domain.InputError

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    onToggleLanguage: (String) -> Unit = {},
    onOpenFuel: () -> Unit,
    onOpenService: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    val catalogOpen by viewModel.catalogOpen.collectAsStateWithLifecycle()
    val exampleSuffix = stringResource(R.string.example_suffix)
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var expensesY by remember { mutableIntStateOf(0) }

    if (state.loading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    Scaffold(
        topBar = {
            DashboardTopBar(
                state = state,
                cars = state.cars,
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                onToggleLanguage = onToggleLanguage,
                onSelectCar = viewModel::selectCar,
                onAddCar = viewModel::addCar,
                onDemoFleet = viewModel::addDemoFleet,
                onEditCar = viewModel::editCar,
                onCheckReminders = viewModel::checkReminders,
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            QuickActionGrid(
                onOpenFuel = onOpenFuel,
                onOpenService = onOpenService,
                onOpenExpenses = { scope.launch { scrollState.animateScrollTo(expensesY) } },
            )
            MainInfoCard(state)
            if (state.showStart) {
                OnboardingSection(
                    state = state,
                    onCar = viewModel::editCar,
                    onFuel = onOpenFuel,
                    onOil = onOpenService,
                    onDemo = viewModel::openCatalog,
                    onDemoFleet = viewModel::addDemoFleet,
                )
            }
            MaintenanceCard(state.nextWorks, onOpenService, viewModel::checkReminders)

            Box(Modifier.onGloballyPositioned { expensesY = it.positionInParent().y.toInt() }) {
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
            }
            val points = state.stats.segments.map { ChartPoint(it.endEpochDay, it.litersPer100Km) }
                .sortedBy { it.day }.takeLast(12)
            if (points.size >= 2 && points.first().day < points.last().day) {
                SectionCard(stringResource(R.string.consumption_chart)) { LineChart(points) }
            }
        }
    }

    form?.let {
        CarFormDialog(
            form = it,
            onChange = viewModel::updateForm,
            onSave = { viewModel.saveForm { name -> "$name ($exampleSuffix)" } },
            onDismiss = viewModel::closeForm,
            onDelete = viewModel::deleteCar,
        )
    }
    if (catalogOpen) CarCatalogDialog(viewModel::pickModel, viewModel::closeCatalog)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardTopBar(
    state: DashboardUiState,
    cars: List<Car>,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onToggleLanguage: (String) -> Unit,
    onSelectCar: (Long) -> Unit,
    onAddCar: () -> Unit,
    onDemoFleet: () -> Unit,
    onEditCar: () -> Unit,
    onCheckReminders: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val current = state.overview.car
    val unnamed = stringResource(R.string.my_car)
    val carName = current.name.ifBlank { unnamed }
    val isRu = stringResource(R.string.locale_tag) == "ru"

    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                        .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_car),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Row(
                        modifier = Modifier.clickable { open = true },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            carName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                    }
                    val fuelLabel = stringResource(current.fuelType.label())
                    val odoText = stringResource(R.string.km_value, formatNumber(state.overview.odometerKm))
                    Text(
                        text = "$fuelLabel • $odoText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                        cars.forEach { car ->
                            DropdownMenuItem(
                                text = { Text(car.name.ifBlank { unnamed }) },
                                leadingIcon = { Icon(painterResource(R.drawable.ic_car), contentDescription = null) },
                                onClick = {
                                    open = false
                                    onSelectCar(car.id)
                                }
                            )
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.add_car)) },
                            leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                            onClick = {
                                open = false
                                onAddCar()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.demo_fleet_btn)) },
                            leadingIcon = { Icon(painterResource(R.drawable.ic_car), contentDescription = null) },
                            onClick = {
                                open = false
                                onDemoFleet()
                            }
                        )
                    }
                }
            }
        },
        actions = {
            LanguagePill(isRu = isRu, onToggle = { onToggleLanguage(if (isRu) "kk" else "ru") })
            Spacer(Modifier.width(6.dp))
            ThemePill(isDarkTheme = isDarkTheme, onToggle = onToggleTheme)
            IconButton(onClick = onEditCar, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.car_settings), modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onCheckReminders, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    )
}

@Composable
private fun LanguagePill(isRu: Boolean, onToggle: () -> Unit) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "KZ",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (!isRu) FontWeight.Bold else FontWeight.Normal,
                color = if (!isRu) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("|", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "RU",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isRu) FontWeight.Bold else FontWeight.Normal,
                color = if (isRu) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ThemePill(isDarkTheme: Boolean, onToggle: () -> Unit) {
    val thumbOffset by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (isDarkTheme) 26.dp else 0.dp,
        label = "themeThumb",
    )
    val trackColor = if (isDarkTheme) Color(0xFF22344D) else Color(0xFF2D4363)
    val borderColor = if (isDarkTheme) Color(0xFF475569) else Color(0xFFCBD5E1)

    Box(
        modifier = Modifier
            .size(width = 56.dp, height = 28.dp)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
            .border(2.dp, borderColor, RoundedCornerShape(50))
            .clickable(onClick = onToggle)
            .padding(2.dp),
    ) {
        Box(
            modifier = Modifier
                .padding(start = thumbOffset)
                .size(width = 26.dp, height = 24.dp)
                .clip(RoundedCornerShape(50))
                .background(if (isDarkTheme) Color(0xFF0F172A) else Color.White),
        )
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(Modifier.size(26.dp), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.Canvas(Modifier.size(16.dp)) {
                    val c = center
                    val sunColor = Color(0xFFFBBF24)
                    drawCircle(sunColor, radius = size.minDimension * 0.24f, center = c)
                    val inner = size.minDimension * 0.34f
                    val outer = size.minDimension * 0.48f
                    for (i in 0 until 8) {
                        val angle = Math.toRadians(i * 45.0)
                        val dx = kotlin.math.cos(angle).toFloat()
                        val dy = kotlin.math.sin(angle).toFloat()
                        drawLine(
                            color = sunColor,
                            start = androidx.compose.ui.geometry.Offset(c.x + dx * inner, c.y + dy * inner),
                            end = androidx.compose.ui.geometry.Offset(c.x + dx * outer, c.y + dy * outer),
                            strokeWidth = 1.6.dp.toPx(),
                            cap = androidx.compose.ui.graphics.StrokeCap.Round,
                        )
                    }
                }
            }
            Box(Modifier.size(26.dp), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.Canvas(Modifier.size(15.dp)) {
                    val moonColor = if (isDarkTheme) Color(0xFFE2E8F0) else Color(0xFFCBD5E1)
                    val r = size.minDimension * 0.38f
                    val moonPath = androidx.compose.ui.graphics.Path().apply {
                        addOval(androidx.compose.ui.geometry.Rect(center.x - r, center.y - r, center.x + r, center.y + r))
                    }
                    val cutPath = androidx.compose.ui.graphics.Path().apply {
                        addOval(androidx.compose.ui.geometry.Rect(center.x - r * 0.35f, center.y - r * 1.15f, center.x + r * 1.25f, center.y + r * 0.45f))
                    }
                    val crescent = androidx.compose.ui.graphics.Path.combine(
                        androidx.compose.ui.graphics.PathOperation.Difference,
                        moonPath,
                        cutPath,
                    )
                    drawPath(crescent, color = moonColor)
                    drawCircle(moonColor, radius = 1.1.dp.toPx(), center = androidx.compose.ui.geometry.Offset(size.width * 0.78f, size.height * 0.25f))
                    drawCircle(moonColor, radius = 0.8.dp.toPx(), center = androidx.compose.ui.geometry.Offset(size.width * 0.84f, size.height * 0.45f))
                }
            }
        }
    }
}

@Composable
fun QuickActionGrid(onOpenFuel: () -> Unit, onOpenService: () -> Unit, onOpenExpenses: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            QuickActionButton(
                title = stringResource(R.string.quick_fuel),
                icon = painterResource(R.drawable.ic_fuel),
                color = Color(0xFF14B8A6),
                onClick = onOpenFuel,
                modifier = Modifier.weight(1f)
            )
            QuickActionButton(
                title = stringResource(R.string.quick_oil),
                icon = painterResource(R.drawable.ic_oil),
                color = Color(0xFFF59E0B),
                onClick = onOpenService,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            QuickActionButton(
                title = stringResource(R.string.quick_service),
                icon = rememberVectorPainter(Icons.Filled.Build),
                color = Color(0xFF0EA5E9),
                onClick = onOpenService,
                modifier = Modifier.weight(1f)
            )
            QuickActionButton(
                title = stringResource(R.string.quick_expenses),
                icon = painterResource(R.drawable.ic_prices),
                color = Color(0xFF3B82F6),
                onClick = onOpenExpenses,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun QuickActionButton(title: String, icon: Painter, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(color.copy(alpha = 0.16f), shape = RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = color, modifier = Modifier.size(22.dp))
            }
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun MainInfoCard(state: DashboardUiState) {
    val average = state.stats.averageLitersPer100Km
    val unit = stringResource(R.string.liters_per_100_unit)
    val averageText = if (average == null) "— $unit" else "${formatNumber(average)} $unit"
    val subtitleText = if (average == null) {
        stringResource(R.string.consumption_wait)
    } else {
        stringResource(R.string.consumption_based_on)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.average_consumption),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                )
                Icon(
                    Icons.Filled.Info,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    averageText,
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val monthTotal = state.months.lastOrNull()?.total ?: 0.0
                val costPerKm = state.stats.costPerKm
                StatChip(
                    title = stringResource(R.string.this_month),
                    value = stringResource(R.string.money_value, formatNumber(monthTotal, 0)),
                    modifier = Modifier.weight(1f),
                )
                StatChip(
                    title = stringResource(R.string.cost_per_km),
                    value = if (costPerKm == null) "— ₸" else stringResource(R.string.money_value, formatNumber(costPerKm)),
                    modifier = Modifier.weight(1f),
                )
                StatChip(
                    title = stringResource(R.string.current_odometer),
                    value = stringResource(R.string.km_value, formatNumber(state.overview.odometerKm)),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun StatChip(title: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                value,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun OnboardingSection(
    state: DashboardUiState,
    onCar: () -> Unit,
    onFuel: () -> Unit,
    onOil: () -> Unit,
    onDemo: () -> Unit,
    onDemoFleet: () -> Unit,
) {
    val stepsCompleted = listOf(state.hasCar, state.hasFuel, state.hasOil).count { it }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.start_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                stringResource(R.string.onboarding_progress, stepsCompleted, 3),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        OnboardingStep(
            stepNumber = 1,
            title = stringResource(R.string.start_car),
            isCompleted = state.hasCar,
            onClick = onCar
        )
        OnboardingStep(
            stepNumber = 2,
            title = stringResource(R.string.start_fuel),
            isCompleted = state.hasFuel,
            onClick = onFuel
        )
        OnboardingStep(
            stepNumber = 3,
            title = stringResource(R.string.start_oil),
            isCompleted = state.hasOil,
            onClick = onOil
        )

        if (!state.hasFuel && state.cars.size <= 1) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                OutlinedButton(
                    onClick = onDemo,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                ) {
                    Text(stringResource(R.string.start_demo), fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = onDemoFleet, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.demo_fleet_btn))
                }
                Text(
                    stringResource(R.string.start_demo_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
        }
    }
}

@Composable
fun OnboardingStep(stepNumber: Int, title: String, isCompleted: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(enabled = !isCompleted, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isCompleted) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                } else {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "$stepNumber",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (isCompleted) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!isCompleted) {
                Spacer(Modifier.width(8.dp))
                Surface(
                    onClick = onClick,
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text(
                        stringResource(R.string.add_short),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        maxLines = 1,
                    )
                }
            }
        }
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
) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val title = if (form.id == 0L) R.string.new_car else R.string.car_settings
    FormDialog(stringResource(title), onSave, onDismiss) {
        FormField(form.name, { onChange(form.copy(name = it)) }, R.string.car_name)
        Text(stringResource(R.string.fuel_type), style = MaterialTheme.typography.labelLarge)
        ChipRow(FuelType.entries, form.fuelType, { stringResource(it.label()) }) {
            onChange(form.copy(fuelType = it))
        }
        FormField(
            form.odometer, { onChange(form.copy(odometer = it)) }, R.string.odometer,
            KeyboardType.Number, form.errors, setOf(InputError.ODOMETER),
        )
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
