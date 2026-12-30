package com.example

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.boardverse.app.ui.BoardVerseViewModel
import com.boardverse.app.ui.navigation.BoardVerseNavHost
import com.boardverse.app.ui.theme.BoardVerseTheme
import java.util.Locale

class MainActivity : ComponentActivity() {

    private var boardVerseViewModel: BoardVerseViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: BoardVerseViewModel = viewModel()
            boardVerseViewModel = vm
            val settings by vm.settings.collectAsStateWithLifecycle()

            val baseContext = LocalContext.current
            val baseConfig = LocalConfiguration.current
            val localizedTuple = remember(settings.languageCode, baseConfig) {
                val locale = Locale.forLanguageTag(settings.languageCode)
                Locale.setDefault(locale)
                val config = Configuration(baseConfig).apply { setLocale(locale) }
                val ctx = baseContext.createConfigurationContext(config)
                config to ctx
            }

            CompositionLocalProvider(
                LocalConfiguration provides localizedTuple.first,
                LocalContext provides localizedTuple.second
            ) {
                BoardVerseTheme(darkTheme = settings.darkThemeEnabled) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        BoardVerseNavHost(viewModel = vm)
                    }
                }
            }
        }
    }

    override fun onPause() {
        boardVerseViewModel?.soundManager?.pauseMusic()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        val vm = boardVerseViewModel
        if (vm != null && vm.settings.value.backgroundMusicEnabled) {
            vm.soundManager.startMusic()
        }
    }
}
