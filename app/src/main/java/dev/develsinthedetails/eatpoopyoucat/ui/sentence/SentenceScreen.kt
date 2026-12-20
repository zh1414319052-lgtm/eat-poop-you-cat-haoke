package dev.develsinthedetails.eatpoopyoucat.ui.sentence

import android.content.res.Configuration
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import dev.develsinthedetails.eatpoopyoucat.R
import dev.develsinthedetails.eatpoopyoucat.ui.draw.DrawBox
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.ErrorText
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.Scaffolds
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.Spinner
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.SubmitButton
import dev.develsinthedetails.eatpoopyoucat.ui.theme.AppTheme
import dev.develsinthedetails.eatpoopyoucat.ui.theme.SwissCard
import dev.develsinthedetails.eatpoopyoucat.ui.theme.swiss
import dev.develsinthedetails.eatpoopyoucat.utilities.Gzip
import dev.develsinthedetails.eatpoopyoucat.viewmodels.SentenceViewModel
import kotlinx.coroutines.delay

@Composable
fun SentenceScreen(
    viewModel: SentenceViewModel = hiltViewModel(),
    onNavigateToNextTurn: (String) -> Unit,
    onNavigateToEndedGame: (gameId: String, reveal: Boolean) -> Unit,
    onNavigateToHome: () -> Unit
) {
    val previousEntry by viewModel.previousEntry.observeAsState()
    val isFirstTurn = previousEntry?.sequence == 0 && previousEntry?.sentence == null
    val sentencePrompt = if (isFirstTurn) {
        stringResource(R.string.write_a_funny_sentence)
    } else {
        stringResource(R.string.write_a_sentence_to_describe_this_drawing)
    }

    val context = LocalContext.current
    val toastNext = stringResource(id = R.string.pass_to_the_next)
    val toastComplete = stringResource(id = R.string.game_complete_toast)
    val toastNoPast = stringResource(id = R.string.no_past_prompts_toast)
    val toastAutoSubmit = stringResource(id = R.string.timer_expired_autosubmit)

    val timeoutSeconds = viewModel.gameConfig?.timeout ?: 0
    var remainingSeconds by remember(timeoutSeconds) { mutableIntStateOf(timeoutSeconds) }
    var showTimeUpDialog by remember { mutableStateOf(false) }

    fun submit(autoTriggered: Boolean = false) {
        if (previousEntry == null || viewModel.isLoading) return
        if (viewModel.sentenceIsNotBlank()) {
            viewModel.saveEntry(
                onNextTurn = { nextId ->
                    Toast.makeText(
                        context,
                        if (autoTriggered) toastAutoSubmit else toastNext,
                        Toast.LENGTH_SHORT
                    ).show()
                    onNavigateToNextTurn(nextId)
                },
                onGameFinished = { gameId ->
                    Toast.makeText(context, toastComplete, Toast.LENGTH_SHORT).show()
                    onNavigateToEndedGame(gameId, true)
                }
            )
        }
    }

    LaunchedEffect(timeoutSeconds, remainingSeconds, viewModel.isLoading, showTimeUpDialog) {
        if (timeoutSeconds > 0 && !viewModel.isLoading && !showTimeUpDialog) {
            if (remainingSeconds > 0) {
                delay(1000L)
                remainingSeconds -= 1
            } else {
                if (viewModel.sentence.isNotBlank()) {
                    submit(autoTriggered = true)
                } else {
                    showTimeUpDialog = true
                }
            }
        }
    }

    val onEndGame = {
        val gameId = viewModel.previousEntry.value?.gameId
        if (gameId != null) {
            onNavigateToEndedGame(gameId.toString(), true)
        } else {
            onNavigateToHome()
        }
    }

    SentenceScreen(
        isLoading = viewModel.isLoading,
        isError = viewModel.isError,
        isFirstTurn = isFirstTurn,
        sentence = viewModel.sentence,
        sentencePromt = sentencePrompt,
        drawing = previousEntry?.drawing,
        remainingSeconds = if (timeoutSeconds > 0) remainingSeconds else null,
        onRandomIdea = { viewModel.applyRandomIdea() },
        onPastPrompt = {
            viewModel.pickRandomPastSentence { found ->
                if (!found) {
                    Toast.makeText(context, toastNoPast, Toast.LENGTH_SHORT).show()
                }
            }
        },
        onEndGame = onEndGame,
        onNavigateToHome = onNavigateToHome,
        onSentenceChange = { viewModel.updateSentence(it) },
        onDeleteGame = { viewModel.deleteGame() },
        onSubmit = { submit(autoTriggered = false) }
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
            title = { Text(stringResource(id = R.string.timer_expired_title), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(id = R.string.timer_expired_empty_sentence), color = palette.textSecondary) },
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
                        viewModel.applyRandomIdea()
                        submit(autoTriggered = true)
                    }
                ) {
                    Text(stringResource(id = R.string.timer_use_random_and_submit))
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SentenceScreen(
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    isError: Boolean = false,
    isFirstTurn: Boolean = false,
    sentence: String = "",
    sentencePromt: String,
    drawing: ByteArray? = null,
    remainingSeconds: Int? = null,
    onRandomIdea: () -> Unit = {},
    onPastPrompt: () -> Unit = {},
    onEndGame: () -> Unit,
    onSentenceChange: (String) -> Unit,
    onDeleteGame: () -> Unit,
    onSubmit: () -> Unit,
    onNavigateToHome: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val scrollState = rememberScrollState()
    var showTips by rememberSaveable { mutableStateOf(false) }

    val onEnd = {
        if (isFirstTurn) {
            onDeleteGame()
            onNavigateToHome()
        } else {
            onEndGame()
        }
    }

    Scaffolds.InGame(
        title = stringResource(R.string.sentence_turn_title),
        onEnd = onEnd,
        floatingActionButton = {
            SubmitButton(
                enabled = !isLoading,
                onSubmit = onSubmit
            )
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            color = MaterialTheme.colorScheme.background,
        ) {
            if (isLoading) {
                Spinner()
            }
            val errorText = stringResource(id = R.string.write_sentence_error)
            val errorDetails = stringResource(id = R.string.sentence_is_blank)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 488.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (remainingSeconds != null) {
                        CountdownPill(secondsLeft = remainingSeconds)
                    }

                    if (isFirstTurn) {
                        val palette = MaterialTheme.swiss
                        SwissCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 16.dp
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stringResource(id = R.string.first_turn_prompt),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    AssistChip(
                                        onClick = onRandomIdea,
                                        label = { Text(stringResource(id = R.string.random_idea_button)) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Casino,
                                                contentDescription = null,
                                                tint = palette.vermilion,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    )
                                    AssistChip(
                                        onClick = onPastPrompt,
                                        label = { Text(stringResource(id = R.string.past_prompt_button)) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.HistoryEdu,
                                                contentDescription = null,
                                                tint = palette.textPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    )
                                    TextButton(onClick = { showTips = !showTips }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Lightbulb,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(stringResource(id = R.string.writing_tips_button))
                                    }
                                }
                                AnimatedVisibility(visible = showTips) {
                                    Text(
                                        text = stringResource(id = R.string.writing_tips_body),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    if (drawing != null) {
                        DrawBox(
                            drawingZippedJson = drawing,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    ErrorText(isError, errorText, errorDetails)

                    SentenceInput(
                        sentence = sentence,
                        onSentenceChange = onSentenceChange,
                        onSubmit = onSubmit,
                        focusRequester = focusRequester,
                        sentencePromt = sentencePromt,
                        modifier = modifier
                    )

                    Spacer(modifier = Modifier.height(76.dp))
                }
            }
        }
    }

    LaunchedEffect(isFirstTurn) {
        if (isFirstTurn) {
            runCatching { focusRequester.requestFocus() }
        }
    }
}

@Composable
fun CountdownPill(secondsLeft: Int, modifier: Modifier = Modifier) {
    val isUrgent = secondsLeft <= 10
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = if (isUrgent) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = if (isUrgent) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                }
            )
            Text(
                text = stringResource(id = R.string.timer_remaining, secondsLeft),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (isUrgent) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onSecondaryContainer
                }
            )
        }
    }
}

@Composable
private fun SentenceInput(
    sentence: String,
    onSentenceChange: (String) -> Unit,
    onSubmit: () -> Unit,
    focusRequester: FocusRequester,
    sentencePromt: String,
    modifier: Modifier
) {
    Row(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = sentence,
            onValueChange = onSentenceChange,
            minLines = 2,
            maxLines = 5,
            keyboardOptions = KeyboardOptions.Default.copy(
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { onSubmit() }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            enabled = true,
            readOnly = false,
            shape = RoundedCornerShape(12.dp),
            label = { Text(sentencePromt) },
        )
    }
}

@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview
@Composable
fun PreviewSentenceScreenWithDrawing() {
    AppTheme {
        SentenceScreen(
            isError = false,
            sentencePromt = stringResource(id = R.string.write_a_sentence_to_describe_this_drawing),
            drawing = Gzip.compress(dev.develsinthedetails.eatpoopyoucat.utilities.catTestDrawingLinesInJson),
            remainingSeconds = 42,
            onEndGame = {},
            onSentenceChange = {},
            onDeleteGame = {},
            onSubmit = {},
            onNavigateToHome = {}
        )
    }
}
