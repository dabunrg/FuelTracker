package kz.fueltracker.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kz.fueltracker.R
import kz.fueltracker.data.local.FuelPrice
import kz.fueltracker.data.repository.RefreshResult

@Composable
fun PricesScreen(viewModel: PricesViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.prices_title),
                Modifier.weight(1f),
                style = MaterialTheme.typography.headlineSmall,
            )
            IconButton(onClick = viewModel::refresh, enabled = !state.refreshing) {
                Icon(Icons.Filled.Refresh, stringResource(R.string.refresh))
            }
        }
        if (state.refreshing) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.error?.let { ErrorCard(it, hasCache = state.prices.isNotEmpty(), onRetry = viewModel::refresh) }

        if (state.prices.isEmpty()) {
            if (!state.refreshing) Text(stringResource(R.string.prices_empty))
        } else {
            SmallText(stringResource(R.string.prices_pick))
            state.prices.forEach {
                PriceCard(it, isSelected = it.fuelType == state.selected, onClick = { viewModel.pick(it.fuelType) })
            }
            val fuelName = stringResource(state.selected.label())
            SectionCard(stringResource(R.string.price_history, fuelName)) {
                if (state.history.size >= 2) {
                    LineChart(state.history)
                } else {
                    Text(
                        stringResource(R.string.price_history_wait),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (state.paid.size >= 2 && state.paid.first().day < state.paid.last().day) {
                SectionCard(stringResource(R.string.paid_history)) {
                    LineChart(state.paid, MaterialTheme.colorScheme.tertiary)
                }
            }
            val newest = state.prices.maxBy { it.savedAtMillis }
            Text(
                stringResource(R.string.prices_saved_at, formatTime(newest.savedAtMillis)),
                style = MaterialTheme.typography.bodySmall,
            )
            val threeDays = 3 * 24 * 60 * 60 * 1000L
            if (System.currentTimeMillis() - newest.savedAtMillis > threeDays) {
                Text(stringResource(R.string.prices_old), color = MaterialTheme.colorScheme.error)
            }
            if (newest.sourceUpdatedAt.length >= 10) {
                Text(
                    stringResource(R.string.prices_source_at, newest.sourceUpdatedAt.take(10)),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            // CC BY 4.0 лицензиясы дереккөзге сілтемені талап етеді
            TextButton(onClick = { uriHandler.openUri("https://openvan.camp/en/tools/fuel-prices") }) {
                Text(stringResource(R.string.prices_attribution))
            }
        }
    }
}

private fun formatTime(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(appLocale))

@StringRes
private fun RefreshResult.message(): Int = when (this) {
    RefreshResult.NO_INTERNET -> R.string.error_no_internet
    RefreshResult.TIMEOUT -> R.string.error_timeout
    RefreshResult.SERVER_ERROR -> R.string.error_server
    RefreshResult.BAD_RESPONSE, RefreshResult.SUCCESS -> R.string.error_bad_response
}

@Composable
private fun ErrorCard(error: RefreshResult, hasCache: Boolean, onRetry: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(error.message()))
            if (hasCache) Text(stringResource(R.string.showing_cache))
            TextButton(onClick = onRetry) { Text(stringResource(R.string.refresh)) }
        }
    }
}

@Composable
private fun PriceCard(price: FuelPrice, isSelected: Boolean, onClick: () -> Unit) {
    val colors = if (isSelected) {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    } else {
        CardDefaults.cardColors()
    }
    Card(onClick = onClick, colors = colors, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconCircle(painterResource(R.drawable.ic_fuel))
            Text(
                stringResource(price.fuelType.label()),
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )
            Column(horizontalAlignment = Alignment.End) {
                val symbol = if (price.currency == "KZT") "₸" else price.currency
                Text("${formatNumber(price.price)} $symbol", style = MaterialTheme.typography.titleLarge)
                price.change?.let {
                    // Бағаның өсуі жүргізуші үшін жаман жаңалық, сондықтан қызыл
                    Text(
                        "%+.1f %s".format(appLocale, it, symbol),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (it > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}
