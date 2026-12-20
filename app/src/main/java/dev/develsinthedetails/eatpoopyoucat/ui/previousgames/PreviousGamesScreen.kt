package dev.develsinthedetails.eatpoopyoucat.ui.previousgames

import android.content.res.Configuration
import android.net.Uri
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import dev.develsinthedetails.eatpoopyoucat.R
import dev.develsinthedetails.eatpoopyoucat.data.GameWithEntries
import dev.develsinthedetails.eatpoopyoucat.data.entriesAreValid
import dev.develsinthedetails.eatpoopyoucat.ui.draw.DrawBox
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.ConfirmDialog
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.Scaffolds
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.SpinnerScreen
import dev.develsinthedetails.eatpoopyoucat.ui.theme.AppTheme
import dev.develsinthedetails.eatpoopyoucat.ui.theme.SwissCard
import dev.develsinthedetails.eatpoopyoucat.ui.theme.swiss
import dev.develsinthedetails.eatpoopyoucat.viewmodels.PreviousGamesViewModel
import kotlinx.serialization.json.Json

@Composable
fun PreviousGamesScreen(
    modifier: Modifier = Modifier,
    viewModel: PreviousGamesViewModel = hiltViewModel(),
    onGoHome: () -> Unit = {},
    onGameClick: (String) -> Unit,
    onBackupGames: (games: List<GameWithEntries>?) -> Unit,
    onImportGames: ManagedActivityResultLauncher<String, Uri?>,
) {
    val games by viewModel.games.observeAsState(initial = null)
    if (games == null) {
        SpinnerScreen()
    } else {
        val validGames = remember(games) {
            games!!.filter { it.entriesAreValid() }
        }
        LaunchedEffect(key1 = games) {
            val invalidGames = games!!.filter { !it.entriesAreValid() }
            if (invalidGames.isNotEmpty()) {
                viewModel.cleanup(invalidGames)
            }
        }

        PreviousGamesScreen(
            modifier = modifier,
            games = validGames,
            onBackupGames = { onBackupGames(validGames) },
            onImportGames = onImportGames,
            onGotoGame = onGameClick,
            onGoHome = onGoHome,
            onDelete = { viewModel.deleteGame(it) }
        )
    }
}

@Composable
fun PreviousGamesScreen(
    modifier: Modifier = Modifier,
    games: List<GameWithEntries>,
    onGoHome: () -> Unit,
    onBackupGames: () -> Unit,
    onImportGames: ManagedActivityResultLauncher<String, Uri?>?,
    onGotoGame: (String) -> Unit,
    onDelete: (String) -> Unit,
) {
    Scaffolds.PreviousGames(
        title = pluralStringResource(
            id = R.plurals.previous_games,
            count = games.count()
        ),
        onBackupGames = onBackupGames,
        onImportGames = onImportGames,
        onBack = onGoHome
    ) { innerPadding ->
        Surface(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background
        ) {
            if (games.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(id = R.string.no_previous_games_found),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(onClick = onGoHome) {
                        Text(text = stringResource(id = R.string.start_new_game_cta))
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = modifier
                        .fillMaxSize()
                        .testTag("game_list"),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = games,
                        key = { it.game.id }
                    ) { game ->
                        GameListItem(
                            game = game,
                            onGotoGame = { onGotoGame(game.game.id.toString()) },
                            onDelete = { onDelete(game.game.id.toString()) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GameListItem(game: GameWithEntries, onGotoGame: () -> Unit, onDelete: () -> Unit) {
    val sortedEntries = remember(game.entries) { game.entries.sortedBy { it.sequence } }
    val firstSentence = sortedEntries.firstOrNull { !it.sentence.isNullOrBlank() }?.sentence ?: ""
    val lastDrawing = sortedEntries.lastOrNull { it.drawing != null }?.drawing
    var showDeleteConfirmation by remember { mutableStateOf(false) }

    val palette = MaterialTheme.swiss
    SwissCard(
        cornerRadius = 16.dp,
        onClick = onGotoGame,
        contentPadding = PaddingValues(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.surfaceSubtle
                ) {
                    Text(
                        text = stringResource(id = R.string.turns, sortedEntries.size),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        maxLines = 1
                    )
                }
                IconButton(
                    modifier = Modifier.size(32.dp),
                    onClick = { showDeleteConfirmation = true }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(id = R.string.delete_game),
                        tint = palette.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (firstSentence.isNotBlank()) {
                Text(
                    text = firstSentence,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (lastDrawing != null) {
                DrawBox(
                    drawingZippedJson = lastDrawing,
                    onClick = onGotoGame
                )
            }
        }
    }

    if (showDeleteConfirmation) {
        ConfirmDialog(
            action = stringResource(id = R.string.delete_game),
            onDismiss = { showDeleteConfirmation = false },
            onConfirm = {
                showDeleteConfirmation = false
                onDelete()
            }
        )
    }
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun NoPreviousGamesScreenPreview() {
    AppTheme {
        PreviousGamesScreen(
            onDelete = {},
            onGoHome = {},
            onGotoGame = {},
            onBackupGames = {},
            onImportGames = null,
            games = emptyList()
        )
    }
}
