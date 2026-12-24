package com.cartavia.app.presentation.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.cartavia.app.core.designsystem.component.CartaviaBottomDock
import com.cartavia.app.core.designsystem.component.CartaviaDockTab
import com.cartavia.app.core.designsystem.component.rememberDockScrollState
import com.cartavia.app.core.designsystem.component.resolveDockTabForRoute
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.domain.model.SpreadType
import com.cartavia.app.presentation.home.HomeScreen
import com.cartavia.app.presentation.journal.JournalDetailScreen
import com.cartavia.app.presentation.journal.JournalScreen
import com.cartavia.app.presentation.library.CardDetailScreen
import com.cartavia.app.presentation.library.LibraryScreen
import com.cartavia.app.presentation.onboarding.LegalDisclaimerScreen
import com.cartavia.app.presentation.onboarding.LegalDisclaimerViewModel
import com.cartavia.app.presentation.reading.CardRevealScreen
import com.cartavia.app.presentation.reading.PauseAndBreatheScreen
import com.cartavia.app.presentation.reading.QuestionInputScreen
import com.cartavia.app.presentation.reading.ReadingResultScreen
import com.cartavia.app.presentation.reading.ReadingViewModel
import com.cartavia.app.presentation.reading.ShuffleAndDrawScreen
import com.cartavia.app.presentation.reading.SpreadSelectionScreen
import com.cartavia.app.presentation.safety.CrisisSupportScreen
import com.cartavia.app.presentation.settings.SettingsScreen

@Composable
fun CartaviaNavHost(
    modifier: Modifier = Modifier,
    legalDisclaimerViewModel: LegalDisclaimerViewModel = hiltViewModel()
) {
    val hasAcceptedTerms by legalDisclaimerViewModel.hasAcceptedCurrentTerms.collectAsState()
    val navController = rememberNavController()
    val dockScrollState = rememberDockScrollState()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val activeDockTab = resolveDockTabForRoute(navBackStackEntry?.destination?.route)

    LaunchedEffect(activeDockTab) {
        if (activeDockTab != null) {
            dockScrollState.show()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        when (val accepted = hasAcceptedTerms) {
            null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = CartaviaTheme.extendedColors.goldAccent)
                }
            }

            else -> {
                val startDestination = if (accepted) {
                    CartaviaDestination.Home
                } else {
                    CartaviaDestination.TermsGate
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = startDestination,
                        modifier = Modifier.fillMaxSize()
                    ) {
                    composable<CartaviaDestination.TermsGate> {
                        LegalDisclaimerScreen(
                            onConfirmAccepted = {
                                legalDisclaimerViewModel.acceptTerms()
                                navController.navigate(CartaviaDestination.Home) {
                                    popUpTo<CartaviaDestination.TermsGate> { inclusive = true }
                                }
                            }
                        )
                    }
                    composable<CartaviaDestination.Home> {
                        HomeScreen(
                            onNavigateToLibrary = { navController.navigate(CartaviaDestination.Library) },
                            onNavigateToReading = {
                                navController.navigate(CartaviaDestination.ReadingGraph)
                            },
                            onNavigateToQuickReading = {
                                navController.navigate(
                                    CartaviaDestination.QuestionInput(preselectedOneCard = true)
                                )
                            },
                            onNavigateToJournal = { navController.navigate(CartaviaDestination.Journal) },
                            onNavigateToSettings = { navController.navigate(CartaviaDestination.Settings) },
                            nestedScrollConnection = dockScrollState.nestedScrollConnection
                        )
                    }
                    composable<CartaviaDestination.Library> {
                        LibraryScreen(
                            onBack = { navController.popBackStack() },
                            onCardSelected = { cardId ->
                                navController.navigate(CartaviaDestination.CardDetail(cardId))
                            },
                            nestedScrollConnection = dockScrollState.nestedScrollConnection
                        )
                    }
                    composable<CartaviaDestination.CardDetail> {
                        CardDetailScreen(onBack = { navController.popBackStack() })
                    }

                    navigation<CartaviaDestination.ReadingGraph>(
                        startDestination = CartaviaDestination.SpreadSelection
                    ) {
                        composable<CartaviaDestination.SpreadSelection> { entry ->
                            val viewModel = readingGraphViewModel(navController, entry)
                            SpreadSelectionScreen(
                                viewModel = viewModel,
                                onBack = {
                                    viewModel.resetSession()
                                    navController.popBackStack()
                                },
                                onProceedToQuestion = {
                                    navController.navigate(
                                        CartaviaDestination.QuestionInput(preselectedOneCard = false)
                                    )
                                },
                                nestedScrollConnection = dockScrollState.nestedScrollConnection
                            )
                        }

                        composable<CartaviaDestination.QuestionInput> { entry ->
                            val route = entry.toRoute<CartaviaDestination.QuestionInput>()
                            val viewModel = readingGraphViewModel(navController, entry)
                            LaunchedEffect(route.preselectedOneCard) {
                                if (route.preselectedOneCard) {
                                    viewModel.selectSpread(SpreadType.DAILY_REFLECTION)
                                }
                            }
                            QuestionInputScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onProceedSafe = {
                                    navController.navigate(CartaviaDestination.PauseAndBreathe)
                                },
                                onCrisisDetected = {
                                    navController.navigate(CartaviaDestination.CrisisSupport) {
                                        popUpTo<CartaviaDestination.ReadingGraph> { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable<CartaviaDestination.PauseAndBreathe> { entry ->
                            val viewModel = readingGraphViewModel(navController, entry)
                            PauseAndBreatheScreen(
                                viewModel = viewModel,
                                onContinueToShuffle = {
                                    navController.navigate(CartaviaDestination.ShuffleAndDraw) {
                                        popUpTo<CartaviaDestination.PauseAndBreathe> { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable<CartaviaDestination.ShuffleAndDraw> { entry ->
                            val viewModel = readingGraphViewModel(navController, entry)
                            ShuffleAndDrawScreen(
                                viewModel = viewModel,
                                onAllCardsSelected = {
                                    navController.navigate(CartaviaDestination.CardReveal) {
                                        popUpTo<CartaviaDestination.ShuffleAndDraw> { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable<CartaviaDestination.CardReveal> { entry ->
                            val viewModel = readingGraphViewModel(navController, entry)
                            CardRevealScreen(
                                viewModel = viewModel,
                                onViewResult = {
                                    navController.navigate(CartaviaDestination.ReadingResult) {
                                        popUpTo<CartaviaDestination.CardReveal> { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable<CartaviaDestination.ReadingResult> { entry ->
                            val viewModel = readingGraphViewModel(navController, entry)
                            ReadingResultScreen(
                                viewModel = viewModel,
                                onFinishToHome = {
                                    navController.popBackStack<CartaviaDestination.Home>(inclusive = false)
                                }
                            )
                        }
                    }

                    composable<CartaviaDestination.Journal> {
                        JournalScreen(
                            onBack = { navController.popBackStack() },
                            onEntryClick = { entryId ->
                                navController.navigate(CartaviaDestination.JournalDetail(entryId))
                            },
                            onStartReading = {
                                navController.navigate(CartaviaDestination.ReadingGraph)
                            },
                            nestedScrollConnection = dockScrollState.nestedScrollConnection
                        )
                    }
                    composable<CartaviaDestination.JournalDetail> { entry ->
                        val route = entry.toRoute<CartaviaDestination.JournalDetail>()
                        JournalDetailScreen(
                            entryId = route.entryId,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable<CartaviaDestination.CrisisSupport> {
                        CrisisSupportScreen(
                            onReturnHome = {
                                navController.popBackStack<CartaviaDestination.Home>(inclusive = false)
                            }
                        )
                    }
                    composable<CartaviaDestination.Settings> {
                        SettingsScreen(
                            onBack = { navController.popBackStack() },
                            onOpenLegalDisclaimer = {
                                navController.navigate(CartaviaDestination.LegalReview)
                            }
                        )
                    }
                    composable<CartaviaDestination.LegalReview> {
                        LegalDisclaimerScreen(
                            onConfirmAccepted = { navController.popBackStack() }
                        )
                    }
                }

                    if (activeDockTab != null) {
                        CartaviaBottomDock(
                            selectedTab = activeDockTab,
                            isVisible = dockScrollState.isVisible,
                            onTabSelected = { tab ->
                                dockScrollState.show()
                                when (tab) {
                                    CartaviaDockTab.HOME -> {
                                        navController.navigate(CartaviaDestination.Home) {
                                            popUpTo<CartaviaDestination.Home> { inclusive = false }
                                            launchSingleTop = true
                                        }
                                    }
                                    CartaviaDockTab.READING -> {
                                        navController.navigate(CartaviaDestination.ReadingGraph) {
                                            popUpTo<CartaviaDestination.Home> { saveState = false }
                                            launchSingleTop = true
                                        }
                                    }
                                    CartaviaDockTab.COLLECTION -> {
                                        navController.navigate(CartaviaDestination.Library) {
                                            popUpTo<CartaviaDestination.Home> { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                    CartaviaDockTab.JOURNAL -> {
                                        navController.navigate(CartaviaDestination.Journal) {
                                            popUpTo<CartaviaDestination.Home> { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun readingGraphViewModel(
    navController: NavHostController,
    entry: NavBackStackEntry
): ReadingViewModel {
    val parentEntry = remember(entry) {
        runCatching {
            navController.getBackStackEntry<CartaviaDestination.ReadingGraph>()
        }.getOrDefault(entry)
    }
    return hiltViewModel(parentEntry)
}
