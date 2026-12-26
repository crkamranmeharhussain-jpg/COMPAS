package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.security.configureAppCheck
import com.example.ui.screens.AboutTeamScreen
import com.example.ui.screens.AddSuspectScreen
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CompasCardsScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.SecurityOsintScreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanContainer
import com.example.ui.theme.ProjectCompasTheme
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidNavy
import com.example.ui.viewmodel.CompasTab
import com.example.ui.viewmodel.CompasViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch Intent BEFORE any UI or ViewModel creation.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            ProjectCompasTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = VoidNavy) {
                    ProjectCompasApp()
                }
            }
        }
    }
}

private data class NavDestination(
    val tab: CompasTab,
    val labelRes: Int,
    val icon: ImageVector
)

private val NAV_DESTINATIONS = listOf(
    NavDestination(CompasTab.COMMAND, R.string.nav_command, Icons.Rounded.Dashboard),
    NavDestination(CompasTab.INTAKE, R.string.nav_intake, Icons.Rounded.AddCircle),
    NavDestination(CompasTab.CARDS, R.string.nav_cards, Icons.Rounded.GridView),
    NavDestination(CompasTab.ASSIST, R.string.nav_assist, Icons.Rounded.Mic),
    NavDestination(CompasTab.OSINT, R.string.nav_security, Icons.Rounded.Hub),
    NavDestination(CompasTab.ALPHA, R.string.nav_team, Icons.Rounded.Groups)
)

@Composable
fun ProjectCompasApp(viewModel: CompasViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    if (uiState.activeOperator == null) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = VoidNavy
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                AuthScreen(
                    uiState = uiState,
                    onSetMode = viewModel::setAuthMode,
                    onLogin = viewModel::login,
                    onRegister = viewModel::register,
                    onReplayBriefing = viewModel::triggerOpeningBriefing,
                    onStopAudio = viewModel::stopAudio,
                    onToggleMute = viewModel::toggleVoicePlayback
                )
            }
        }
        return
    }

    // Return to Command Center on system Back from secondary tabs
    BackHandler(enabled = uiState.currentTab != CompasTab.COMMAND) {
        viewModel.navigateTo(CompasTab.COMMAND)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = VoidNavy,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = SurfaceDark,
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        NAV_DESTINATIONS.forEach { dest ->
                            val selected = uiState.currentTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = dest.icon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricCyanContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag("nav_${dest.tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = SurfaceDark) {
                        NAV_DESTINATIONS.forEach { dest ->
                            val selected = uiState.currentTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(dest.tab) },
                                icon = { Icon(dest.icon, contentDescription = stringResource(dest.labelRes)) },
                                label = { Text(stringResource(dest.labelRes), style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("rail_${dest.tab.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (uiState.currentTab) {
                        CompasTab.COMMAND -> HomeDashboardScreen(
                            uiState = uiState,
                            onNavigate = viewModel::navigateTo,
                            onOpenSuspect = { suspect ->
                                viewModel.selectSuspectDetail(suspect)
                                viewModel.navigateTo(CompasTab.CARDS)
                            },
                            onReplayBriefing = viewModel::triggerOpeningBriefing,
                            onStopAudio = viewModel::stopAudio,
                            onToggleMute = viewModel::toggleVoicePlayback,
                            onLogout = viewModel::logout
                        )

                        CompasTab.INTAKE -> AddSuspectScreen(
                            uiState = uiState,
                            onPickImage = viewModel::analyzePickedImage,
                            onThresholdChange = viewModel::updateDHashThreshold,
                            onEvaluateFir = viewModel::evaluateFirLive,
                            onEvaluateOpi = viewModel::evaluateOpiPreview,
                            onSaveSuspect = viewModel::saveSuspectRecord
                        )

                        CompasTab.CARDS -> CompasCardsScreen(
                            uiState = uiState,
                            onSelectFilter = viewModel::setCardFilter,
                            onOpenDetail = viewModel::selectSuspectDetail
                        )

                        CompasTab.ASSIST -> AiAssistantScreen(
                            uiState = uiState,
                            onSelectPersona = viewModel::selectPersona,
                            onSendMessage = viewModel::sendChatMessage,
                            onStartVoice = viewModel::startVoiceCapture,
                            onToggleVoicePlayback = viewModel::toggleVoicePlayback,
                            onSpeakMessage = viewModel::speakMessage,
                            onStopAudio = viewModel::stopAudio,
                            onDismissError = viewModel::dismissAiError,
                            onToggleLearning = viewModel::toggleSelfLearningMode,
                            onEditStaged = viewModel::editStagedMemory,
                            onDeleteStaged = viewModel::deleteStagedMemory,
                            onDeleteCommitted = viewModel::deleteCommittedMemory,
                            onBuildJsonl = viewModel::buildJsonlExport,
                            onClearJsonl = viewModel::clearJsonlPreview
                        )

                        CompasTab.OSINT -> SecurityOsintScreen(
                            uiState = uiState,
                            onAddEdge = viewModel::addOsintEdge,
                            onRunBfs = viewModel::runBfsPath,
                            onVerifyAudit = viewModel::verifyAuditChain,
                            onSimulateTamper = viewModel::simulateAuditTamper,
                            onEmergencyWipe = viewModel::executeEmergencyWipe,
                            onRestoreDemo = viewModel::restoreDemoRecordsAfterWipe
                        )

                        CompasTab.ALPHA -> AboutTeamScreen(
                            uiState = uiState,
                            onSetInstructorPhoto = viewModel::setInstructorPhoto
                        )
                    }
                }
            }
        }
    }
}
