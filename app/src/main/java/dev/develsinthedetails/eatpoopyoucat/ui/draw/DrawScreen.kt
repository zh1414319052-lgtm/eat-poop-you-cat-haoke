package dev.develsinthedetails.eatpoopyoucat.ui.draw

import android.content.res.Configuration
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.GridOff
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import dev.develsinthedetails.eatpoopyoucat.R
import dev.develsinthedetails.eatpoopyoucat.data.Line
import dev.develsinthedetails.eatpoopyoucat.data.LineProperties
import dev.develsinthedetails.eatpoopyoucat.data.LineSegment
import dev.develsinthedetails.eatpoopyoucat.data.Resolution
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.ConfirmDialog
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.ErrorText
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.Scaffolds
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.Spinner
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.SubmitButton
import dev.develsinthedetails.eatpoopyoucat.ui.sentence.CountdownPill
import dev.develsinthedetails.eatpoopyoucat.ui.theme.AppTheme
import dev.develsinthedetails.eatpoopyoucat.ui.theme.drawingBackground
import dev.develsinthedetails.eatpoopyoucat.ui.theme.drawingPen
import dev.develsinthedetails.eatpoopyoucat.ui.theme.swiss
import dev.develsinthedetails.eatpoopyoucat.utilities.BrushPalette
import dev.develsinthedetails.eatpoopyoucat.utilities.DrawingDecodeCache
import dev.develsinthedetails.eatpoopyoucat.viewmodels.BrushSize
import dev.develsinthedetails.eatpoopyoucat.viewmodels.DrawMode
import dev.develsinthedetails.eatpoopyoucat.viewmodels.DrawViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

private data class PreparedLine(
    val line: Line,
    val rawPath: Path,
    val isSinglePoint: Boolean,
)

@Composable
fun DrawScreen(
    drawViewModel: DrawViewModel = hiltViewModel(),
    onNavigateToNextTurn: (String) -> Unit,
    onNavigateToEndedGame: (gameId: String, reveal: Boolean) -> Unit
) {
    val previousEntry by drawViewModel.previousEntry.observeAsState()
    val canUndo by drawViewModel.undoAvailable.collectAsState()
    val canRedo by drawViewModel.redoAvailable.collectAsState()
    val linesState by drawViewModel.drawingLines.collectAsState()
    val currentLineState by drawViewModel.lineSegmentsFlow.collectAsState()
    val currentPropertiesState by drawViewModel.linePropertiesFlow.collectAsState()

    val setCanvasResolution: (IntSize) -> Unit = remember(drawViewModel) {
        { drawViewModel.setCanvasResolution(it.height, it.width) }
    }
    val touchStart: (PointerInputChange) -> Unit = remember(drawViewModel) {
        { drawViewModel.touchStart(it) }
    }
    val touchMove: (PointerInputChange) -> Unit = remember(drawViewModel) {
        { drawViewModel.touchMove(it) }
    }
    val touchEnd: (PointerInputChange) -> Unit = remember(drawViewModel) {
        { drawViewModel.touchUp(it) }
    }
    val setPencilMode: (DrawMode) -> Unit = remember(drawViewModel) {
        { drawViewModel.setPencileMode(it) }
    }
    val setBrushSize: (BrushSize) -> Unit = remember(drawViewModel) {
        { drawViewModel.selectBrushSize(it) }
    }
    val setBrushColor: (Int) -> Unit = remember(drawViewModel) {
        { drawViewModel.selectBrushColor(it) }
    }
    val toggleGridGuide = remember(drawViewModel) { { drawViewModel.toggleGridGuide() } }
    val undo = remember(drawViewModel) { { drawViewModel.undo() } }
    val redo = remember(drawViewModel) { { drawViewModel.redo() } }
    val clearCanvas = remember(drawViewModel) { { drawViewModel.clearCanvas() } }

    val context = LocalContext.current
    val toastNext = stringResource(id = R.string.pass_to_the_next)
    val toastComplete = stringResource(id = R.string.game_complete_toast)
    val toastAutoSubmit = stringResource(id = R.string.timer_expired_autosubmit)

    val timeoutSeconds = drawViewModel.gameConfig?.timeout ?: 0
    var remainingSeconds by remember(timeoutSeconds) { mutableIntStateOf(timeoutSeconds) }
    var showTimeUpDialog by remember { mutableStateOf(false) }

    val onEndedGame = {
        val gameId = previousEntry?.gameId
        if (gameId != null) {
            onNavigateToEndedGame(gameId.toString(), true)
        }
    }

    fun submit(allowMinimumOneStroke: Boolean = false, autoTriggered: Boolean = false) {
        drawViewModel.submitDrawing(
            onNextTurn = { nextEntryId ->
                Toast.makeText(
                    context,
                    if (autoTriggered) toastAutoSubmit else toastNext,
                    Toast.LENGTH_SHORT
                ).show()
                onNavigateToNextTurn(nextEntryId)
            },
            onGameFinished = { gameId ->
                Toast.makeText(context, toastComplete, Toast.LENGTH_SHORT).show()
                onNavigateToEndedGame(gameId, true)
            },
            allowMinimumOneStroke = allowMinimumOneStroke
        )
    }

    LaunchedEffect(timeoutSeconds, remainingSeconds, drawViewModel.isLoading, showTimeUpDialog) {
        if (timeoutSeconds > 0 && !drawViewModel.isLoading && !showTimeUpDialog) {
            if (remainingSeconds > 0) {
                delay(1000L)
                remainingSeconds -= 1
            } else {
                if (linesState.size >= 3) {
                    submit(allowMinimumOneStroke = false, autoTriggered = true)
                } else {
                    showTimeUpDialog = true
                }
            }
        }
    }

    DrawScreen(
        linesState = linesState,
        currentLineState = currentLineState,
        currentPropertiesState = currentPropertiesState,
        setCanvasResolution = setCanvasResolution,
        isLoading = drawViewModel.isLoading,
        touchStart = touchStart,
        touchMove = touchMove,
        touchEnd = touchEnd,
        isError = drawViewModel.isError,
        sentence = previousEntry?.sentence,
        remainingSeconds = if (timeoutSeconds > 0) remainingSeconds else null,
        showGridGuide = drawViewModel.showGridGuide,
        onToggleGridGuide = toggleGridGuide,
        onEndedGame = onEndedGame,
        canUndo = canUndo,
        canRedo = canRedo,
        canClear = linesState.isNotEmpty(),
        drawMode = drawViewModel.drawMode,
        brushSize = drawViewModel.brushSize,
        selectedColorArgb = drawViewModel.selectedColorArgb,
        setPencilMode = setPencilMode,
        setBrushSize = setBrushSize,
        setBrushColor = setBrushColor,
        onUndo = undo,
        onRedo = redo,
        onClear = clearCanvas,
        onSubmit = { submit(allowMinimumOneStroke = false, autoTriggered = false) },
    )

    if (showTimeUpDialog) {
        val palette = MaterialTheme.swiss
        AlertDialog(
            onDismissRequest = {
                showTimeUpDialog = false
                remainingSeconds = 15
            },
            containerColor = palette.surfaceCard,
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(20.dp),
            title = { Text(stringResource(id = R.string.timer_expired_title)) },
            text = { Text(stringResource(id = R.string.timer_expired_empty_drawing), color = palette.textSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showTimeUpDialog = false
                        remainingSeconds = 15
                    }
                ) {
                    Text(stringResource(id = R.string.timer_add_15s))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showTimeUpDialog = false
                        submit(allowMinimumOneStroke = true, autoTriggered = true)
                    }
                ) {
                    Text(stringResource(id = R.string.timer_force_submit))
                }
            }
        )
    }
}

@Composable
private fun DrawScreen(
    linesState: List<Line>,
    currentLineState: List<LineSegment>,
    currentPropertiesState: LineProperties = LineProperties(),
    setCanvasResolution: (IntSize) -> Unit,
    isLoading: Boolean = false,
    touchStart: (PointerInputChange) -> Unit,
    touchMove: (PointerInputChange) -> Unit,
    touchEnd: (PointerInputChange) -> Unit,
    isError: Boolean,
    sentence: String?,
    remainingSeconds: Int? = null,
    showGridGuide: Boolean = false,
    onToggleGridGuide: () -> Unit = {},
    onEndedGame: () -> Unit,
    canUndo: Boolean,
    canRedo: Boolean,
    canClear: Boolean,
    drawMode: DrawMode,
    brushSize: BrushSize,
    selectedColorArgb: Int,
    setPencilMode: (DrawMode) -> Unit,
    setBrushSize: (BrushSize) -> Unit,
    setBrushColor: (Int) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit,
) {
    var showClearConfirm by remember { mutableStateOf(false) }

    Scaffolds.InGame(
        title = stringResource(R.string.draw_turn_title),
        onEnd = onEndedGame,
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp))
            ) {
                ColorPaletteBar(
                    selectedColorArgb = selectedColorArgb,
                    isDrawMode = drawMode == DrawMode.Draw,
                    onSelectColor = setBrushColor
                )
                BrushSizeBar(
                    brushSize = brushSize,
                    onSelectBrushSize = setBrushSize,
                    showGridGuide = showGridGuide,
                    onToggleGridGuide = onToggleGridGuide,
                    canClear = canClear,
                    onRequestClear = { showClearConfirm = true }
                )
                BottomAppBar(
                    actions = {
                        DrawingPropertiesMenu(
                            canUndo = canUndo,
                            canRedo = canRedo,
                            drawMode = drawMode,
                            setPencilMode = setPencilMode,
                            onUndo = onUndo,
                            onRedo = onRedo
                        )
                    },
                    floatingActionButton = {
                        BoxWithConstraints {
                            if (maxWidth < 400.dp) {
                                FloatingActionButton(
                                    onClick = { if (!isLoading) onSubmit() },
                                    containerColor = BottomAppBarDefaults.bottomAppBarFabColor,
                                    elevation = FloatingActionButtonDefaults.bottomAppBarFabElevation()
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Send,
                                        contentDescription = stringResource(R.string.send_description)
                                    )
                                }
                            } else {
                                SubmitButton(enabled = !isLoading, onSubmit = onSubmit)
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 12.dp),
            color = MaterialTheme.colorScheme.background,
        ) {
            if (isLoading) {
                Spinner()
            }
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (remainingSeconds != null) {
                    CountdownPill(
                        secondsLeft = remainingSeconds,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                Sentence(sentence)
                ErrorText(
                    isError,
                    stringResource(id = R.string.drawing_error)
                )
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val side = minOf(maxWidth, maxHeight)
                    Draw(
                        modifier = Modifier.size(side),
                        linesState = linesState,
                        currentLineState = currentLineState,
                        currentPropertiesState = currentPropertiesState,
                        showGridGuide = showGridGuide,
                        setCanvasResolution = setCanvasResolution,
                        touchStart = touchStart,
                        touchMove = touchMove,
                        touchEnd = touchEnd,
                    )
                }
            }
        }
    }

    if (showClearConfirm) {
        ConfirmDialog(
            action = stringResource(id = R.string.clear_canvas_confirm),
            onDismiss = { showClearConfirm = false },
            onConfirm = {
                showClearConfirm = false
                onClear()
            }
        )
    }
}

@Composable
fun ColorPaletteBar(
    selectedColorArgb: Int,
    isDrawMode: Boolean,
    onSelectColor: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val adaptivePen = MaterialTheme.colorScheme.drawingPen
    val colorLabels = listOf(
        stringResource(id = R.string.color_ink),
        stringResource(id = R.string.color_red),
        stringResource(id = R.string.color_orange),
        stringResource(id = R.string.color_yellow),
        stringResource(id = R.string.color_green),
        stringResource(id = R.string.color_blue),
        stringResource(id = R.string.color_purple),
        stringResource(id = R.string.color_brown),
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BrushPalette.colors.forEachIndexed { index, option ->
            val swatchColor = if (option.isAdaptiveInk) adaptivePen else Color(option.argb)
            val isSelected = isDrawMode && selectedColorArgb == option.argb
            val label = colorLabels.getOrElse(index) { "" }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .border(
                        width = if (isSelected) 3.dp else 1.5.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                        },
                        shape = CircleShape
                    )
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .semantics {
                        contentDescription = label
                        semanticsSelected = isSelected
                    }
                    .clickable { onSelectColor(option.argb) }
            )
        }
    }
}

@Composable
private fun BrushSizeBar(
    brushSize: BrushSize,
    onSelectBrushSize: (BrushSize) -> Unit,
    showGridGuide: Boolean,
    onToggleGridGuide: () -> Unit,
    canClear: Boolean,
    onRequestClear: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(id = R.string.brush_size),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            BrushSizeOption(
                selected = brushSize == BrushSize.Thin,
                dotSize = 6.dp,
                description = stringResource(id = R.string.brush_thin),
                onClick = { onSelectBrushSize(BrushSize.Thin) }
            )
            BrushSizeOption(
                selected = brushSize == BrushSize.Medium,
                dotSize = 11.dp,
                description = stringResource(id = R.string.brush_medium),
                onClick = { onSelectBrushSize(BrushSize.Medium) }
            )
            BrushSizeOption(
                selected = brushSize == BrushSize.Thick,
                dotSize = 17.dp,
                description = stringResource(id = R.string.brush_thick),
                onClick = { onSelectBrushSize(BrushSize.Thick) }
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onToggleGridGuide,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        if (showGridGuide) MaterialTheme.colorScheme.secondaryContainer
                        else Color.Transparent
                    )
            ) {
                Icon(
                    imageVector = if (showGridGuide) Icons.Rounded.GridOn else Icons.Rounded.GridOff,
                    contentDescription = stringResource(id = R.string.grid_guide_toggle),
                    tint = if (showGridGuide) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onRequestClear,
                enabled = canClear,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteSweep,
                    contentDescription = stringResource(id = R.string.clear_canvas),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun BrushSizeOption(
    selected: Boolean,
    dotSize: androidx.compose.ui.unit.Dp,
    description: String,
    onClick: () -> Unit,
) {
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    }
    val dotColor = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(bgColor)
            .semantics {
                contentDescription = description
                semanticsSelected = selected
            }
    ) {
        Box(
            modifier = Modifier
                .size(dotSize)
                .clip(CircleShape)
                .background(dotColor)
        )
    }
}

@Composable
private fun Draw(
    modifier: Modifier,
    linesState: List<Line>,
    currentLineState: List<LineSegment>,
    currentPropertiesState: LineProperties = LineProperties(),
    showGridGuide: Boolean = false,
    setCanvasResolution: (IntSize) -> Unit,
    touchStart: (PointerInputChange) -> Unit,
    touchMove: (PointerInputChange) -> Unit,
    touchEnd: (PointerInputChange) -> Unit,
) {
    Box(
        modifier = modifier.padding(4.dp)
    ) {
        DrawBox(
            drawingLines = linesState,
            currentLine = currentLineState,
            currentProperties = currentPropertiesState,
            showGridGuide = showGridGuide,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
                .onPlaced { setCanvasResolution(it.size) }
                .onSizeChanged { setCanvasResolution(it) }
                .dragMotionEvent(
                    onDragStart = touchStart,
                    onDrag = touchMove,
                    onDragEnd = touchEnd
                )
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DrawBox(
    modifier: Modifier = Modifier,
    drawingZippedJson: ByteArray? = null,
    drawingLines: List<Line> = emptyList(),
    currentLine: List<LineSegment> = emptyList(),
    currentProperties: LineProperties = LineProperties(),
    showGridGuide: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val cachedDecoded = remember(drawingZippedJson) {
        DrawingDecodeCache.getOrNull(drawingZippedJson)
    }
    val decodedLines by produceState(
        initialValue = cachedDecoded ?: emptyList(),
        key1 = drawingZippedJson
    ) {
        if (cachedDecoded != null) {
            value = cachedDecoded
        } else if (drawingZippedJson != null && drawingZippedJson.isNotEmpty()) {
            value = withContext(Dispatchers.Default) {
                DrawingDecodeCache.decode(drawingZippedJson)
            }
        } else {
            value = emptyList()
        }
    }

    val baseLines = if (drawingLines.isNotEmpty()) drawingLines else decodedLines

    val preparedBaseLines = remember(baseLines) {
        baseLines.map { line ->
            PreparedLine(
                line = line,
                rawPath = line.toPath(),
                isSinglePoint = line.lineSegments.size == 2 &&
                    line.lineSegments[0] == line.lineSegments[1]
            )
        }
    }

    val activePreparedLine = remember(currentLine, currentProperties) {
        if (currentLine.isEmpty()) {
            null
        } else {
            val activeLine = Line(currentLine, currentProperties)
            PreparedLine(
                line = activeLine,
                rawPath = activeLine.toPath(),
                isSinglePoint = currentLine.size == 2 && currentLine[0] == currentLine[1]
            )
        }
    }

    val drawingBackground = MaterialTheme.colorScheme.drawingBackground
    val drawingPen = MaterialTheme.colorScheme.drawingPen
    val borderColor = MaterialTheme.swiss.borderChip
    val gridLineColor = MaterialTheme.swiss.textSecondary.copy(alpha = 0.24f)
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f) }

    val clickableModifier = if (onClick != null || onLongClick != null) {
        Modifier.combinedClickable(
            onClick = { onClick?.invoke() },
            onLongClick = { onLongClick?.invoke() }
        )
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .padding(8.dp)
            .shadow(4.dp, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .background(drawingBackground)
            .border(BorderStroke(2.dp, borderColor), RoundedCornerShape(8.dp))
            .then(clickableModifier),
        contentDescription = stringResource(R.string.user_made_drawing)
    ) {
        val currentResolution = Resolution(
            height = size.height.toInt(),
            width = size.width.toInt()
        )
        if (currentResolution.width <= 0 || currentResolution.height <= 0) return@Canvas

        fun drawPrepared(prepared: PreparedLine) {
            val line = prepared.line
            val drawColor = BrushPalette.resolveStrokeColor(
                storedColorArgb = line.properties.color,
                eraseMode = line.properties.eraseMode,
                canvasBackground = drawingBackground,
                adaptivePenColor = drawingPen
            )
            val needsScale = line.resolution.height > 0 &&
                line.resolution.width > 0 &&
                (line.resolution.height != currentResolution.height ||
                    line.resolution.width != currentResolution.width)

            val pathToDraw = if (needsScale) {
                DrawViewModel.scalePath(prepared.rawPath, currentResolution, line.resolution)
            } else {
                prepared.rawPath
            }
            val scaledStroke = if (needsScale) {
                DrawViewModel.scaleStroke(currentResolution, line.resolution, line.properties.strokeWidth)
            } else {
                line.properties.strokeWidth
            }

            if (prepared.isSinglePoint) {
                val bounds = pathToDraw.getBounds()
                drawCircle(
                    color = drawColor,
                    radius = scaledStroke / 2f,
                    center = Offset(bounds.left, bounds.top),
                    blendMode = line.properties.blendMode()
                )
            } else {
                drawPath(
                    color = drawColor,
                    path = pathToDraw,
                    style = Stroke(
                        width = scaledStroke,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    ),
                    blendMode = line.properties.blendMode()
                )
            }
        }

        for (i in preparedBaseLines.indices) {
            drawPrepared(preparedBaseLines[i])
        }
        activePreparedLine?.let { drawPrepared(it) }

        if (showGridGuide) {
            val thirdW = size.width / 3f
            val thirdH = size.height / 3f
            drawLine(gridLineColor, Offset(thirdW, 0f), Offset(thirdW, size.height), strokeWidth = 2f, pathEffect = dashEffect)
            drawLine(gridLineColor, Offset(thirdW * 2f, 0f), Offset(thirdW * 2f, size.height), strokeWidth = 2f, pathEffect = dashEffect)
            drawLine(gridLineColor, Offset(0f, thirdH), Offset(size.width, thirdH), strokeWidth = 2f, pathEffect = dashEffect)
            drawLine(gridLineColor, Offset(0f, thirdH * 2f), Offset(size.width, thirdH * 2f), strokeWidth = 2f, pathEffect = dashEffect)
        }
    }
}

@Composable
private fun DrawingPropertiesMenu(
    canUndo: Boolean = false,
    canRedo: Boolean = false,
    drawMode: DrawMode,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    setPencilMode: (DrawMode) -> Unit,
) {
    IconButton(
        onClick = { setPencilMode(DrawMode.Draw) },
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color = selectedBackground(drawMode, DrawMode.Draw))
    ) {
        Icon(
            Icons.Rounded.Draw,
            tint = selectedTint(drawMode, DrawMode.Draw),
            contentDescription = stringResource(id = R.string.draw),
            modifier = Modifier.size(28.dp),
        )
    }
    IconButton(
        onClick = { setPencilMode(DrawMode.Erase) },
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color = selectedBackground(drawMode, DrawMode.Erase))
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_eraser_black_24),
            tint = selectedTint(drawMode, DrawMode.Erase),
            contentDescription = stringResource(id = R.string.erase),
            modifier = Modifier.size(28.dp),
        )
    }
    IconButton(
        onClick = onUndo,
        enabled = canUndo,
    ) {
        Icon(
            Icons.AutoMirrored.Rounded.Undo,
            contentDescription = stringResource(id = R.string.undo),
            modifier = Modifier.size(28.dp),
        )
    }
    IconButton(
        onClick = onRedo,
        enabled = canRedo
    ) {
        Icon(
            Icons.AutoMirrored.Rounded.Redo,
            contentDescription = stringResource(id = R.string.redo),
            modifier = Modifier.size(28.dp),
        )
    }
}

@Composable
private fun selectedTint(selected: DrawMode, drawMode: DrawMode) =
    if (drawMode == selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

@Composable
private fun selectedBackground(selected: DrawMode, drawMode: DrawMode) =
    if (drawMode == selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceColorAtElevation(
        3.dp
    )

@Composable
fun Sentence(sentence: String?) {
    if (sentence.isNullOrBlank()) return
    val palette = MaterialTheme.swiss
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(color = palette.surfaceCard)
            .border(BorderStroke(1.dp, palette.borderSubtle), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            modifier = Modifier.padding(PaddingValues(bottom = 2.dp)),
            text = stringResource(R.string.no_letters_or_numbers),
            style = MaterialTheme.typography.labelSmall,
            color = palette.vermilion
        )
        Text(
            text = sentence,
            color = palette.textPrimary,
            fontSize = 17.sp,
            lineHeight = 23.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview
@Composable
fun PreviewDawingWithSentance() {
    val lines =
        Json.decodeFromString<List<Line>>(dev.develsinthedetails.eatpoopyoucat.utilities.catTestDrawingLinesInJson)
    val sentence =
        stringResource(id = R.string.a_cat_winks_at_you_with_the_grace_of_a_very_sleepy_toddler)
    AppTheme {
        DrawScreen(
            linesState = lines,
            currentLineState = emptyList(),
            currentPropertiesState = LineProperties(),
            setCanvasResolution = {},
            isLoading = false,
            touchStart = {},
            touchMove = {},
            touchEnd = {},
            isError = false,
            sentence = sentence,
            remainingSeconds = 45,
            showGridGuide = true,
            onEndedGame = {},
            onRedo = {},
            onUndo = {},
            onClear = {},
            onSubmit = {},
            canUndo = true,
            canRedo = false,
            canClear = true,
            drawMode = DrawMode.Draw,
            brushSize = BrushSize.Medium,
            selectedColorArgb = BrushPalette.ADAPTIVE_INK_ARGB,
            setPencilMode = {},
            setBrushSize = {},
            setBrushColor = {},
        )
    }
}
