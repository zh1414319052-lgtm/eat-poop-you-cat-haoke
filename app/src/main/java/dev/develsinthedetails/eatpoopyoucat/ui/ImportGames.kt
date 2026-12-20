package dev.develsinthedetails.eatpoopyoucat.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.unit.dp
import dev.develsinthedetails.eatpoopyoucat.ui.theme.swiss
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import dev.develsinthedetails.eatpoopyoucat.MainActivity
import dev.develsinthedetails.eatpoopyoucat.R
import dev.develsinthedetails.eatpoopyoucat.data.GameWithEntries
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.SpinnerScreen
import dev.develsinthedetails.eatpoopyoucat.ui.theme.AppTheme
import dev.develsinthedetails.eatpoopyoucat.utilities.Gzip
import dev.develsinthedetails.eatpoopyoucat.utilities.ROUTE_TO
import dev.develsinthedetails.eatpoopyoucat.utilities.Screen
import dev.develsinthedetails.eatpoopyoucat.viewmodels.ImportGamesViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

private val importJson = Json { ignoreUnknownKeys = true }

@Composable
fun ImportGames(
    viewModel: ImportGamesViewModel = hiltViewModel(),
    fileUri: Uri?,
    finish: () -> Unit
) {
    val context = LocalContext.current
    val defaultNickname = stringResource(id = R.string.default_nickname)
    val addedGames = viewModel.numberOfGamesAdded.observeAsState(initial = 0)
    val addedEntries = viewModel.numberOfEntriesAdded.observeAsState(initial = 0)
    val finished = viewModel.isFinished.observeAsState(initial = false)
    var showSuccessAlert by remember { mutableStateOf(false) }
    var importFailed by remember { mutableStateOf(false) }

    val onDismissRequest = {
        finish()
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(ROUTE_TO, Screen.Games.route)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    LaunchedEffect(key1 = fileUri) {
        if (fileUri == null) {
            val intent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            finish()
            return@LaunchedEffect
        }

        val parsedGames: List<GameWithEntries>? = withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(fileUri)?.use { stream ->
                    val rawBytes = readAllBytesCompat(stream)
                    val gamesString = Gzip.decompressToString(rawBytes)
                    importJson.decodeFromString<List<GameWithEntries>>(gamesString)
                }
            } catch (_: Exception) {
                null
            }
        }

        if (parsedGames == null) {
            importFailed = true
        } else {
            try {
                withContext(Dispatchers.IO) {
                    viewModel.addGames(
                        gamesToImport = parsedGames,
                        defaultPlayerName = defaultNickname,
                        closeStream = {}
                    )
                }
                showSuccessAlert = true
            } catch (_: Exception) {
                importFailed = true
            }
        }
    }

    if (!finished.value && !importFailed) {
        SpinnerScreen()
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        )
    }

    if (importFailed) {
        val palette = MaterialTheme.swiss
        AlertDialog(
            onDismissRequest = onDismissRequest,
            containerColor = palette.surfaceCard,
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(20.dp),
            title = { Text(text = stringResource(R.string.import_failed_title)) },
            text = { Text(text = stringResource(R.string.import_failed_message), color = palette.textSecondary) },
            confirmButton = {
                TextButton(onClick = onDismissRequest) {
                    Text(stringResource(R.string.ack))
                }
            }
        )
    } else if (showSuccessAlert && finished.value) {
        ImportedAlert(addedGames.value, addedEntries.value, onDismissRequest)
    }
}

@Preview
@Composable
fun ImportedAlertPreview() {
    AppTheme {
        ImportedAlert(
            games = 1,
            entries = 6,
            onDismissRequest = {}
        )
    }
}

@Composable
private fun ImportedAlert(
    games: Int,
    entries: Int,
    onDismissRequest: () -> Unit
) {
    val gamesText = pluralStringResource(R.plurals.imported_games, count = games, games)
    val entriesText = pluralStringResource(R.plurals.imported_entries, count = entries, entries)
    val palette = MaterialTheme.swiss
    AlertDialog(
        containerColor = palette.surfaceCard,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(20.dp),
        title = { Text(text = stringResource(R.string.imported)) },
        text = {
            Column {
                Text(text = gamesText)
                Text(text = entriesText)
            }
        },
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.ack))
            }
        }
    )
}

@Throws(IOException::class)
private fun readAllBytesCompat(inputStream: InputStream): ByteArray {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        return inputStream.readAllBytes()
    }
    val buf = ByteArray(8192)
    var readLen: Int
    ByteArrayOutputStream().use { outputStream ->
        while (inputStream.read(buf).also { readLen = it } != -1) {
            outputStream.write(buf, 0, readLen)
        }
        return outputStream.toByteArray()
    }
}
