package news.aipop.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import news.aipop.studio.data.GrossingApp
import news.aipop.studio.data.GlobalSignalsBundle
import news.aipop.studio.ui.screens.CreativeLabScreen
import news.aipop.studio.ui.screens.EconomicsScreen
import news.aipop.studio.ui.screens.GrossingScreen
import news.aipop.studio.ui.screens.RadarScreen
import news.aipop.studio.ui.screens.ShortlistScreen
import news.aipop.studio.ui.theme.StudioTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: MainViewModel = viewModel()
            val state by vm.uiState.collectAsState()
            StudioTheme(darkTheme = state.darkTheme) {
                StudioAppShell(
                    state = state,
                    onSelectTab = vm::selectTab,
                    onToggleTheme = vm::toggleTheme,
                    onRefresh = vm::refreshAllLive,
                    onToggleSave = vm::toggleSaveOpportunity,
                    onClearShortlist = vm::clearShortlist,
                    onApplyPreset = vm::applyCalcPresetAndJump,
                    onModeChange = vm::updateCalcMode,
                    onChannelChange = vm::updatePaymentChannel,
                    onUpdateMultimodal = vm::updateMultimodalParams,
                    onUpdateToken = vm::updateTokenParams,
                    onUpdateOpc = vm::updateOpcParams,
                    onSetDims = vm::setLabDimensions,
                    onSetVideo = vm::setVideoParams,
                    onPickGalleryUri = vm::inspectGalleryPhoto,
                    onLoadSamplePhoto = vm::loadStudioSamplePhoto,
                    onUpdateWorkflowJson = vm::updateWorkflowJson,
                    onImportJsonUri = vm::importWorkflowJsonUri
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioAppShell(
    state: StudioUiState,
    onSelectTab: (AppTab) -> Unit,
    onToggleTheme: () -> Unit,
    onRefresh: () -> Unit,
    onToggleSave: (news.aipop.studio.data.SavedOpportunity) -> Unit,
    onClearShortlist: () -> Unit,
    onApplyPreset: (news.aipop.studio.data.CalcPreset, Boolean) -> Unit,
    onModeChange: (String) -> Unit,
    onChannelChange: (news.aipop.studio.domain.PaymentChannel) -> Unit,
    onUpdateMultimodal: (Double?, Int?, Double?) -> Unit,
    onUpdateToken: (Int?, Int?, Int?, Int?, Double?) -> Unit,
    onUpdateOpc: (Int?, Double?, Double?) -> Unit,
    onSetDims: (Int, Int) -> Unit,
    onSetVideo: (Double?, Int?) -> Unit,
    onPickGalleryUri: (android.net.Uri) -> Unit,
    onLoadSamplePhoto: () -> Unit,
    onUpdateWorkflowJson: (String) -> Unit,
    onImportJsonUri: (android.net.Uri) -> Unit
) {
    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    title = {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "AIPOP × AIHAHA ",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 17.sp
                                )
                                Text(
                                    text = "✳",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                )
                            }
                            Text(
                                text = state.syncStatusText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = onRefresh) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "同步最新数据")
                        }
                        IconButton(onClick = onToggleTheme) {
                            Icon(
                                imageVector = if (state.darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = "切换暖纸/暗房主题"
                            )
                        }
                    }
                )
                if (state.isRefreshing) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                AppTab.entries.forEach { tab ->
                    val icon = when (tab) {
                        AppTab.GROSSING -> Icons.Outlined.AttachMoney
                        AppTab.RADAR -> Icons.Outlined.Security
                        AppTab.ECONOMICS -> Icons.Outlined.Calculate
                        AppTab.LAB -> Icons.Outlined.Palette
                        AppTab.SHORTLIST -> Icons.Outlined.BookmarkBorder
                    }
                    NavigationBarItem(
                        selected = state.currentTab == tab,
                        onClick = { onSelectTab(tab) },
                        icon = {
                            if (tab == AppTab.SHORTLIST && state.shortlist.isNotEmpty()) {
                                BadgedBox(badge = { Badge { Text(state.shortlist.size.toString()) } }) {
                                    Icon(icon, contentDescription = tab.title)
                                }
                            } else {
                                Icon(icon, contentDescription = tab.title)
                            }
                        },
                        label = { Text(tab.title, fontSize = 11.sp) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (state.currentTab) {
                AppTab.GROSSING -> GrossingScreen(
                    state = state,
                    onApplyPreset = onApplyPreset,
                    onToggleSave = onToggleSave
                )
                AppTab.RADAR -> RadarScreen(
                    state = state,
                    onToggleSave = onToggleSave
                )
                AppTab.ECONOMICS -> EconomicsScreen(
                    state = state,
                    onModeChange = onModeChange,
                    onChannelChange = onChannelChange,
                    onUpdateMultimodal = onUpdateMultimodal,
                    onUpdateToken = onUpdateToken,
                    onUpdateOpc = onUpdateOpc
                )
                AppTab.LAB -> CreativeLabScreen(
                    state = state,
                    onSetDims = onSetDims,
                    onSetVideo = onSetVideo,
                    onPickGalleryUri = onPickGalleryUri,
                    onLoadSamplePhoto = onLoadSamplePhoto,
                    onUpdateWorkflowJson = onUpdateWorkflowJson,
                    onImportJsonUri = onImportJsonUri
                )
                AppTab.SHORTLIST -> ShortlistScreen(
                    state = state,
                    onRemoveItem = onToggleSave,
                    onClearAll = onClearShortlist
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun StudioAppShellDarkPreview() {
    val demoState = StudioUiState(
        darkTheme = true,
        signals = GlobalSignalsBundle(
            usGrossing = listOf(
                GrossingApp(
                    id = "ios-us:1",
                    market = "US",
                    name = "Interior AI — Home Design",
                    seller = "Indie Studio LLC",
                    isIndie = true,
                    studioTier = "独立/垂类黑马",
                    genre = "Graphics & Design",
                    rank = 4,
                    wedge = "AI 空间与家装重绘",
                    takeaway = "上传房间实拍图锁定深度轮廓（ControlNet Depth），15 秒生成软装改造方案，周订阅现金流极强。",
                    rating = 4.72,
                    ratingCount = 18400,
                    url = "https://aipop.news/"
                )
            )
        )
    )
    StudioTheme(darkTheme = true) {
        StudioAppShell(
            state = demoState,
            onSelectTab = {},
            onToggleTheme = {},
            onRefresh = {},
            onToggleSave = {},
            onClearShortlist = {},
            onApplyPreset = { _, _ -> },
            onModeChange = {},
            onChannelChange = {},
            onUpdateMultimodal = { _, _, _ -> },
            onUpdateToken = { _, _, _, _, _ -> },
            onUpdateOpc = { _, _, _ -> },
            onSetDims = { _, _ -> },
            onSetVideo = { _, _ -> },
            onPickGalleryUri = {},
            onLoadSamplePhoto = {},
            onUpdateWorkflowJson = {},
            onImportJsonUri = {}
        )
    }
}
