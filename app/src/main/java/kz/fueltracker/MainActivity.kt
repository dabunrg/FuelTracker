package kz.fueltracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import java.util.Locale
import kz.fueltracker.ui.AppRoot
import kz.fueltracker.ui.FuelTrackerTheme
import kz.fueltracker.ui.appLocale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        appLocale = Locale.forLanguageTag(getString(R.string.locale_tag))
        val container = (application as FuelTrackerApp).container
        setContent {
            FuelTrackerTheme {
                AppRoot(container)
            }
        }
    }
}
