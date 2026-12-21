package dev.develsinthedetails.eatpoopyoucat.ui.lan

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.GridOff
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import dev.develsinthedetails.eatpoopyoucat.ui.theme.SwissPillChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import dev.develsinthedetails.eatpoopyoucat.R
import dev.develsinthedetails.eatpoopyoucat.lan.LanAssignment
import dev.develsinthedetails.eatpoopyoucat.lan.LanChain
import dev.develsinthedetails.eatpoopyoucat.lan.LanRoomStatus
import dev.develsinthedetails.eatpoopyoucat.ui.draw.DrawBox
import dev.develsinthedetails.eatpoopyoucat.ui.draw.Sentence
import dev.develsinthedetails.eatpoopyoucat.ui.draw.dragMotionEvent
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.ErrorText
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.Scaffolds
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.Spinner
import dev.develsinthedetails.eatpoopyoucat.ui.sentence.CountdownPill
import dev.develsinthedetails.eatpoopyoucat.ui.theme.drawingPen
import dev.develsinthedetails.eatpoopyoucat.utilities.BrushPalette
import dev.develsinthedetails.eatpoopyoucat.viewmodels.BrushSize
import dev.develsinthedetails.eatpoopyoucat.viewmodels.DrawMode
import dev.develsinthedetails.eatpoopyoucat.viewmodels.LanSessionMode
import dev.develsinthedetails.eatpoopyoucat.viewmodels.LanViewModel

@Composable
fun LanMultiplayerScreen(
    viewModel: LanViewModel = hiltViewModel(),
    onBack: () -> Unit,
    onOpenSavedGame: (String) -> Unit,
) {
    val status by viewModel.roomStatus.collectAsState()
    val drawingLines by viewModel.drawingLines.collectAsState()
    val lineSegments by viewModel.lineSegments.collectAsState()
    val lineProperties by viewModel.lineProperties.collectAsState()
    val context = LocalContext.current
    var isCanvasTouching by remember { mutableStateOf(false) }

    fun handleExit() {
        viewModel.leaveOrStopRoom()
        onBack()
    }

    BackHandler {
        if (viewModel.sessionMode != LanSessionMode.IDLE) {
            viewModel.leaveOrStopRoom()
        } else {
            onBack()
        }
    }

    Scaffolds.Backable(
        title = stringResource(R.string.lan_title),
        onBack = { handleExit() }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState(), enabled = !isCanvasTouching)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val currentStatus = status
                    when {
                        viewModel.sessionMode == LanSessionMode.IDLE || currentStatus == null -> {
                            LanSetupContent(viewModel = viewModel)
                        }

                        currentStatus.phase == "LOBBY" -> {
                            LanLobbyContent(
                                viewModel = viewModel,
                                status = currentStatus,
                                onCopyUrl = { url ->
                                    copyToClipboard(context, url)
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.lan_url_copied),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                        }

                        currentStatus.phase == "PLAYING" -> {
                            LanPlayingContent(
                                viewModel = viewModel,
                                status = currentStatus,
                                drawingLines = drawingLines,
                                lineSegments = lineSegments,
                                lineProperties = lineProperties,
                                onCanvasTouchingChanged = { isCanvasTouching = it },
                            )
                        }

                        currentStatus.phase == "FINISHED" -> {
                            LanFinishedContent(
                                viewModel = viewModel,
                                status = currentStatus,
                                onOpenSavedGame = onOpenSavedGame,
                            )
                        }
                    }

                    viewModel.errorMessage?.let { msg ->
                        ErrorText(isError = true, textToDisplay = msg)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LanSetupContent(viewModel: LanViewModel) {
    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Wifi,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.lan_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = stringResource(R.string.lan_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = viewModel.playerName,
                onValueChange = { viewModel.updatePlayerName(it) },
                label = { Text(stringResource(R.string.lan_your_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            TabRow(selectedTabIndex = viewModel.selectedTabIndex) {
                Tab(
                    selected = viewModel.selectedTabIndex == 0,
                    onClick = { viewModel.selectTab(0) },
                    text = { Text(stringResource(R.string.lan_host_tab)) }
                )
                Tab(
                    selected = viewModel.selectedTabIndex == 1,
                    onClick = { viewModel.selectTab(1) },
                    text = { Text(stringResource(R.string.lan_join_tab)) }
                )
            }

            if (viewModel.selectedTabIndex == 0) {
                Text(
                    text = stringResource(R.string.turn_timer_label),
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(0, 30, 60, 90).forEach { seconds ->
                        val label = if (seconds == 0) {
                            stringResource(R.string.timer_off)
                        } else {
                            stringResource(R.string.timer_seconds, seconds)
                        }
                        SwissPillChip(
                            label = label,
                            selected = viewModel.hostTimeoutSeconds == seconds,
                            onClick = { viewModel.updateHostTimeout(seconds) },
                            useVermilionWhenSelected = true
                        )
                    }
                }

                Button(
                    onClick = { viewModel.startHostRoom() },
                    enabled = !viewModel.isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (viewModel.isBusy) {
                        Spinner()
                    } else {
                        Icon(Icons.Rounded.Wifi, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.lan_create_room))
                    }
                }
            } else {
                OutlinedTextField(
                    value = viewModel.joinAddressInput,
                    onValueChange = { viewModel.updateJoinAddress(it) },
                    label = { Text(stringResource(R.string.lan_enter_address)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { viewModel.joinRoom() }),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Button(
                    onClick = { viewModel.joinRoom() },
                    enabled = !viewModel.isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (viewModel.isBusy) {
                        Spinner()
                    } else {
                        Text(stringResource(R.string.lan_join_button))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LanLobbyContent(
    viewModel: LanViewModel,
    status: LanRoomStatus,
    onCopyUrl: (String) -> Unit,
) {
    val isHost = viewModel.sessionMode == LanSessionMode.HOSTING

    if (isHost && viewModel.hostRoomUrl != null) {
        val roomUrl = viewModel.hostRoomUrl!!
        ElevatedCard(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.lan_room_address),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = roomUrl,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        IconButton(
                            onClick = { onCopyUrl(roomUrl) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.lan_copy_url),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                viewModel.hostQrMatrix?.let { matrix ->
                    QrCodeCard(matrix = matrix)
                }

                Text(
                    text = stringResource(R.string.lan_scan_qr_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.lan_players_header, status.players.size),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                status.players.forEach { player ->
                    val label = if (player.isHost) {
                        "${player.name} (${stringResource(R.string.lan_host_badge)})"
                    } else {
                        player.name
                    }
                    AssistChip(
                        onClick = {},
                        label = { Text(label) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Person, contentDescription = null)
                        }
                    )
                }
            }

            if (isHost) {
                Button(
                    onClick = { viewModel.startMatchAsHost() },
                    enabled = status.players.size >= 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.lan_start_match))
                }
                if (status.players.size < 2) {
                    Text(
                        text = stringResource(R.string.lan_need_two_players),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.lan_waiting_host),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            OutlinedButton(
                onClick = { viewModel.leaveOrStopRoom() },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.Stop, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(
                        if (isHost) R.string.lan_stop_room else R.string.lan_leave_button
                    )
                )
            }
        }
    }
}

@Composable
private fun LanPlayingContent(
    viewModel: LanViewModel,
    status: LanRoomStatus,
    drawingLines: List<dev.develsinthedetails.eatpoopyoucat.data.Line>,
    lineSegments: List<dev.develsinthedetails.eatpoopyoucat.data.LineSegment>,
    lineProperties: dev.develsinthedetails.eatpoopyoucat.data.LineProperties,
    onCanvasTouchingChanged: (Boolean) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(
                    R.string.lan_round_progress,
                    status.currentRound + 1,
                    status.totalRounds,
                    status.submittedPlayerIds.size,
                    status.players.size
                ),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            if (status.timeoutSeconds > 0) {
                CountdownPill(secondsLeft = status.remainingSeconds)
            }
        }
    }

    val assignment: LanAssignment? = status.myAssignment
    if (assignment == null || assignment.alreadySubmitted) {
        ElevatedCard(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = stringResource(
                        R.string.lan_waiting_others,
                        status.submittedPlayerIds.size,
                        status.players.size
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    if (assignment.taskType == "WRITE") {
        LanWriteCard(viewModel = viewModel, assignment = assignment)
    } else {
        LanDrawCard(
            viewModel = viewModel,
            assignment = assignment,
            drawingLines = drawingLines,
            lineSegments = lineSegments,
            lineProperties = lineProperties,
            onCanvasTouchingChanged = onCanvasTouchingChanged
        )
    }
}

@Composable
private fun LanWriteCard(
    viewModel: LanViewModel,
    assignment: LanAssignment,
) {
    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val prevLines = assignment.promptLines
            if (!prevLines.isNullOrEmpty()) {
                DrawBox(
                    drawingLines = prevLines,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(
                        if (prevLines.isNullOrEmpty()) R.string.write_a_funny_sentence
                        else R.string.write_a_sentence_to_describe_this_drawing
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (prevLines.isNullOrEmpty()) {
                    AssistChip(
                        onClick = { viewModel.fillRandomPrompt() },
                        label = { Text(stringResource(R.string.random_idea_button)) },
                        leadingIcon = { Icon(Icons.Rounded.Casino, contentDescription = null) }
                    )
                }
            }

            OutlinedTextField(
                value = viewModel.sentenceDraft,
                onValueChange = { viewModel.updateSentenceDraft(it) },
                placeholder = { Text(stringResource(R.string.enter_a_sentence)) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Button(
                onClick = { viewModel.submitCurrentTurn() },
                enabled = !viewModel.isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.lan_submit_turn))
            }
        }
    }
}

@Composable
private fun LanDrawCard(
    viewModel: LanViewModel,
    assignment: LanAssignment,
    drawingLines: List<dev.develsinthedetails.eatpoopyoucat.data.Line>,
    lineSegments: List<dev.develsinthedetails.eatpoopyoucat.data.LineSegment>,
    lineProperties: dev.develsinthedetails.eatpoopyoucat.data.LineProperties,
    onCanvasTouchingChanged: (Boolean) -> Unit,
) {
    DisposableEffect(Unit) {
        onDispose { onCanvasTouchingChanged(false) }
    }
    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Sentence(sentence = assignment.promptSentence)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                DrawBox(
                    drawingLines = drawingLines,
                    currentLine = lineSegments,
                    currentProperties = lineProperties,
                    showGridGuide = viewModel.showGridGuide,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                        .onPlaced { viewModel.setCanvasResolution(it.size.height, it.size.width) }
                        .onSizeChanged { viewModel.setCanvasResolution(it.height, it.width) }
                        .dragMotionEvent(
                            onDragStart = {
                                onCanvasTouchingChanged(true)
                                viewModel.touchStart(it)
                            },
                            onDrag = { viewModel.touchMove(it) },
                            onDragEnd = {
                                viewModel.touchUp(it)
                                onCanvasTouchingChanged(false)
                            }
                        )
                )
            }

            // 8-color swatches
            val adaptivePen = MaterialTheme.colorScheme.drawingPen
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrushPalette.colors.forEach { option ->
                    val displayColor = if (option.isAdaptiveInk) adaptivePen else Color(option.argb)
                    val selected = viewModel.drawMode == DrawMode.Draw &&
                        viewModel.selectedColorArgb == option.argb
                    Box(
                        modifier = Modifier
                            .size(if (selected) 34.dp else 28.dp)
                            .clip(CircleShape)
                            .background(displayColor)
                            .border(
                                width = if (selected) 3.dp else 1.5.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape
                            )
                            .clickable { viewModel.selectBrushColor(option.argb) }
                    )
                }
            }

            // Tools & brush size row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = { viewModel.selectDrawMode(DrawMode.Draw) },
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (viewModel.drawMode == DrawMode.Draw)
                                    MaterialTheme.colorScheme.secondaryContainer
                                else Color.Transparent
                            )
                    ) {
                        Icon(Icons.Rounded.Draw, contentDescription = stringResource(R.string.draw))
                    }
                    IconButton(
                        onClick = { viewModel.selectDrawMode(DrawMode.Erase) },
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (viewModel.drawMode == DrawMode.Erase)
                                    MaterialTheme.colorScheme.secondaryContainer
                                else Color.Transparent
                            )
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_eraser_black_24),
                            contentDescription = stringResource(R.string.erase)
                        )
                    }
                    IconButton(
                        onClick = { viewModel.toggleGridGuide() },
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (viewModel.showGridGuide)
                                    MaterialTheme.colorScheme.secondaryContainer
                                else Color.Transparent
                            )
                    ) {
                        Icon(
                            imageVector = if (viewModel.showGridGuide) Icons.Rounded.GridOn else Icons.Rounded.GridOff,
                            contentDescription = stringResource(R.string.grid_guide_toggle)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        BrushSize.Thin to 6.dp,
                        BrushSize.Medium to 11.dp,
                        BrushSize.Thick to 16.dp
                    ).forEach { (sizeEnum, dotSize) ->
                        val selected = viewModel.brushSize == sizeEnum
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                                .clickable { viewModel.selectBrushSize(sizeEnum) },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(dotSize)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onPrimaryContainer)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { viewModel.undo() }, enabled = viewModel.canUndo()) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = stringResource(R.string.undo))
                    }
                    IconButton(onClick = { viewModel.redo() }, enabled = viewModel.canRedo()) {
                        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = stringResource(R.string.redo))
                    }
                    IconButton(onClick = { viewModel.clearCanvas() }, enabled = viewModel.canUndo()) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = stringResource(R.string.clear_canvas))
                    }
                }

                Button(
                    onClick = { viewModel.submitCurrentTurn() },
                    enabled = !viewModel.isBusy,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.lan_submit_turn))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LanFinishedContent(
    viewModel: LanViewModel,
    status: LanRoomStatus,
    onOpenSavedGame: (String) -> Unit,
) {
    val chains = status.finishedChains.orEmpty()
    val savedIds = status.savedGameIds
    val isHost = viewModel.sessionMode == LanSessionMode.HOSTING
    var selectedChainIdx by rememberSaveable { mutableIntStateOf(0) }

    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.lan_all_finished_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            if (isHost && savedIds.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.lan_saved_chains_notice, savedIds.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                chains.forEachIndexed { idx, chain ->
                    val savedId = savedIds.getOrNull(idx)
                    if (savedId != null) {
                        FilledTonalButton(
                            onClick = { onOpenSavedGame(savedId) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Slideshow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    R.string.lan_chain_label,
                                    idx + 1,
                                    chain.ownerName
                                )
                            )
                        }
                    }
                }
            }

            if (chains.isNotEmpty()) {
                HorizontalDivider()
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    chains.forEachIndexed { idx, chain ->
                        SwissPillChip(
                            label = stringResource(R.string.lan_chain_label, idx + 1, chain.ownerName),
                            selected = selectedChainIdx == idx,
                            onClick = { selectedChainIdx = idx },
                            useVermilionWhenSelected = false
                        )
                    }
                }

                val activeChain: LanChain? = chains.getOrNull(selectedChainIdx.coerceIn(0, chains.lastIndex))
                activeChain?.entries?.forEachIndexed { stepIdx, entry ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "#${stepIdx + 1} · ${entry.playerName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            if (!entry.sentence.isNullOrBlank()) {
                                Text(
                                    text = entry.sentence,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else if (!entry.lines.isNullOrEmpty()) {
                                DrawBox(
                                    drawingLines = entry.lines,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            if (isHost) {
                Button(
                    onClick = { viewModel.playAgainAsHost() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.lan_play_again))
                }
            }
            OutlinedButton(
                onClick = { viewModel.leaveOrStopRoom() },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    stringResource(
                        if (isHost) R.string.lan_stop_room else R.string.lan_leave_button
                    )
                )
            }
        }
    }
}

@Composable
private fun QrCodeCard(matrix: Array<BooleanArray>) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, Color(0xFFE0E0E0))
    ) {
        Canvas(
            modifier = Modifier
                .size(204.dp)
                .padding(12.dp)
        ) {
            val quiet = 4
            val count = matrix.size
            val totalModules = count + quiet * 2
            val cellSize = size.minDimension / totalModules.toFloat()
            drawRect(color = Color.White, size = size)
            for (r in 0 until count) {
                val row = matrix[r]
                for (c in 0 until count) {
                    if (row[c]) {
                        drawRect(
                            color = Color.Black,
                            topLeft = Offset((c + quiet) * cellSize, (r + quiet) * cellSize),
                            size = Size(cellSize + 0.5f, cellSize + 0.5f)
                        )
                    }
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("LAN Room URL", text))
}
