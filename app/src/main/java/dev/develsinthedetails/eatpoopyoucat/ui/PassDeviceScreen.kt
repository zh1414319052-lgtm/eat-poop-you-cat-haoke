package dev.develsinthedetails.eatpoopyoucat.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PhonelinkLock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import dev.develsinthedetails.eatpoopyoucat.R
import dev.develsinthedetails.eatpoopyoucat.SharedPref
import dev.develsinthedetails.eatpoopyoucat.data.Entry
import dev.develsinthedetails.eatpoopyoucat.data.EntryType
import dev.develsinthedetails.eatpoopyoucat.data.type
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.Scaffolds
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.SpinnerScreen
import dev.develsinthedetails.eatpoopyoucat.ui.theme.SwissCard
import dev.develsinthedetails.eatpoopyoucat.ui.theme.SwissPrimaryButton
import dev.develsinthedetails.eatpoopyoucat.ui.theme.swiss
import dev.develsinthedetails.eatpoopyoucat.utilities.Screen
import dev.develsinthedetails.eatpoopyoucat.viewmodels.PassDeviceViewModel

@Composable
fun PassDeviceScreen(
    viewModel: PassDeviceViewModel = hiltViewModel(),
    nav: NavHostController,
) {
    val entry = viewModel.previousEntry
    val game = viewModel.game
    val nextPlayerName = viewModel.nextPlayerName
    val privacyShieldOn = SharedPref.passPrivacyShieldEnabled()
    val navigateToTurn = navigateToNextTurn(navController = nav)

    fun proceedToNext(targetEntry: Entry) {
        if (!nextPlayerName.isNullOrBlank()) {
            SharedPref.write(SharedPref.NICKNAME, nextPlayerName)
            navigateToTurn(targetEntry)
        } else if (SharedPref.useNicknames()) {
            nav.navigate(Screen.Nickname.byId(targetEntry.id.toString())) {
                popUpTo(Screen.Home.route)
            }
        } else {
            navigateToTurn(targetEntry)
        }
    }

    LaunchedEffect(viewModel.isLoading, entry, privacyShieldOn, nextPlayerName) {
        if (!viewModel.isLoading) {
            if (entry == null) {
                nav.navigate(Screen.Home.route) {
                    popUpTo(Screen.Home.route) { inclusive = true }
                }
            } else if (!privacyShieldOn && nextPlayerName.isNullOrBlank()) {
                proceedToNext(entry)
            }
        }
    }

    if (viewModel.isLoading || entry == null || (!privacyShieldOn && nextPlayerName.isNullOrBlank())) {
        SpinnerScreen()
        return
    }

    val isFirstTurn = entry.type == EntryType.First
    val nextTurnNumber = if (isFirstTurn) 1 else entry.sequence + 2
    val totalTurns = game?.turns
    val isNextDraw = entry.type == EntryType.Sentence

    Scaffolds.InGame(
        title = stringResource(id = R.string.pass_device_title),
        onEnd = {
            if (isFirstTurn) {
                viewModel.deleteEmptyGame()
                nav.navigate(Screen.Home.route) {
                    popUpTo(Screen.Home.route) { inclusive = true }
                }
            } else {
                nav.navigate(Screen.Game.gameById(entry.gameId.toString(), reveal = true)) {
                    popUpTo(Screen.Home.route)
                }
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val palette = MaterialTheme.swiss
                SwissCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp),
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(palette.vermilionSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhonelinkLock,
                                contentDescription = null,
                                modifier = Modifier.size(34.dp),
                                tint = palette.vermilion
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.surfaceSubtle
                        ) {
                            val progressText = if (totalTurns != null && totalTurns > 0) {
                                stringResource(id = R.string.pass_device_progress_limited, nextTurnNumber, totalTurns)
                            } else {
                                stringResource(id = R.string.pass_device_progress_open, nextTurnNumber)
                            }
                            Text(
                                text = progressText,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }

                        val headingText = if (!nextPlayerName.isNullOrBlank()) {
                            stringResource(id = R.string.pass_device_named_heading, nextPlayerName)
                        } else {
                            stringResource(id = R.string.pass_device_heading)
                        }
                        Text(
                            text = headingText,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center
                        )

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.bgCanvas,
                            border = BorderStroke(1.dp, palette.borderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isNextDraw) Icons.Rounded.Brush else Icons.Rounded.EditNote,
                                    contentDescription = null,
                                    tint = palette.vermilion
                                )
                                Text(
                                    text = when {
                                        isFirstTurn -> stringResource(id = R.string.pass_device_next_first)
                                        isNextDraw -> stringResource(id = R.string.pass_device_next_draw)
                                        else -> stringResource(id = R.string.pass_device_next_write)
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Text(
                            text = stringResource(id = R.string.pass_device_privacy_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        SwissPrimaryButton(
                            onClick = { proceedToNext(entry) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = stringResource(id = R.string.pass_device_ready_button),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
