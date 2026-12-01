package com.coachbiomedico.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.coachbiomedico.app.core.security.SecureSettingsStore
import com.coachbiomedico.app.domain.model.AppThemePalette
import com.coachbiomedico.app.ui.chat.ChatScreen
import com.coachbiomedico.app.ui.health.HealthScreen
import com.coachbiomedico.app.ui.labs.LabsScreen
import com.coachbiomedico.app.ui.settings.SettingsScreen
import com.coachbiomedico.app.ui.theme.CoachBiomedicoTheme
import dagger.hilt.android.AndroidEntryPoint
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import javax.inject.Inject

private enum class CoachTab(val labelRes: Int, val icon: ImageVector) {
    CHAT(R.string.tab_chat, Icons.AutoMirrored.Filled.Chat),
    LABS(R.string.tab_labs, Icons.Default.Biotech),
    HEALTH(R.string.tab_health, Icons.Default.Favorite),
    SETTINGS(R.string.tab_settings, Icons.Default.Settings)
}

@OptIn(ExperimentalLayoutApi::class)
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var secureSettingsStore: SecureSettingsStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val palette by secureSettingsStore.observeThemePalette()
                .collectAsStateWithLifecycle(initialValue = AppThemePalette.OCEAN_BLUE)
            CoachBiomedicoTheme(palette = palette) {
                var currentTab by rememberSaveable { mutableStateOf(CoachTab.CHAT) }
                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            CoachTab.entries.forEach { tab ->
                                val label = stringResource(tab.labelRes)
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = label) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding)
                            .imePadding()
                    ) {
                        when (currentTab) {
                            CoachTab.CHAT -> ChatScreen()
                            CoachTab.LABS -> LabsScreen()
                            CoachTab.HEALTH -> HealthScreen()
                            CoachTab.SETTINGS -> SettingsScreen()
                        }
                    }
                }
            }
        }
    }
}
