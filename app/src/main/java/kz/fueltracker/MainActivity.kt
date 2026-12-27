package kz.fueltracker

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import java.util.Locale
import kz.fueltracker.ui.AppRoot
import kz.fueltracker.ui.FuelTrackerTheme
import kz.fueltracker.ui.appLocale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val prefs = getSharedPreferences("ui_prefs", Context.MODE_PRIVATE)
        val savedLang = prefs.getString("app_lang", null)
        if (savedLang != null) {
            applyLocale(savedLang)
        }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        appLocale = Locale.forLanguageTag(getString(R.string.locale_tag))
        val container = (application as FuelTrackerApp).container

        setContent {
            val systemDark = isSystemInDarkTheme()
            var isDark by remember {
                mutableStateOf(
                    when (prefs.getString("theme_mode", null)) {
                        "dark" -> true
                        "light" -> false
                        else -> systemDark
                    }
                )
            }

            FuelTrackerTheme(darkTheme = isDark) {
                AppRoot(
                    container = container,
                    isDarkTheme = isDark,
                    onToggleTheme = {
                        isDark = !isDark
                        prefs.edit().putString("theme_mode", if (isDark) "dark" else "light").apply()
                    },
                    onToggleLanguage = { targetLang ->
                        prefs.edit().putString("app_lang", targetLang).apply()
                        recreate()
                    },
                )
            }
        }
    }

    private fun applyLocale(langTag: String) {
        val locale = Locale.forLanguageTag(langTag)
        Locale.setDefault(locale)
        val config = Configuration(resources.configuration)
        config.setLocale(locale)
        @Suppress("DEPRECATION")
        resources.updateConfiguration(config, resources.displayMetrics)
    }
}
