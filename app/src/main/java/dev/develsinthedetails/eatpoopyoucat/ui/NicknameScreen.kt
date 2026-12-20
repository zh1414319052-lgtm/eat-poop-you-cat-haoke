package dev.develsinthedetails.eatpoopyoucat.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAddAlt
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import dev.develsinthedetails.eatpoopyoucat.R
import dev.develsinthedetails.eatpoopyoucat.SharedPref
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.AppButton
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.ErrorText
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.Scaffolds
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.SpinnerScreen
import dev.develsinthedetails.eatpoopyoucat.ui.theme.AppTheme
import dev.develsinthedetails.eatpoopyoucat.utilities.Screen
import dev.develsinthedetails.eatpoopyoucat.viewmodels.NicknameViewModel

@Composable
fun NicknameScreen(
    viewModel: NicknameViewModel = hiltViewModel(),
    nav: NavHostController,
) {
    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    val onContinueGame = navigateToNextTurn(navController = nav)
    val previousEntry = viewModel.previousEntry
    val useNicknames = SharedPref.useNicknames()

    LaunchedEffect(viewModel.isLoading, previousEntry, useNicknames) {
        if (!viewModel.isLoading) {
            if (previousEntry == null) {
                nav.navigate(Screen.Home.route) {
                    popUpTo(Screen.Home.route) { inclusive = true }
                }
            } else if (!useNicknames) {
                onContinueGame(previousEntry)
            }
        }
    }

    if (viewModel.isLoading || !useNicknames || previousEntry == null) {
        SpinnerScreen()
    } else {
        NicknameScreen(
            nickname = viewModel.nickname,
            previousNicknames = viewModel.previousNicknames,
            onChange = { viewModel.updateNickname(it) },
            onSelectPrevious = { viewModel.selectPreviousNickname(it) },
            onSubmit = {
                if (viewModel.isValidNickname(context)) {
                    SharedPref.write(SharedPref.NICKNAME, viewModel.nickname.trim())
                    onContinueGame(previousEntry)
                }
            },
            onEnd = {
                nav.navigate(Screen.Game.byId(previousEntry.gameId.toString())) {
                    popUpTo(Screen.Home.route)
                }
            },
            isError = viewModel.isError,
            focusRequester = focusRequester
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NicknameScreen(
    nickname: String,
    previousNicknames: List<String>,
    onChange: (String) -> Unit,
    onSelectPrevious: (String) -> Unit,
    onSubmit: () -> Unit,
    onEnd: () -> Unit,
    isError: Boolean,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Scaffolds.InGame(
        title = stringResource(id = R.string.new_player_prompt),
        onEnd = onEnd
    ) { paddingValues ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.nickname_prompt),
                    style = MaterialTheme.typography.headlineSmall
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 480.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (previousNicknames.isNotEmpty()) {
                        Text(
                            text = stringResource(id = R.string.previous_nicknames),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            previousNicknames.forEach { prevName ->
                                AssistChip(
                                    onClick = { onSelectPrevious(prevName) },
                                    label = { Text(text = prevName) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Person,
                                            contentDescription = null
                                        )
                                    }
                                )
                            }
                        }
                    }

                    ErrorText(
                        isError = isError,
                        textToDisplay = stringResource(id = R.string.no_nickname_chosen_warning)
                    )

                    OutlinedTextField(
                        value = nickname,
                        onValueChange = onChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions.Default.copy(
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { onSubmit() }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        shape = RoundedCornerShape(12.dp),
                        label = {
                            Text(
                                text = stringResource(id = R.string.enter_nickname_prompt),
                                modifier = modifier
                            )
                        },
                    )

                    AppButton(
                        imageVector = Icons.Rounded.PersonAddAlt,
                        modifier = modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        text = R.string.that_s_me,
                        iconDescription = R.string.that_s_me,
                        onClick = onSubmit,
                    )
                }
            }
        }
    }
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun NicnamePreview() {
    val focusRequester = remember { FocusRequester() }
    val listOfNicknames = stringArrayResource(id = R.array.nicknames).toList()
    AppTheme {
        Surface {
            NicknameScreen(
                nickname = stringResource(id = R.string.oof),
                previousNicknames = listOfNicknames,
                onChange = {},
                onSelectPrevious = {},
                onSubmit = {},
                onEnd = {},
                isError = false,
                focusRequester = focusRequester
            )
        }
    }
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun NicnamePreviewEmpty() {
    val focusRequester = remember { FocusRequester() }
    val listOfNicknames = stringArrayResource(id = R.array.nicknames).toList()
    AppTheme {
        Surface {
            NicknameScreen(
                nickname = stringResource(id = R.string.oof),
                previousNicknames = listOfNicknames,
                onChange = {},
                onSelectPrevious = {},
                onSubmit = {},
                onEnd = {},
                isError = true,
                focusRequester = focusRequester
            )
        }
    }
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun NicnamePreviewEmptyNobody() {
    val focusRequester = remember { FocusRequester() }
    AppTheme {
        Surface {
            NicknameScreen(
                nickname = "",
                previousNicknames = emptyList(),
                onChange = {},
                onSelectPrevious = {},
                onSubmit = {},
                onEnd = {},
                isError = false,
                focusRequester = focusRequester
            )
        }
    }
}
