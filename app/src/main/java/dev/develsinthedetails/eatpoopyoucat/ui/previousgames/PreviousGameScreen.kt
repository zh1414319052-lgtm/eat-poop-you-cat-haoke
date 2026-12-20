package dev.develsinthedetails.eatpoopyoucat.ui.previousgames

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import dev.develsinthedetails.eatpoopyoucat.R
import dev.develsinthedetails.eatpoopyoucat.data.Entry
import dev.develsinthedetails.eatpoopyoucat.data.GameWithEntries
import dev.develsinthedetails.eatpoopyoucat.ui.draw.DrawBox
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.Scaffolds
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.Spinner
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.SpinnerScreen
import dev.develsinthedetails.eatpoopyoucat.ui.theme.SwissCard
import dev.develsinthedetails.eatpoopyoucat.ui.theme.SwissPillChip
import dev.develsinthedetails.eatpoopyoucat.ui.theme.swiss
import dev.develsinthedetails.eatpoopyoucat.utilities.AnimatedGifEncoder
import dev.develsinthedetails.eatpoopyoucat.utilities.ImageExport
import dev.develsinthedetails.eatpoopyoucat.utilities.PartyExtrasStore
import dev.develsinthedetails.eatpoopyoucat.utilities.PartyStamp
import dev.develsinthedetails.eatpoopyoucat.utilities.defaultImageFilename
import dev.develsinthedetails.eatpoopyoucat.utilities.getBitmapFromVectorDrawable
import dev.develsinthedetails.eatpoopyoucat.utilities.localDate
import dev.develsinthedetails.eatpoopyoucat.utilities.localTimestamp
import dev.develsinthedetails.eatpoopyoucat.utilities.saveBitmap
import dev.develsinthedetails.eatpoopyoucat.utilities.saveGifBytes
import dev.develsinthedetails.eatpoopyoucat.utilities.shareImageUri
import dev.develsinthedetails.eatpoopyoucat.utilities.shareMultipleImageUris
import dev.develsinthedetails.eatpoopyoucat.viewmodels.PreviousGameViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private enum class ExportFormat {
    LONG_PNG,
    ANIMATED_GIF,
    STORY_CARDS
}

@Composable
fun PreviousGameScreen(
    modifier: Modifier = Modifier,
    viewModel: PreviousGameViewModel = hiltViewModel(),
    startInRevealMode: Boolean = false,
    onBack: () -> Unit,
    onContinueGame: (UUID) -> Unit = {},
    onBackupGame: (games: List<GameWithEntries>?) -> Unit,
    onImportGames: ManagedActivityResultLauncher<String, Uri?>,
) {
    val game by viewModel.gameWithEntries.observeAsState(initial = null)

    if (game != null) {
        val sortedEntries = remember(game!!.entries) {
            game!!.entries.sortedBy { it.sequence }
        }
        val lastEntry = sortedEntries.lastOrNull()
        PreviousGameScreen(
            modifier = modifier,
            entries = sortedEntries,
            startInRevealMode = startInRevealMode,
            onContinueGame = {
                if (lastEntry != null) {
                    onContinueGame(lastEntry.id)
                }
            },
            onBackupGame = { onBackupGame(listOf(game!!)) },
            onImportGame = onImportGames,
            onBack = onBack,
        )
    } else {
        SpinnerScreen()
    }
}

@Composable
fun PreviousGameScreen(
    modifier: Modifier = Modifier,
    entries: List<Entry>,
    startInRevealMode: Boolean = false,
    onBack: () -> Unit,
    onContinueGame: () -> Unit,
    onBackupGame: () -> Unit,
    onImportGame: ManagedActivityResultLauncher<String, Uri?>?,
) {
    val sortedEntries = remember(entries) { entries.sortedBy { it.sequence } }
    val allStamps by PartyExtrasStore.stampsFlow.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val appName = stringResource(id = R.string.app_name)
    val bottomBlurb = stringResource(R.string.is_avalible_on_f_droid_and_google_play, appName)
    val exportingText = stringResource(id = R.string.exporting_image)
    val exportingGifText = stringResource(id = R.string.exporting_gif)
    val exportingCardsText = stringResource(id = R.string.exporting_cards)
    val shareFailedText = stringResource(id = R.string.share_failed)
    val appIcon = remember(context) {
        getBitmapFromVectorDrawable(context, R.mipmap.ic_launcher_round)
    }
    var isExporting by remember { mutableStateOf(false) }
    var showShareFormatDialog by remember { mutableStateOf(false) }
    var isRevealMode by rememberSaveable { mutableStateOf(startInRevealMode && sortedEntries.size > 1) }
    var revealIndex by rememberSaveable { mutableIntStateOf(0) }

    fun stampLabel(stamp: PartyStamp): String = when (stamp) {
        PartyStamp.SPOT_ON -> context.getString(R.string.stamp_spot_on)
        PartyStamp.HILARIOUS -> context.getString(R.string.stamp_hilarious)
        PartyStamp.SOUL_ARTIST -> context.getString(R.string.stamp_soul_artist)
        PartyStamp.PLOT_TWIST -> context.getString(R.string.stamp_plot_twist)
    }

    fun runExport(format: ExportFormat) {
        if (isExporting || sortedEntries.isEmpty()) return
        isExporting = true
        val startToast = when (format) {
            ExportFormat.LONG_PNG -> exportingText
            ExportFormat.ANIMATED_GIF -> exportingGifText
            ExportFormat.STORY_CARDS -> exportingCardsText
        }
        Toast.makeText(context, startToast, Toast.LENGTH_SHORT).show()
        coroutineScope.launch {
            val exporter = ImageExport(
                entries = sortedEntries,
                appIcon = appIcon,
                appName = appName,
                bottomBlurb = bottomBlurb,
                roundSentenceFormatter = { turn ->
                    context.getString(R.string.round_badge_sentence, turn)
                },
                roundDrawingFormatter = { turn ->
                    context.getString(R.string.round_badge_drawing, turn)
                },
                entryStampLabelsProvider = { entry ->
                    PartyExtrasStore.getStamps(entry.id.toString()).map { stampLabel(it) }
                }
            )

            when (format) {
                ExportFormat.LONG_PNG -> {
                    val uri = withContext(Dispatchers.Default) {
                        runCatching {
                            val bmp = exporter.makeBitmap()
                            try {
                                withContext(Dispatchers.IO) { saveBitmap(context, bmp) }
                            } finally {
                                bmp.recycle()
                            }
                        }.getOrNull()
                    }
                    isExporting = false
                    if (uri == null || !shareImageUri(context, uri, "image/png")) {
                        Toast.makeText(context, shareFailedText, Toast.LENGTH_SHORT).show()
                    }
                }
                ExportFormat.ANIMATED_GIF -> {
                    val uri = withContext(Dispatchers.Default) {
                        runCatching {
                            val frames = exporter.makeCardBitmaps(
                                cardWidth = ImageExport.GIF_WIDTH,
                                cardHeight = ImageExport.GIF_HEIGHT
                            )
                            try {
                                val gifBytes = AnimatedGifEncoder.encodeToBytes(
                                    frames = frames,
                                    width = ImageExport.GIF_WIDTH,
                                    height = ImageExport.GIF_HEIGHT,
                                    frameDelayCentis = 220
                                )
                                withContext(Dispatchers.IO) { saveGifBytes(context, gifBytes) }
                            } finally {
                                frames.forEach { it.recycle() }
                            }
                        }.getOrNull()
                    }
                    isExporting = false
                    if (uri == null || !shareImageUri(context, uri, "image/gif")) {
                        Toast.makeText(context, shareFailedText, Toast.LENGTH_SHORT).show()
                    }
                }
                ExportFormat.STORY_CARDS -> {
                    val uris = withContext(Dispatchers.Default) {
                        runCatching {
                            val cards = exporter.makeCardBitmaps(
                                cardWidth = ImageExport.CARD_WIDTH,
                                cardHeight = ImageExport.CARD_HEIGHT
                            )
                            val saved = mutableListOf<Uri>()
                            val base = defaultImageFilename().removeSuffix(".png")
                            try {
                                withContext(Dispatchers.IO) {
                                    cards.forEachIndexed { idx, card ->
                                        val name = "${base}_p${idx + 1}.png"
                                        saveBitmap(context, card, name)?.let { saved.add(it) }
                                    }
                                }
                            } finally {
                                cards.forEach { it.recycle() }
                            }
                            saved
                        }.getOrDefault(emptyList())
                    }
                    isExporting = false
                    if (uris.isEmpty() || !shareMultipleImageUris(context, uris)) {
                        Toast.makeText(context, shareFailedText, Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(
                            context,
                            context.getString(R.string.exported_cards_count, uris.size),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    val firstDate = sortedEntries.firstOrNull()?.createdAt.localDate()
    val baseTitle = pluralStringResource(id = R.plurals.previous_games, count = 1)
    val title = if (firstDate.isNotBlank()) "$baseTitle\n$firstDate" else baseTitle

    Scaffolds.PreviousGame(
        title = title,
        onBackupGame = onBackupGame,
        onImportGame = onImportGame,
        onShareGame = { showShareFormatDialog = true },
        onContinueGame = onContinueGame,
        onBack = onBack,
        floatingActionButton = {
            if (sortedEntries.isNotEmpty() && !isRevealMode) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SmallFloatingActionButton(
                        onClick = {
                            coroutineScope.launch {
                                listState.animateScrollToItem(0)
                            }
                        }
                    ) {
                        Icon(
                            Icons.Rounded.VerticalAlignTop,
                            contentDescription = stringResource(id = R.string.scroll_to_top)
                        )
                    }
                    FloatingActionButton(onClick = onContinueGame) {
                        Icon(
                            Icons.Rounded.Replay,
                            contentDescription = stringResource(id = R.string.continue_previous_game)
                        )
                    }
                    FloatingActionButton(onClick = { showShareFormatDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.share_this_game)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background,
        ) {
            if (isExporting) {
                Spinner()
            }
            if (sortedEntries.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(id = R.string.game_empty_notice),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Mode Switcher Bar: Reveal Theater Mode vs Full List Overview (#2)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isRevealMode) {
                            OutlinedButton(
                                onClick = { isRevealMode = false },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.ViewAgenda, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(id = R.string.reveal_list_button))
                            }
                            FilledTonalButton(
                                onClick = { showShareFormatDialog = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(id = R.string.share_this_game))
                            }
                        } else {
                            FilledTonalButton(
                                onClick = {
                                    revealIndex = 0
                                    isRevealMode = true
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Slideshow, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(id = R.string.reveal_theater_button))
                            }
                        }
                    }

                    if (isRevealMode) {
                        val safeIndex = revealIndex.coerceIn(0, sortedEntries.lastIndex)
                        val currentEntry = sortedEntries[safeIndex]
                        RevealTheaterContent(
                            entry = currentEntry,
                            index = safeIndex,
                            total = sortedEntries.size,
                            activeStamps = allStamps[currentEntry.id.toString()].orEmpty(),
                            onToggleStamp = { stamp ->
                                PartyExtrasStore.toggleStamp(currentEntry.id.toString(), stamp)
                            },
                            onPrev = { if (safeIndex > 0) revealIndex = safeIndex - 1 },
                            onNext = {
                                if (safeIndex < sortedEntries.lastIndex) {
                                    revealIndex = safeIndex + 1
                                } else {
                                    isRevealMode = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(
                                start = 14.dp,
                                end = 14.dp,
                                top = 4.dp,
                                bottom = 96.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            itemsIndexed(
                                items = sortedEntries,
                                key = { _, entry -> entry.id }
                            ) { index, entry ->
                                EntryListItem(
                                    turnNumber = index + 1,
                                    entry = entry,
                                    activeStamps = allStamps[entry.id.toString()].orEmpty(),
                                    onToggleStamp = { stamp ->
                                        PartyExtrasStore.toggleStamp(entry.id.toString(), stamp)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showShareFormatDialog) {
        val palette = MaterialTheme.swiss
        AlertDialog(
            onDismissRequest = { showShareFormatDialog = false },
            containerColor = palette.surfaceCard,
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = stringResource(id = R.string.share_choose_format_title),
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ListItem(
                        headlineContent = { Text(stringResource(id = R.string.share_format_long_png), fontWeight = FontWeight.SemiBold) },
                        supportingContent = { Text(stringResource(id = R.string.share_format_long_png_desc), color = palette.textSecondary) },
                        leadingContent = { Icon(Icons.Rounded.Image, contentDescription = null, tint = palette.textPrimary) },
                        modifier = Modifier.clickable {
                            showShareFormatDialog = false
                            runExport(ExportFormat.LONG_PNG)
                        }
                    )
                    ListItem(
                        headlineContent = { Text(stringResource(id = R.string.share_format_gif), fontWeight = FontWeight.SemiBold) },
                        supportingContent = { Text(stringResource(id = R.string.share_format_gif_desc), color = palette.textSecondary) },
                        leadingContent = { Icon(Icons.Rounded.GifBox, contentDescription = null, tint = palette.vermilion) },
                        modifier = Modifier.clickable {
                            showShareFormatDialog = false
                            runExport(ExportFormat.ANIMATED_GIF)
                        }
                    )
                    ListItem(
                        headlineContent = { Text(stringResource(id = R.string.share_format_cards), fontWeight = FontWeight.SemiBold) },
                        supportingContent = { Text(stringResource(id = R.string.share_format_cards_desc), color = palette.textSecondary) },
                        leadingContent = { Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = palette.textPrimary) },
                        modifier = Modifier.clickable {
                            showShareFormatDialog = false
                            runExport(ExportFormat.STORY_CARDS)
                        }
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showShareFormatDialog = false }) {
                    Text(stringResource(id = R.string.cancel), color = palette.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun RevealTheaterContent(
    entry: Entry,
    index: Int,
    total: Int,
    activeStamps: Set<PartyStamp>,
    onToggleStamp: (PartyStamp) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MaterialTheme.swiss
    val scrollState = rememberScrollState()
    val targetProgress = (index + 1).toFloat() / total.coerceAtLeast(1).toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 400f),
        label = "reveal_progress"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(id = R.string.reveal_step_indicator, index + 1, total),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Icon(
                    imageVector = Icons.Rounded.AutoStories,
                    contentDescription = null,
                    tint = palette.vermilion
                )
            }
            LinearProgressIndicator(
                progress = { animatedProgress },
                color = palette.vermilion,
                trackColor = palette.surfaceSubtle,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.Center
        ) {
            AnimatedContent(
                targetState = Pair(index, entry),
                transitionSpec = {
                    val forward = targetState.first >= initialState.first
                    val enter = fadeIn(tween(200)) + slideInHorizontally(tween(220)) { w ->
                        if (forward) w / 8 else -w / 8
                    }
                    val exit = fadeOut(tween(150)) + slideOutHorizontally(tween(180)) { w ->
                        if (forward) -w / 10 else w / 10
                    }
                    enter togetherWith exit
                },
                label = "reveal_step_card"
            ) { (stepIdx, stepEntry) ->
                EntryListItem(
                    turnNumber = stepIdx + 1,
                    entry = stepEntry,
                    activeStamps = activeStamps,
                    onToggleStamp = onToggleStamp
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp, top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onPrev,
                enabled = index > 0,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(id = R.string.reveal_prev))
            }
            Button(
                onClick = onNext,
                modifier = Modifier
                    .weight(1.4f)
                    .height(50.dp)
            ) {
                Text(
                    text = if (index < total - 1) {
                        stringResource(id = R.string.reveal_next)
                    } else {
                        stringResource(id = R.string.reveal_done)
                    }
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EntryListItem(
    turnNumber: Int,
    entry: Entry,
    activeStamps: Set<PartyStamp> = emptySet(),
    onToggleStamp: (PartyStamp) -> Unit = {}
) {
    val sentence = entry.sentence
    val drawing = entry.drawing
    val playerName = entry.localPlayerName?.takeIf { it.isNotBlank() }
    val createdAt = entry.createdAt.localTimestamp()
    val badgeText = when {
        sentence != null -> stringResource(id = R.string.round_badge_sentence, turnNumber)
        drawing != null -> stringResource(id = R.string.round_badge_drawing, turnNumber)
        else -> "#$turnNumber"
    }

    val palette = MaterialTheme.swiss
    SwissCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (sentence != null) palette.surfaceSubtle else palette.vermilionSoft
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (sentence != null) palette.textPrimary else palette.vermilion,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                if (playerName != null || createdAt.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (playerName != null) {
                            Text(
                                text = playerName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (playerName != null && createdAt.isNotBlank()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "·",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        if (createdAt.isNotBlank()) {
                            Text(
                                text = createdAt,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (sentence != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = sentence,
                        textAlign = TextAlign.Start,
                        fontSize = 19.sp,
                        lineHeight = 26.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
            }

            if (drawing != null) {
                DrawBox(
                    drawingZippedJson = drawing,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Party Stamps Voting Strip (#8)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PartyStamp.entries.forEach { stamp ->
                    val label = when (stamp) {
                        PartyStamp.SPOT_ON -> stringResource(id = R.string.stamp_spot_on)
                        PartyStamp.HILARIOUS -> stringResource(id = R.string.stamp_hilarious)
                        PartyStamp.SOUL_ARTIST -> stringResource(id = R.string.stamp_soul_artist)
                        PartyStamp.PLOT_TWIST -> stringResource(id = R.string.stamp_plot_twist)
                    }
                    SwissPillChip(
                        label = label,
                        selected = activeStamps.contains(stamp),
                        onClick = { onToggleStamp(stamp) },
                        useVermilionWhenSelected = stamp == PartyStamp.HILARIOUS || stamp == PartyStamp.PLOT_TWIST
                    )
                }
            }
        }
    }
}

@Preview(device = "spec:parent=Nexus 7 2013")
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun PreviousGameScreenPreviewWrapper() {
    PreviousGameScreenPreview()
}
