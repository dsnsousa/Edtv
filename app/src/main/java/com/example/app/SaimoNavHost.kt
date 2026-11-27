package com.example.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ui.screens.AddListScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.EpgGuideScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImportM3uScreen
import com.example.ui.screens.KidsProfileScreen
import com.example.ui.screens.LiveTvScreen
import com.example.ui.screens.ManageListsScreen
import com.example.ui.screens.MovieDetailScreen
import com.example.ui.screens.MoviesScreen
import com.example.ui.screens.MultiScreenScreen
import com.example.ui.screens.ProfilesScreen
import com.example.ui.screens.ProviderLoginScreen
import com.example.ui.screens.RadiosScreen
import com.example.ui.screens.SeriesDetailScreen
import com.example.ui.screens.SeriesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TvPlayerScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GraphiteElevated
import com.example.ui.theme.GraphiteOutline
import com.example.ui.theme.GraphiteSurface
import com.example.ui.theme.LiveCrimson
import com.example.ui.viewmodel.MainViewModel

data class BottomTabItem(
    val label: String,
    val route: SaimoRoute,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val bottomTabs = listOf(
    BottomTabItem("Início", SaimoRoute.Home, Icons.Filled.Home, Icons.Outlined.Home, "nav_tab_home"),
    BottomTabItem("Ao vivo", SaimoRoute.LiveTv, Icons.Filled.LiveTv, Icons.Outlined.LiveTv, "nav_tab_live"),
    BottomTabItem("Filmes", SaimoRoute.Movies, Icons.Filled.Movie, Icons.Outlined.Movie, "nav_tab_movies"),
    BottomTabItem("Séries", SaimoRoute.Series, Icons.Filled.Tv, Icons.Outlined.Tv, "nav_tab_series"),
    BottomTabItem("Favoritos", SaimoRoute.Favorites, Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder, "nav_tab_favorites"),
    BottomTabItem("Ajustes", SaimoRoute.Settings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_tab_settings")
)

@Composable
fun SaimoNavHost(mainViewModel: MainViewModel) {
    val navController = rememberNavController()
    val appState by mainViewModel.appState.collectAsStateWithLifecycle()
    val miniLive by mainViewModel.miniLiveChannel.collectAsStateWithLifecycle()
    val isInPipMode by mainViewModel.isInPipMode.collectAsStateWithLifecycle()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val showBottomBar = !isInPipMode && currentDest != null && bottomTabs.any { tab ->
        currentDest.hasRoute(tab.route::class)
    }

    fun navigateTopTab(route: SaimoRoute) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (showBottomBar) {
                Column {
                    miniLive?.let { ch ->
                        Surface(
                            color = GraphiteElevated,
                            border = BorderStroke(1.dp, GraphiteOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    mainViewModel.setMiniLiveChannel(null)
                                    navController.navigate(SaimoRoute.TvPlayer(ch.id))
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(color = LiveCrimson, shape = RoundedCornerShape(4.dp)) {
                                    Text("AO VIVO", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = ch.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        mainViewModel.setMiniLiveChannel(null)
                                        navController.navigate(SaimoRoute.TvPlayer(ch.id))
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "Abrir player", tint = ElectricBlue)
                                }
                                IconButton(
                                    onClick = { mainViewModel.setMiniLiveChannel(null) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Fechar mini-player")
                                }
                            }
                        }
                    }
                    NavigationBar(
                        containerColor = GraphiteSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        bottomTabs.forEach { tab ->
                            val selected = currentDest.hasRoute(tab.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricBlue,
                                    selectedTextColor = ElectricBlue,
                                    indicatorColor = ElectricBlue.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (showBottomBar) innerPadding else androidx.compose.foundation.layout.PaddingValues(0.dp))
        ) {
            NavHost(
                navController = navController,
                startDestination = SaimoRoute.Splash
            ) {
                composable<SaimoRoute.Splash> {
                    SplashScreen(
                        isReady = appState.isReady,
                        hasPlaylists = appState.hasPlaylists,
                        onNavigateToHome = {
                            val target = if (appState.activeProfile?.isKids == true) {
                                SaimoRoute.KidsProfile
                            } else {
                                SaimoRoute.Home
                            }
                            navController.navigate(target) {
                                popUpTo<SaimoRoute.Splash> { inclusive = true }
                            }
                        },
                        onNavigateToWelcome = {
                            navController.navigate(SaimoRoute.Welcome) {
                                popUpTo<SaimoRoute.Splash> { inclusive = true }
                            }
                        }
                    )
                }

                composable<SaimoRoute.Welcome> {
                    WelcomeScreen(
                        onAddPlaylist = { navController.navigate(SaimoRoute.AddList) },
                        onManageLists = { navController.navigate(SaimoRoute.ManageLists) },
                        onOpenSettings = { navController.navigate(SaimoRoute.Settings) }
                    )
                }

                composable<SaimoRoute.AddList> {
                    AddListScreen(
                        onBack = { navController.popBackStack() },
                        onSelectM3u = { navController.navigate(SaimoRoute.ImportM3u) },
                        onSelectProvider = { navController.navigate(SaimoRoute.ProviderLogin) },
                        onManageLists = { navController.navigate(SaimoRoute.ManageLists) }
                    )
                }

                composable<SaimoRoute.ImportM3u> {
                    ImportM3uScreen(
                        onBack = { navController.popBackStack() },
                        onImportedSuccess = {
                            navController.navigate(SaimoRoute.Home) {
                                popUpTo<SaimoRoute.Welcome> { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable<SaimoRoute.ProviderLogin> {
                    ProviderLoginScreen(
                        onBack = { navController.popBackStack() },
                        onImportedSuccess = {
                            navController.navigate(SaimoRoute.Home) {
                                popUpTo<SaimoRoute.Welcome> { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable<SaimoRoute.ManageLists> {
                    ManageListsScreen(
                        onBack = { navController.popBackStack() },
                        onAddList = { navController.navigate(SaimoRoute.AddList) }
                    )
                }

                composable<SaimoRoute.Home> {
                    HomeScreen(
                        onAddPlaylist = { navController.navigate(SaimoRoute.AddList) },
                        onOpenLivePlayer = { id -> navController.navigate(SaimoRoute.TvPlayer(id)) },
                        onOpenMovieDetail = { id -> navController.navigate(SaimoRoute.MovieDetail(id)) },
                        onOpenSeriesDetail = { name -> navController.navigate(SaimoRoute.SeriesDetail(name)) },
                        onOpenVideoPlayer = { id -> navController.navigate(SaimoRoute.VideoPlayer(id)) },
                        onOpenEpg = { navController.navigate(SaimoRoute.EpgGuide) },
                        onOpenRadios = { navController.navigate(SaimoRoute.Radios) },
                        onOpenDownloads = { navController.navigate(SaimoRoute.Downloads) },
                        onOpenHistory = { navController.navigate(SaimoRoute.History) },
                        onOpenMultiScreen = { navController.navigate(SaimoRoute.MultiScreen()) },
                        onOpenProfiles = { navController.navigate(SaimoRoute.Profiles) },
                        onOpenLiveTab = { navigateTopTab(SaimoRoute.LiveTv) }
                    )
                }

                composable<SaimoRoute.LiveTv> {
                    LiveTvScreen(
                        onOpenChannel = { id ->
                            mainViewModel.setMiniLiveChannel(null)
                            navController.navigate(SaimoRoute.TvPlayer(id))
                        },
                        onOpenEpg = { navController.navigate(SaimoRoute.EpgGuide) },
                        onOpenMultiScreen = { navController.navigate(SaimoRoute.MultiScreen()) },
                        onAddPlaylist = { navController.navigate(SaimoRoute.AddList) }
                    )
                }

                composable<SaimoRoute.TvPlayer> { backStack ->
                    val args = backStack.toRoute<SaimoRoute.TvPlayer>()
                    TvPlayerScreen(
                        channelId = args.channelId,
                        isInPipMode = isInPipMode,
                        onBackKeepPlaying = { current ->
                            mainViewModel.setMiniLiveChannel(current)
                            navController.popBackStack()
                        },
                        onCloseStop = {
                            mainViewModel.setMiniLiveChannel(null)
                            navController.popBackStack()
                        }
                    )
                }

                composable<SaimoRoute.EpgGuide> {
                    EpgGuideScreen(
                        onBack = { navController.popBackStack() },
                        onOpenChannel = { id -> navController.navigate(SaimoRoute.TvPlayer(id)) }
                    )
                }

                composable<SaimoRoute.Movies> {
                    MoviesScreen(
                        onOpenMovieDetail = { id -> navController.navigate(SaimoRoute.MovieDetail(id)) },
                        onAddPlaylist = { navController.navigate(SaimoRoute.AddList) }
                    )
                }

                composable<SaimoRoute.MovieDetail> { backStack ->
                    val args = backStack.toRoute<SaimoRoute.MovieDetail>()
                    MovieDetailScreen(
                        movieId = args.movieId,
                        onBack = { navController.popBackStack() },
                        onWatch = { id -> navController.navigate(SaimoRoute.VideoPlayer(id)) }
                    )
                }

                composable<SaimoRoute.Series> {
                    SeriesScreen(
                        onOpenSeriesDetail = { name -> navController.navigate(SaimoRoute.SeriesDetail(name)) },
                        onAddPlaylist = { navController.navigate(SaimoRoute.AddList) }
                    )
                }

                composable<SaimoRoute.SeriesDetail> { backStack ->
                    val args = backStack.toRoute<SaimoRoute.SeriesDetail>()
                    SeriesDetailScreen(
                        seriesName = args.seriesName,
                        onBack = { navController.popBackStack() },
                        onPlayEpisode = { id -> navController.navigate(SaimoRoute.VideoPlayer(id)) }
                    )
                }

                composable<SaimoRoute.VideoPlayer> { backStack ->
                    val args = backStack.toRoute<SaimoRoute.VideoPlayer>()
                    VideoPlayerScreen(
                        mediaId = args.mediaId,
                        autoLandscape = appState.settings.autoLandscapePlayer,
                        isInPipMode = isInPipMode,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable<SaimoRoute.Favorites> {
                    FavoritesScreen(
                        onOpenLive = { id -> navController.navigate(SaimoRoute.TvPlayer(id)) },
                        onOpenMovie = { id -> navController.navigate(SaimoRoute.MovieDetail(id)) },
                        onOpenSeries = { name -> navController.navigate(SaimoRoute.SeriesDetail(name)) },
                        onOpenRadios = { navController.navigate(SaimoRoute.Radios) }
                    )
                }

                composable<SaimoRoute.History> {
                    HistoryScreen(
                        onBack = { navController.popBackStack() },
                        onOpenLive = { id -> navController.navigate(SaimoRoute.TvPlayer(id)) },
                        onOpenVideo = { id -> navController.navigate(SaimoRoute.VideoPlayer(id)) },
                        onOpenRadios = { navController.navigate(SaimoRoute.Radios) }
                    )
                }

                composable<SaimoRoute.Radios> {
                    RadiosScreen(
                        onBack = { navController.popBackStack() },
                        onAddPlaylist = { navController.navigate(SaimoRoute.AddList) }
                    )
                }

                composable<SaimoRoute.Profiles> {
                    ProfilesScreen(
                        onBack = { navController.popBackStack() },
                        onEnterKidsMode = {
                            navController.navigate(SaimoRoute.KidsProfile) {
                                popUpTo<SaimoRoute.Home> { inclusive = false }
                            }
                        }
                    )
                }

                composable<SaimoRoute.KidsProfile> {
                    KidsProfileScreen(
                        onOpenMovie = { id -> navController.navigate(SaimoRoute.MovieDetail(id)) },
                        onOpenSeries = { name -> navController.navigate(SaimoRoute.SeriesDetail(name)) },
                        onOpenLive = { id -> navController.navigate(SaimoRoute.TvPlayer(id)) },
                        onExitedKidsMode = {
                            navController.navigate(SaimoRoute.Home) {
                                popUpTo<SaimoRoute.KidsProfile> { inclusive = true }
                            }
                        }
                    )
                }

                composable<SaimoRoute.Downloads> {
                    DownloadsScreen(
                        onBack = { navController.popBackStack() },
                        onPlayOffline = { mediaId -> navController.navigate(SaimoRoute.VideoPlayer(mediaId)) }
                    )
                }

                composable<SaimoRoute.MultiScreen> { backStack ->
                    val args = backStack.toRoute<SaimoRoute.MultiScreen>()
                    MultiScreenScreen(
                        initialPrimaryId = args.primaryChannelId,
                        initialSecondaryId = args.secondaryChannelId,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable<SaimoRoute.Settings> {
                    SettingsScreen(
                        onManageLists = { navController.navigate(SaimoRoute.ManageLists) },
                        onManageProfiles = { navController.navigate(SaimoRoute.Profiles) },
                        onAllDataDeleted = {
                            navController.navigate(SaimoRoute.Welcome) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    )
                }
            }
        }
    }
}
