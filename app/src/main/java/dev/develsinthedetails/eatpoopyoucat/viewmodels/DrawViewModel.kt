package dev.develsinthedetails.eatpoopyoucat.viewmodels

import android.graphics.Matrix
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.lifecycle.LiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.develsinthedetails.eatpoopyoucat.SharedPref
import dev.develsinthedetails.eatpoopyoucat.data.AppRepository
import dev.develsinthedetails.eatpoopyoucat.data.Coordinates
import dev.develsinthedetails.eatpoopyoucat.data.Entry
import dev.develsinthedetails.eatpoopyoucat.data.Game
import dev.develsinthedetails.eatpoopyoucat.data.Line
import dev.develsinthedetails.eatpoopyoucat.data.LineProperties
import dev.develsinthedetails.eatpoopyoucat.data.LineSegment
import dev.develsinthedetails.eatpoopyoucat.data.Resolution
import dev.develsinthedetails.eatpoopyoucat.utilities.BrushPalette
import dev.develsinthedetails.eatpoopyoucat.utilities.Gzip
import dev.develsinthedetails.eatpoopyoucat.utilities.ID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min

enum class BrushSize(val drawStroke: Float, val eraseStroke: Float) {
    Thin(drawStroke = 6f, eraseStroke = 28f),
    Medium(drawStroke = 12f, eraseStroke = 48f),
    Thick(drawStroke = 24f, eraseStroke = 72f)
}

@HiltViewModel
class DrawViewModel @Inject constructor(
    state: SavedStateHandle,
    private val repository: AppRepository,
) : ViewModel() {

    var drawMode: DrawMode by mutableStateOf(DrawMode.Draw)
        private set
    var brushSize: BrushSize by mutableStateOf(BrushSize.Medium)
        private set
    var selectedColorArgb: Int by mutableIntStateOf(BrushPalette.ADAPTIVE_INK_ARGB)
        private set
    var showGridGuide: Boolean by mutableStateOf(SharedPref.showGridGuide())
        private set
    var gameConfig: Game? by mutableStateOf(null)
        private set

    private var currentX = 0f
    private var currentY = 0f

    private var currentResolution: Resolution = Resolution(0, 0)

    private val _lineProperties = MutableStateFlow(
        LineProperties(
            strokeWidth = BrushSize.Medium.drawStroke,
            color = BrushPalette.ADAPTIVE_INK_ARGB
        )
    )
    val linePropertiesFlow: StateFlow<LineProperties> = _lineProperties.asStateFlow()
    val lineProps = _lineProperties.asLiveData()

    private val playerId = SharedPref.playerId()
    var isError: Boolean by mutableStateOf(false)
        private set
    var isLoading: Boolean by mutableStateOf(false)
        private set

    private val previousEntryId: String = checkNotNull(state.get<String>(ID))
    private val prevEnt = repository.getEntry(previousEntryId)
    val previousEntry: LiveData<Entry?> = prevEnt.asLiveData()

    val entryId = UUID.randomUUID().toString()

    // Retained field name for compatibility with DrawViewModelTest reflection
    var drawingLines = MutableStateFlow(listOf<Line>())
        private set
    private val undoneLines = MutableStateFlow(listOf<Line>())
    private val clearedSnapshots = MutableStateFlow(listOf<List<Line>>())

    private val _lineSegments: MutableStateFlow<List<LineSegment>> = MutableStateFlow(listOf())
    val lineSegmentsFlow: StateFlow<List<LineSegment>> = _lineSegments.asStateFlow()
    val lineSeg = _lineSegments.asLiveData()

    private val _undoAvailable = MutableStateFlow(false)
    val undoAvailable: StateFlow<Boolean> = _undoAvailable.asStateFlow()

    private val _redoAvailable = MutableStateFlow(false)
    val redoAvailable: StateFlow<Boolean> = _redoAvailable.asStateFlow()

    init {
        viewModelScope.launch {
            val prev = repository.getEntryAsync(previousEntryId)
            if (prev != null) {
                gameConfig = repository.getGameWithEntriesAsync(prev.gameId)?.game
            }
        }
    }

    private fun refreshHistoryFlags() {
        _undoAvailable.value = drawingLines.value.isNotEmpty() || clearedSnapshots.value.isNotEmpty()
        _redoAvailable.value = undoneLines.value.isNotEmpty()
    }

    fun clearCanvas() {
        val current = drawingLines.value
        if (current.isEmpty()) return
        clearedSnapshots.value = clearedSnapshots.value + listOf(current)
        drawingLines.value = emptyList()
        undoneLines.value = emptyList()
        _lineSegments.value = emptyList()
        isError = false
        refreshHistoryFlags()
    }

    // Overload preserved for DrawViewModelTest compatibility
    fun isValidDrawing(onNavigateToSentence: () -> Unit): Boolean {
        return submitDrawing(
            onNextTurn = { onNavigateToSentence() },
            onGameFinished = { onNavigateToSentence() },
            allowMinimumOneStroke = false
        )
    }

    fun submitDrawing(
        onNextTurn: (String) -> Unit,
        onGameFinished: (String) -> Unit,
        allowMinimumOneStroke: Boolean = false
    ): Boolean {
        if (isLoading) return false
        val prev = previousEntry.value
        val minStrokes = if (allowMinimumOneStroke) 0 else 3
        if (drawingLines.value.count() < minStrokes
            || currentResolution.height == 0
            || currentResolution.width == 0
            || prev == null
        ) {
            isError = true
            return false
        }
        isLoading = true
        val linesSnapshot = drawingLines.value
        val turnLimit = gameConfig?.turns
        viewModelScope.launch {
            try {
                val compressedDrawing = withContext(Dispatchers.Default) {
                    Gzip.compress(Json.encodeToString(linesSnapshot))
                }
                val nextSeq = prev.sequence.inc()
                val newEntry: Entry = prev.copy(
                    id = UUID.fromString(entryId),
                    localPlayerName = SharedPref.read(SharedPref.NICKNAME, null),
                    sentence = null,
                    drawing = compressedDrawing,
                    sequence = nextSeq,
                    playerId = playerId,
                    createdAt = null
                )
                repository.createEntry(newEntry)
                SharedPref.write(SharedPref.NICKNAME, null)
                val completedTurnsCount = nextSeq + 1
                if (turnLimit != null && turnLimit > 0 && completedTurnsCount >= turnLimit) {
                    onGameFinished(prev.gameId.toString())
                } else {
                    onNextTurn(entryId)
                }
            } finally {
                isLoading = false
            }
        }
        return true
    }

    fun touchStart(inputChange: PointerInputChange) {
        isError = false
        undoneLines.value = emptyList()
        clearedSnapshots.value = emptyList()
        refreshHistoryFlags()

        currentX = normalizeLocationX(inputChange.position.x)
        currentY = normalizeLocationY(inputChange.position.y)
        _lineSegments.value = listOf(
            LineSegment(
                Coordinates(currentX, currentY),
                Coordinates(currentX, currentY)
            )
        )
        inputChange.consume()
    }

    fun touchMove(inputChange: PointerInputChange) {
        currentX = normalizeLocationX(currentX)
        currentY = normalizeLocationY(currentY)
        val motionTouchEventX = normalizeLocationX(inputChange.position.x)
        val motionTouchEventY = normalizeLocationY(inputChange.position.y)
        _lineSegments.value = _lineSegments.value + LineSegment(
            Coordinates(currentX, currentY),
            Coordinates(motionTouchEventX, motionTouchEventY)
        )
        currentX = motionTouchEventX
        currentY = motionTouchEventY
        inputChange.consume()
    }

    private fun normalizeLocation(coord: Float, canvasDimension: Int): Float {
        if (canvasDimension <= 0) return coord
        val halfStroke = (_lineProperties.value.strokeWidth / 2f).coerceAtMost(canvasDimension / 2f)
        return max(halfStroke, min(canvasDimension.toFloat() - halfStroke, coord))
    }

    private fun normalizeLocationX(x: Float): Float {
        return normalizeLocation(x, currentResolution.width)
    }

    private fun normalizeLocationY(y: Float): Float {
        return normalizeLocation(y, currentResolution.height)
    }

    fun touchUp(inputChange: PointerInputChange) {
        currentX = normalizeLocationX(currentX)
        currentY = normalizeLocationY(currentY)
        val motionTouchEventX = normalizeLocationX(inputChange.position.x)
        val motionTouchEventY = normalizeLocationY(inputChange.position.y)
        val finalSegments = _lineSegments.value + LineSegment(
            Coordinates(currentX, currentY),
            Coordinates(motionTouchEventX, motionTouchEventY)
        )
        val daLineProperties = _lineProperties.value.copy()
        drawingLines.value = drawingLines.value + Line(
            lineSegments = finalSegments,
            properties = daLineProperties,
            resolution = Resolution(height = currentResolution.height, width = currentResolution.width)
        )
        _lineSegments.value = emptyList()
        undoneLines.value = emptyList()
        refreshHistoryFlags()
        inputChange.consume()
    }

    fun undo() {
        val current = drawingLines.value
        if (current.isNotEmpty()) {
            val popped = current.last()
            drawingLines.value = current.dropLast(1)
            undoneLines.value = undoneLines.value + popped
        } else if (clearedSnapshots.value.isNotEmpty()) {
            val restored = clearedSnapshots.value.last()
            clearedSnapshots.value = clearedSnapshots.value.dropLast(1)
            drawingLines.value = restored
        }
        refreshHistoryFlags()
    }

    fun redo() {
        val undone = undoneLines.value
        if (undone.isNotEmpty()) {
            val popped = undone.last()
            undoneLines.value = undone.dropLast(1)
            drawingLines.value = drawingLines.value + popped
            refreshHistoryFlags()
        }
    }

    fun setCanvasResolution(height: Int, width: Int) {
        if (height > 0 && width > 0) {
            currentResolution = Resolution(height, width)
        }
    }

    fun setPencileMode(mode: DrawMode) {
        drawMode = mode
        updateLineProperties()
    }

    fun selectBrushSize(size: BrushSize) {
        brushSize = size
        updateLineProperties()
    }

    fun selectBrushColor(colorArgb: Int) {
        selectedColorArgb = colorArgb
        drawMode = DrawMode.Draw
        updateLineProperties()
    }

    fun toggleGridGuide() {
        showGridGuide = !showGridGuide
        SharedPref.setShowGridGuide(showGridGuide)
    }

    private fun updateLineProperties() {
        val isErase = drawMode == DrawMode.Erase
        val stroke = if (isErase) brushSize.eraseStroke else brushSize.drawStroke
        _lineProperties.value = _lineProperties.value.copy(
            eraseMode = isErase,
            strokeWidth = stroke,
            color = selectedColorArgb
        )
    }

    companion object {
        fun scalePath(
            it: Path,
            currentResolution: Resolution,
            originalResolution: Resolution?
        ): Path {
            val newPath = Path()
            newPath.addPath(it)
            val scaleMatrix = Matrix()
            if (originalResolution != null && originalResolution.height != 0 && originalResolution.width != 0) {
                val yScale: Float = currentResolution.height / originalResolution.height.toFloat()
                val xScale: Float = currentResolution.width / originalResolution.width.toFloat()
                scaleMatrix.postScale(xScale, yScale)
            }
            newPath.asAndroidPath().transform(scaleMatrix)
            return newPath
        }

        fun scaleStroke(
            currentResolution: Resolution,
            originalResolution: Resolution?,
            strokeWidth: Float = 12f
        ): Float {
            if (originalResolution == null || originalResolution.height == 0 || originalResolution.width == 0) {
                return strokeWidth
            }
            val yScale: Float = currentResolution.height / originalResolution.height.toFloat()
            val xScale: Float = currentResolution.width / originalResolution.width.toFloat()
            return strokeWidth * min(xScale, yScale)
        }
    }
}
