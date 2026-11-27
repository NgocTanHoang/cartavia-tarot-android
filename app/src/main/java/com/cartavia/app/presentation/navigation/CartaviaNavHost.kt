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
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.domain.model.SpreadType
import com.cartavia.app.presentation.home.HomeScreen
import com.cartavia.app.presentation.journal.JournalPlaceholderScreen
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

@Composable
fun CartaviaNavHost(
    modifier: Modifier = Modifier,
    legalDisclaimerViewModel: LegalDisclaimerViewModel = hiltViewModel()
) {
    val hasAcceptedTerms by legalDisclaimerViewModel.hasAcceptedCurrentTerms.collectAsState()
    val navController = rememberNavController()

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

                NavHost(
                    navController = navController,
                    startDestination = startDestination,
                    modifier = Modifier.padding(innerPadding)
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
                            onNavigateToJournal = { navController.navigate(CartaviaDestination.Journal) }
                        )
                    }
                    composable<CartaviaDestination.Library> {
                        LibraryScreen(
                            onBack = { navController.popBackStack() },
                            onCardSelected = { cardId ->
                                navController.navigate(CartaviaDestination.CardDetail(cardId))
                            }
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
                                }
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
                                    navController.navigate(CartaviaDestination.ShuffleAndDraw)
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
                        JournalPlaceholderScreen(onBack = { navController.popBackStack() })
                    }
                    composable<CartaviaDestination.CrisisSupport> {
                        CrisisSupportScreen(
                            onReturnHome = {
                                navController.popBackStack<CartaviaDestination.Home>(inclusive = false)
                            }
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
