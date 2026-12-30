package com.hust.hanpath.ui

import com.hust.hanpath.ui.profile.ProfileRoute
import androidx.compose.foundation.layout.Arrangement
import com.hust.hanpath.ui.components.MascotPose
import com.hust.hanpath.ui.components.Mascot
import com.hust.hanpath.ui.theme.HanPathMotion
import androidx.compose.runtime.remember
import androidx.navigation.NavBackStackEntry
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedContentTransitionScope
import com.hust.hanpath.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hust.hanpath.data.prefs.UserPreferences
import com.hust.hanpath.ui.components.NeoButton
import com.hust.hanpath.ui.components.NeoProgressBar
import com.hust.hanpath.ui.learn.LearnRoute
import com.hust.hanpath.ui.learn.LessonRoute
import com.hust.hanpath.ui.learn.LevelRoute
import com.hust.hanpath.ui.learn.UnitRoute
import com.hust.hanpath.ui.lookup.LookupRoute
import com.hust.hanpath.ui.lookup.WordDetailRoute
import com.hust.hanpath.ui.navigation.Routes
import com.hust.hanpath.ui.navigation.TopLevelDestination
import com.hust.hanpath.ui.practice.ExamRoute
import com.hust.hanpath.ui.practice.PracticeRoute
import com.hust.hanpath.ui.practice.ReadingRoute
import com.hust.hanpath.ui.progress.BookmarksRoute
import com.hust.hanpath.ui.progress.ProgressRoute
import com.hust.hanpath.ui.review.ReviewRoute
import com.hust.hanpath.ui.theme.HanPathTheme
import com.hust.hanpath.ui.today.TodayRoute

/** Kiểu điều hướng theo độ rộng cửa sổ (Bài 7 – Adaptive UI). */
enum class NavigationType { BOTTOM_BAR, RAIL, DRAWER }

fun navigationTypeFor(width: WindowWidthSizeClass): NavigationType = when (width) {
    WindowWidthSizeClass.Compact -> NavigationType.BOTTOM_BAR
    WindowWidthSizeClass.Medium -> NavigationType.RAIL
    WindowWidthSizeClass.Expanded -> NavigationType.DRAWER
    else -> NavigationType.BOTTOM_BAR
}

@Composable
fun HanPathApp(
    windowWidth: WindowWidthSizeClass,
    preferences: UserPreferences,
    navController: NavHostController = rememberNavController()
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val showNav = destination?.route.let { it == null || it !in Routes.focusRoutes }
    val navType = navigationTypeFor(windowWidth)

    val onSelect: (TopLevelDestination) -> Unit = { top ->
        navController.navigate(top.route) {
            // Chuyển tab: không chồng màn hình lên nhau, giữ lại trạng thái của tab cũ.
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val content: @Composable (Modifier) -> Unit = { modifier ->
        HanPathNavHost(
            navController = navController,
            isExpanded = navType == NavigationType.DRAWER,
            preferences = preferences,
            onSelectTop = onSelect,
            modifier = modifier
        )
    }

    when (navType) {
        NavigationType.BOTTOM_BAR -> Scaffold(
            bottomBar = { if (showNav) HanPathBottomBar(destination, onSelect) },
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            content(Modifier.padding(innerPadding).consumeWindowInsets(innerPadding))
        }

        NavigationType.RAIL -> Row(Modifier.fillMaxSize()) {
            if (showNav) HanPathRail(destination, onSelect)
            Scaffold(Modifier.weight(1f), containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
                content(Modifier.padding(innerPadding).consumeWindowInsets(innerPadding))
            }
        }

        NavigationType.DRAWER -> PermanentNavigationDrawer(
            drawerContent = { if (showNav) HanPathDrawer(destination, onSelect) }
        ) {
            Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
                content(Modifier.padding(innerPadding).consumeWindowInsets(innerPadding))
            }
        }
    }
}

private fun NavDestination?.isTopLevel(top: TopLevelDestination): Boolean =
    this?.hierarchy?.any { it.route == top.route } == true

@Composable
private fun HanPathBottomBar(destination: NavDestination?, onSelect: (TopLevelDestination) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        TopLevelDestination.entries.forEach { top ->
            NavigationBarItem(
                selected = destination.isTopLevel(top),
                onClick = { onSelect(top) },
                icon = { Icon(painterResource(top.icon), contentDescription = null) },
                label = { Text(stringResource(top.labelRes)) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = HanPathTheme.colors.highlight,
                    selectedIconColor = MaterialTheme.colorScheme.onSurface,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    }
}

@Composable
private fun HanPathRail(destination: NavDestination?, onSelect: (TopLevelDestination) -> Unit) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        header = { Text("汉", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(vertical = 8.dp)) }
    ) {
        TopLevelDestination.entries.forEach { top ->
            NavigationRailItem(
                selected = destination.isTopLevel(top),
                onClick = { onSelect(top) },
                icon = { Icon(painterResource(top.icon), contentDescription = null) },
                label = { Text(stringResource(top.labelRes)) },
                colors = NavigationRailItemDefaults.colors(
                    indicatorColor = HanPathTheme.colors.highlight,
                    selectedIconColor = MaterialTheme.colorScheme.onSurface,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    }
}

@Composable
private fun HanPathDrawer(destination: NavDestination?, onSelect: (TopLevelDestination) -> Unit) {
    PermanentDrawerSheet(
        modifier = Modifier.widthIn(max = 260.dp),
        drawerContainerColor = MaterialTheme.colorScheme.surface
    ) {
        Text(stringResource(R.string.app_hanpath), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(24.dp))
        TopLevelDestination.entries.forEach { top ->
            NavigationDrawerItem(
                selected = destination.isTopLevel(top),
                onClick = { onSelect(top) },
                icon = { Icon(painterResource(top.icon), contentDescription = null) },
                label = { Text(stringResource(top.labelRes)) },
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = HanPathTheme.colors.highlight,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    selectedIconColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
    }
}

/**
 * Bản đồ điều hướng: mỗi composable() ứng với một route. Màn hình chỉ nhận callback (onBack, onOpen…),
 * không nhận navController, nên độc lập và dễ test (Bài 7).
 */
@Composable
fun HanPathNavHost(
    navController: NavHostController,
    isExpanded: Boolean,
    preferences: UserPreferences,
    onSelectTop: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val back: () -> Unit = { navController.popBackStack() }
    val openWord: (String) -> Unit = { navController.navigate(Routes.word(it)) }
    val openBookmarks: () -> Unit = { navController.navigate(Routes.BOOKMARKS) }
    val openLesson: (Int, Int) -> Unit = { lv, i -> navController.navigate(Routes.lesson(lv, i)) }
    val openUnit: (Int) -> Unit = { navController.navigate(Routes.unit(it)) }

    // Chuyển màn (Bài 6–7): giữa các tab ngang hàng chỉ mờ dần (tab không trượt);
    // đi sâu vào màn con thì trượt ngắn theo trục ngang, quay lại thì trượt ngược chiều.
    val topRoutes = remember { TopLevelDestination.entries.map { it.route }.toSet() }
    fun AnimatedContentTransitionScope<NavBackStackEntry>.betweenTabs() =
        initialState.destination.route in topRoutes && targetState.destination.route in topRoutes

    NavHost(
        navController = navController,
        startDestination = TopLevelDestination.TODAY.route,
        modifier = modifier,
        enterTransition = {
            if (betweenTabs()) fadeIn(HanPathMotion.state(HanPathMotion.SCREEN))
            else slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, HanPathMotion.slide()) { it / 8 } +
                fadeIn(HanPathMotion.state(HanPathMotion.SCREEN))
        },
        exitTransition = {
            if (betweenTabs()) fadeOut(HanPathMotion.state(HanPathMotion.FAST))
            else slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Start, HanPathMotion.slide()) { it / 8 } +
                fadeOut(HanPathMotion.state(HanPathMotion.FAST))
        },
        popEnterTransition = {
            if (betweenTabs()) fadeIn(HanPathMotion.state(HanPathMotion.SCREEN))
            else slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.End, HanPathMotion.slide()) { it / 8 } +
                fadeIn(HanPathMotion.state(HanPathMotion.SCREEN))
        },
        popExitTransition = {
            if (betweenTabs()) fadeOut(HanPathMotion.state(HanPathMotion.FAST))
            else slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, HanPathMotion.slide()) { it / 8 } +
                fadeOut(HanPathMotion.state(HanPathMotion.FAST))
        }
    ) {
        composable(TopLevelDestination.TODAY.route) {
            TodayRoute(
                onOpenReview = { navController.navigate(Routes.REVIEW) },
                onOpenUnit = openUnit,
                onOpenLesson = openLesson,
                onOpenPractice = { onSelectTop(TopLevelDestination.PRACTICE) },
                onOpenLookup = { onSelectTop(TopLevelDestination.LOOKUP) },
                onOpenBookmarks = openBookmarks,
                onOpenWord = openWord,
                onOpenProfile = { navController.navigate(Routes.PROFILE) }
            )
        }
        composable(TopLevelDestination.LEARN.route) {
            LearnRoute(onOpenUnit = openUnit, onOpenLevel = { navController.navigate(Routes.level(it)) })
        }
        composable(TopLevelDestination.PRACTICE.route) {
            PracticeRoute(
                onOpenExam = { lv, key -> navController.navigate(Routes.exam(lv, key)) },
                onOpenReading = { navController.navigate(Routes.reading(it)) }
            )
        }
        composable(TopLevelDestination.LOOKUP.route) {
            LookupRoute(isExpanded = isExpanded, onOpenWord = openWord, onOpenBookmarks = openBookmarks)
        }
        composable(TopLevelDestination.PROGRESS.route) {
            ProgressRoute(
                onOpenBookmarks = openBookmarks,
                onOpenProfile = { navController.navigate(Routes.PROFILE) },
                onOpenLearn = { onSelectTop(TopLevelDestination.LEARN) }
            )
        }

        composable(
            Routes.LEVEL,
            arguments = listOf(navArgument(Routes.ARG_LEVEL) { type = NavType.IntType })
        ) {
            LevelRoute(onBack = back, onOpenLesson = openLesson)
        }
        composable(
            Routes.LESSON,
            arguments = listOf(
                navArgument(Routes.ARG_LEVEL) { type = NavType.IntType },
                navArgument(Routes.ARG_INDEX) { type = NavType.IntType }
            )
        ) {
            LessonRoute(
                showPinyin = preferences.showPinyin,
                onBack = back,
                onNextLesson = { lv, i ->
                    navController.navigate(Routes.lesson(lv, i)) {
                        popUpTo(Routes.LESSON) { inclusive = true }
                    }
                }
            )
        }
        composable(
            Routes.UNIT,
            arguments = listOf(navArgument(Routes.ARG_UNIT) { type = NavType.IntType })
        ) {
            UnitRoute(
                onBack = back,
                onOpenUnit = { n ->
                    navController.navigate(Routes.unit(n)) { popUpTo(Routes.UNIT) { inclusive = true } }
                }
            )
        }
        composable(Routes.REVIEW) {
            ReviewRoute(onBack = back, onOpenLearn = { onSelectTop(TopLevelDestination.LEARN) })
        }
        composable(
            Routes.WORD,
            arguments = listOf(navArgument(Routes.ARG_WORD_ID) { type = NavType.StringType })
        ) {
            WordDetailRoute(onBack = back)
        }
        composable(
            Routes.READING,
            arguments = listOf(navArgument(Routes.ARG_READING_ID) { type = NavType.StringType })
        ) {
            ReadingRoute(onBack = back)
        }
        composable(
            Routes.EXAM,
            arguments = listOf(
                navArgument(Routes.ARG_LEVEL) { type = NavType.IntType },
                navArgument(Routes.ARG_SET_KEY) { type = NavType.StringType }
            )
        ) {
            ExamRoute(onBack = back)
        }
        composable(Routes.PROFILE) {
            ProfileRoute(onBack = back, onOpenProgress = { onSelectTop(TopLevelDestination.PROGRESS) })
        }
        composable(Routes.BOOKMARKS) {
            BookmarksRoute(onBack = back, onOpenWord = openWord, onOpenLookup = { onSelectTop(TopLevelDestination.LOOKUP) })
        }
    }
}

/** Màn hình chờ lúc nạp dữ liệu lần đầu (khoảng vài giây). */
@Composable
fun SeedingScreen(state: SeedState, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Mascot(if (state is SeedState.Failed) MascotPose.OOPS else MascotPose.READ, size = 168.dp, idle = state is SeedState.Loading)
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.app_hanpath), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(20.dp))
        when (state) {
            is SeedState.Loading -> {
                Text(stringResource(R.string.app_dang_chuan_bi_10_969), textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                NeoProgressBar(state.progress, modifier = Modifier.widthIn(max = 320.dp).fillMaxWidth())
            }
            is SeedState.Failed -> {
                Text(stringResource(R.string.app_chua_chuan_bi_duoc_du, state.message ?: stringResource(R.string.common_unknown_error)), textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                NeoButton(stringResource(R.string.common_thu_lai), onRetry)
            }
            SeedState.Ready -> Unit
        }
    }
}
