package dev.develsinthedetails.eatpoopyoucat.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import dev.develsinthedetails.eatpoopyoucat.ImportGamesActivity
import dev.develsinthedetails.eatpoopyoucat.R
import dev.develsinthedetails.eatpoopyoucat.SharedPref
import dev.develsinthedetails.eatpoopyoucat.data.Entry
import dev.develsinthedetails.eatpoopyoucat.data.EntryType
import dev.develsinthedetails.eatpoopyoucat.data.GameWithEntries
import dev.develsinthedetails.eatpoopyoucat.data.entriesAreValid
import dev.develsinthedetails.eatpoopyoucat.data.type
import dev.develsinthedetails.eatpoopyoucat.ui.draw.DrawScreen
import dev.develsinthedetails.eatpoopyoucat.ui.home.HomeScreen
import dev.develsinthedetails.eatpoopyoucat.ui.lan.LanMultiplayerScreen
import dev.develsinthedetails.eatpoopyoucat.ui.previousgames.PreviousGameScreen
import dev.develsinthedetails.eatpoopyoucat.ui.previousgames.PreviousGamesScreen
import dev.develsinthedetails.eatpoopyoucat.ui.sentence.SentenceScreen
import dev.develsinthedetails.eatpoopyoucat.ui.updates.HaokeUpdateDialog
import dev.develsinthedetails.eatpoopyoucat.updates.HaokeUpdateCheckOutcome
import dev.develsinthedetails.eatpoopyoucat.updates.HaokeUpdateManager
import dev.develsinthedetails.eatpoopyoucat.updates.HaokeUpdatePromptPolicy
import dev.develsinthedetails.eatpoopyoucat.updates.VerifiedHaokeUpdate
import dev.develsinthedetails.eatpoopyoucat.utilities.ID
import dev.develsinthedetails.eatpoopyoucat.utilities.REVEAL_ARG
import dev.develsinthedetails.eatpoopyoucat.utilities.Screen
import dev.develsinthedetails.eatpoopyoucat.utilities.saveGames
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

@Composable
fun EatPoopYouCatApp(
    goto: String?
) {
    val navController = rememberNavController()
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    var autoUpdateOffer by remember { mutableStateOf<VerifiedHaokeUpdate?>(null) }

    // Quiet foreground Haoke signed update check — runs ONLY while settled on Home,
    // automatically cancelled if user enters any game/draw/LAN screen.
    LaunchedEffect(currentRoute) {
        if (currentRoute != Screen.Home.route) {
            return@LaunchedEffect
        }
        delay(1200L)
        var attempt = 0
        while (true) {
            val outcome = HaokeUpdateManager.checkForUpdates(context, manual = false)
            when (outcome) {
                is HaokeUpdateCheckOutcome.UpdateAvailable -> {
                    if (navController.currentBackStackEntry?.destination?.route == Screen.Home.route &&
                        HaokeUpdateManager.markPresentOrSkip(context, outcome.update, manual = false)
                    ) {
                        autoUpdateOffer = outcome.update
                    }
                    break
                }
                is HaokeUpdateCheckOutcome.UpToDate -> break
                is HaokeUpdateCheckOutcome.Failed -> {
                    val retryDelay = HaokeUpdatePromptPolicy.FOREGROUND_RETRY_DELAYS_MS.getOrNull(attempt)
                        ?: break
                    attempt++
                    delay(retryDelay)
                }
                null -> break // Debounced
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        enterTransition = {
            fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                slideInHorizontally(tween(180, easing = FastOutSlowInEasing)) { it / 18 }
        },
        exitTransition = {
            fadeOut(tween(140, easing = FastOutSlowInEasing))
        },
        popEnterTransition = {
            fadeIn(tween(180, easing = FastOutSlowInEasing))
        },
        popExitTransition = {
            fadeOut(tween(150, easing = FastOutSlowInEasing)) +
                slideOutHorizontally(tween(160, easing = FastOutSlowInEasing)) { it / 18 }
        }
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToStart = { entryId, hasRoster ->
                    val target = if (hasRoster) {
                        Screen.PassDevice.byId(entryId)
                    } else {
                        Screen.Nickname.byId(entryId)
                    }
                    navController.navigate(target) {
                        popUpTo(Screen.Home.route)
                    }
                },
                onNavigateToPreviousGames = {
                    navController.navigate(Screen.Games.route) {
                        popUpTo(Screen.Home.route)
                    }
                },
                onNavigateToLanMultiplayer = {
                    navController.navigate(Screen.LanLobby.route)
                },
                onNavigateToCredits = {
                    navController.navigate(Screen.Credits.route)
                },
                onNavigateToPrivacyPolicy = {
                    navController.navigate(Screen.PrivacyPolicy.route)
                }
            )
        }
        composable(
            Screen.PassDevice.route,
            arguments = listOf(
                navArgument(ID) { type = NavType.StringType }
            )
        ) {
            PassDeviceScreen(nav = navController)
        }
        composable(Screen.LanLobby.route) {
            LanMultiplayerScreen(
                onBack = {
                    if (!navController.popBackStack()) {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = true }
                        }
                    }
                },
                onOpenSavedGame = { gameId ->
                    navController.navigate(Screen.Game.gameById(gameId, reveal = true)) {
                        popUpTo(Screen.Home.route)
                    }
                }
            )
        }
        composable(
            Screen.Nickname.route,
            arguments = listOf(
                navArgument(ID) { type = NavType.StringType }
            )
        ) {
            NicknameScreen(nav = navController)
        }
        composable(
            Screen.Sentence.route,
            arguments = listOf(
                navArgument(ID) { type = NavType.StringType }
            )
        ) {
            SentenceScreen(
                onNavigateToNextTurn = {
                    navController.navigate(Screen.PassDevice.byId(it)) {
                        popUpTo(Screen.Home.route)
                    }
                },
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                },
                onNavigateToEndedGame = { gameId, reveal ->
                    navController.navigate(Screen.Game.gameById(gameId, reveal = reveal)) {
                        popUpTo(Screen.Home.route)
                    }
                }
            )
        }
        composable(
            Screen.Draw.route,
            arguments = listOf(
                navArgument(ID) { type = NavType.StringType }
            )
        ) {
            DrawScreen(
                onNavigateToNextTurn = {
                    navController.navigate(Screen.PassDevice.byId(it)) {
                        popUpTo(Screen.Home.route)
                    }
                },
                onNavigateToEndedGame = { gameId, reveal ->
                    navController.navigate(Screen.Game.gameById(gameId, reveal = reveal)) {
                        popUpTo(Screen.Home.route)
                    }
                }
            )
        }
        composable(
            Screen.Games.route,
        ) {
            PreviousGamesScreen(
                onGoHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                },
                onGameClick = { navController.navigate(Screen.Game.gameById(it, reveal = false)) },
                onBackupGames = onBackupGames(coroutineScope, context),
                onImportGames = onImportGames(context = context)
            )
        }
        composable(
            Screen.Game.route,
            arguments = listOf(
                navArgument(ID) { type = NavType.StringType },
                navArgument(REVEAL_ARG) {
                    type = NavType.BoolType
                    defaultValue = false
                }
            )
        ) { backStackEntry ->
            val startInRevealMode = backStackEntry.arguments?.getBoolean(REVEAL_ARG) ?: false
            PreviousGameScreen(
                startInRevealMode = startInRevealMode,
                onContinueGame = navigateToNextPassDevice(navController),
                onBackupGame = onBackupGames(coroutineScope = coroutineScope, context = context),
                onImportGames = onImportGames(context = context),
                onBack = {
                    if (!navController.popBackStack(Screen.Games.route, inclusive = false)) {
                        navController.navigate(Screen.Games.route) {
                            popUpTo(Screen.Home.route)
                        }
                    }
                }
            )
        }
        composable(Screen.Credits.route) {
            CreditsScreen(SharedPref.playerId().toString()) {
                if (!navController.popBackStack()) {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                }
            }
        }
        composable(Screen.PrivacyPolicy.route) {
            PrivacyPolicyScreen {
                if (!navController.popBackStack()) {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                }
            }
        }
    }

    autoUpdateOffer?.let { update ->
        if (currentRoute == Screen.Home.route) {
            HaokeUpdateDialog(
                update = update,
                onLater = {
                    HaokeUpdateManager.onUserLater(context, update)
                    autoUpdateOffer = null
                },
                onIgnore = {
                    HaokeUpdateManager.onUserIgnore(context, update)
                    autoUpdateOffer = null
                },
                onDismiss = { autoUpdateOffer = null }
            )
        }
    }

    LaunchedEffect(goto) {
        if (!goto.isNullOrBlank()) {
            navController.navigate(goto) {
                launchSingleTop = true
            }
        }
    }
}

@Composable
fun onImportGames(context: Context): ManagedActivityResultLauncher<String, Uri?> {
    return rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { importFileUri ->
        if (importFileUri != null) {
            val intent = Intent(context, ImportGamesActivity::class.java).apply {
                data = importFileUri
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
        }
    }
}

@Composable
private fun onBackupGames(
    coroutineScope: CoroutineScope,
    context: Context
): (games: List<GameWithEntries>?) -> Unit = { rawGames ->
    coroutineScope.launch {
        val validGames = rawGames?.filter { it.entriesAreValid() }.orEmpty()
        if (validGames.isNotEmpty()) {
            Toast.makeText(
                context,
                context.getString(R.string.saving),
                Toast.LENGTH_SHORT
            ).show()
            val filePath = withContext(Dispatchers.IO) {
                saveGames(context, validGames)
            }
            val message = if (filePath != null) {
                context.getString(R.string.saved_to, filePath)
            } else {
                context.getString(R.string.backup_failed)
            }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(
                context,
                context.getString(R.string.no_games_to_save),
                Toast.LENGTH_LONG
            ).show()
        }
    }
}

@Composable
fun navigateToNextTurn(navController: NavHostController): (Entry) -> Unit = { entry ->
    when (entry.type) {
        EntryType.Drawing, EntryType.First -> {
            navController.navigate(Screen.Sentence.byId(entry.id.toString())) {
                popUpTo(Screen.Home.route)
            }
        }
        EntryType.Sentence -> {
            navController.navigate(Screen.Draw.byId(entry.id.toString())) {
                popUpTo(Screen.Home.route)
            }
        }
    }
}

@Composable
fun navigateToNextPassDevice(navController: NavHostController): (UUID) -> Unit = { entryId ->
    navController.navigate(Screen.PassDevice.byId(entryId.toString())) {
        popUpTo(Screen.Home.route)
    }
}
