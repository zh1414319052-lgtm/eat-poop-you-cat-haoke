package dev.develsinthedetails.eatpoopyoucat.ui.home

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import dev.develsinthedetails.eatpoopyoucat.R
import dev.develsinthedetails.eatpoopyoucat.SharedPref
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.Spinner
import dev.develsinthedetails.eatpoopyoucat.ui.theme.AppTheme
import dev.develsinthedetails.eatpoopyoucat.ui.theme.SwissAccentSwitch
import dev.develsinthedetails.eatpoopyoucat.ui.theme.SwissBrandEmblem
import dev.develsinthedetails.eatpoopyoucat.ui.theme.SwissCard
import dev.develsinthedetails.eatpoopyoucat.ui.theme.SwissDashedChip
import dev.develsinthedetails.eatpoopyoucat.ui.theme.SwissPillChip
import dev.develsinthedetails.eatpoopyoucat.ui.theme.SwissPrimaryButton
import dev.develsinthedetails.eatpoopyoucat.ui.theme.swiss
import dev.develsinthedetails.eatpoopyoucat.viewmodels.GreetingViewModel
import java.util.UUID

@Composable
fun HomeScreen(
    viewModel: GreetingViewModel = hiltViewModel(),
    onNavigateToStart: (entryId: String, hasRoster: Boolean) -> Unit,
    onNavigateToPreviousGames: () -> Unit,
    onNavigateToLanMultiplayer: () -> Unit,
    onNavigateToCredits: () -> Unit,
    onNavigateToPrivacyPolicy: () -> Unit,
) {
    LaunchedEffect(Unit) {
        SharedPref.write(SharedPref.NICKNAME, null)
    }
    HomeScreen(
        isLoading = viewModel.isLoading,
        useNickNames = viewModel.useNicknames,
        passPrivacyShield = viewModel.passPrivacyShield,
        turnLimit = viewModel.turnLimit,
        turnTimeoutSeconds = viewModel.turnTimeoutSeconds,
        presetRoster = viewModel.presetRoster,
        toggleUseNicknames = { viewModel.updateUseNicknames() },
        togglePassPrivacyShield = { viewModel.updatePassPrivacyShield() },
        onSelectTurnLimit = { viewModel.selectTurnLimit(it) },
        onSelectTurnTimeout = { viewModel.selectTurnTimeout(it) },
        onAddRosterPlayer = { viewModel.addRosterPlayer(it) },
        onRemoveRosterPlayer = { viewModel.removeRosterPlayer(it) },
        onClearRoster = { viewModel.clearRoster() },
        onStartGame = {
            val entryId = UUID.randomUUID()
            viewModel.saveNewGame(entryId) { hasRoster ->
                onNavigateToStart(entryId.toString(), hasRoster)
            }
        },
        onNavigateToPreviousGames = onNavigateToPreviousGames,
        onNavigateToLanMultiplayer = onNavigateToLanMultiplayer,
        onNavigateToCredits = onNavigateToCredits,
        onNavigateToPrivacyPolicy = onNavigateToPrivacyPolicy,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    isLoading: Boolean,
    useNickNames: Boolean,
    passPrivacyShield: Boolean,
    turnLimit: Int,
    turnTimeoutSeconds: Int,
    presetRoster: List<String>,
    toggleUseNicknames: () -> Unit,
    togglePassPrivacyShield: () -> Unit,
    onSelectTurnLimit: (Int) -> Unit,
    onSelectTurnTimeout: (Int) -> Unit,
    onAddRosterPlayer: (String) -> Unit,
    onRemoveRosterPlayer: (Int) -> Unit,
    onClearRoster: () -> Unit,
    onStartGame: () -> Unit,
    onNavigateToPreviousGames: () -> Unit,
    onNavigateToLanMultiplayer: () -> Unit,
    onNavigateToCredits: () -> Unit,
    onNavigateToPrivacyPolicy: () -> Unit,
) {
    val palette = MaterialTheme.swiss
    val scrollState = rememberScrollState()
    var showRulesExpanded by rememberSaveable { mutableStateOf(true) }
    var showAddPlayerDialog by rememberSaveable { mutableStateOf(false) }
    var rosterDraft by rememberSaveable { mutableStateOf("") }
    val chevronRotation by animateFloatAsState(
        targetValue = if (showRulesExpanded) 180f else 0f,
        animationSpec = tween(200),
        label = "rules_chevron"
    )

    Surface(
        modifier = modifier.fillMaxSize(),
        color = palette.bgCanvas
    ) {
        if (isLoading) {
            Spinner()
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Style D Swiss Editorial Asymmetrical Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.app_name),
                            style = MaterialTheme.typography.headlineLarge,
                            color = palette.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(id = R.string.home_subtitle_swiss),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SwissBrandEmblem(size = 60.dp)
                }

                // 2. Primary Obsidian CTA with signature Vermilion dot & Play triangle
                SwissPrimaryButton(
                    onClick = onStartGame,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(palette.vermilion)
                            )
                            Text(
                                text = stringResource(id = R.string.new_game),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.onObsidian
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = palette.onObsidian,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // 3. Balanced 2-Column Swiss White Bordered Action Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SwissCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 16.dp,
                        onClick = onNavigateToLanMultiplayer,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Wifi,
                            contentDescription = null,
                            tint = palette.vermilion,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = stringResource(id = R.string.lan_multiplayer_button),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = stringResource(id = R.string.lan_card_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    SwissCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 16.dp,
                        onClick = onNavigateToPreviousGames,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = palette.textPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = pluralStringResource(id = R.plurals.previous_games, count = 2),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = stringResource(id = R.string.history_card_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // 4. Structured Swiss Rules & Party Setup Card
                SwissCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showRulesExpanded = !showRulesExpanded }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(id = R.string.game_rules_header),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier
                                .size(20.dp)
                                .rotate(chevronRotation)
                        )
                    }

                    AnimatedVisibility(visible = showRulesExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Row 1: Pass-phone privacy shield
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { togglePassPrivacyShield() },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(id = R.string.pass_privacy_shield),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                SwissAccentSwitch(
                                    checked = passPrivacyShield,
                                    onCheckedChange = { togglePassPrivacyShield() }
                                )
                            }

                            HorizontalDivider(thickness = 1.dp, color = palette.surfaceSubtle)

                            // Row 2: Fixed Turn Limit
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(id = R.string.turn_limit_label),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.End),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val options = buildList {
                                        add(0)
                                        if (presetRoster.size >= 2 && presetRoster.size !in listOf(4, 6, 8)) {
                                            add(presetRoster.size)
                                        }
                                        addAll(listOf(4, 6, 8))
                                    }
                                    options.forEach { limitOption ->
                                        val label = when {
                                            limitOption == 0 -> stringResource(id = R.string.turn_limit_unlimited)
                                            limitOption == presetRoster.size && presetRoster.size >= 2 ->
                                                stringResource(id = R.string.turn_limit_roster_auto, limitOption)
                                            else -> stringResource(id = R.string.turn_limit_count, limitOption)
                                        }
                                        SwissPillChip(
                                            label = label,
                                            selected = turnLimit == limitOption,
                                            onClick = { onSelectTurnLimit(limitOption) },
                                            useVermilionWhenSelected = false
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(thickness = 1.dp, color = palette.surfaceSubtle)

                            // Row 3: Turn Countdown Timer
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(id = R.string.turn_timer_label),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.End),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(0, 30, 60, 90).forEach { seconds ->
                                        val label = if (seconds == 0) {
                                            stringResource(id = R.string.timer_off)
                                        } else {
                                            stringResource(id = R.string.timer_seconds, seconds)
                                        }
                                        SwissPillChip(
                                            label = label,
                                            selected = turnTimeoutSeconds == seconds,
                                            onClick = { onSelectTurnTimeout(seconds) },
                                            useVermilionWhenSelected = true
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(thickness = 1.dp, color = palette.surfaceSubtle)

                            // Row 4: Preset Player Roster & Record Nicknames
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.padding(top = 4.dp, end = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = stringResource(id = R.string.preset_roster_label)
                                            .substringBefore("（").substringBefore("("),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.textPrimary
                                    )
                                    if (presetRoster.isNotEmpty()) {
                                        Text(
                                            text = stringResource(id = R.string.clear_roster),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.vermilion,
                                            modifier = Modifier.clickable { onClearRoster() }
                                        )
                                    }
                                }

                                FlowRow(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    presetRoster.forEachIndexed { idx, playerName ->
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(15.dp))
                                                .background(palette.surfaceSubtle)
                                                .clickable { onRemoveRosterPlayer(idx) }
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "${idx + 1}. $playerName",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = palette.textPrimary,
                                                maxLines = 1
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = null,
                                                tint = palette.textSecondary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                    SwissDashedChip(
                                        label = stringResource(id = R.string.add_player_short),
                                        onClick = { showAddPlayerDialog = true }
                                    )
                                }
                            }

                            HorizontalDivider(thickness = 1.dp, color = palette.surfaceSubtle)

                            // Row 5: Record Nicknames toggle (retained cleanly inside rules card)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { toggleUseNicknames() },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(id = R.string.use_nicknames),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                SwissAccentSwitch(
                                    checked = useNickNames,
                                    onCheckedChange = { toggleUseNicknames() }
                                )
                            }
                        }
                    }
                }

                // 5. Minimalist Swiss Footer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(id = R.string.app_warning),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.about),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onNavigateToCredits)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        Text(
                            text = "·",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary.copy(alpha = 0.7f)
                        )
                        Text(
                            text = stringResource(id = R.string.privacy_policy),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onNavigateToPrivacyPolicy)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }

    if (showAddPlayerDialog) {
        AlertDialog(
            onDismissRequest = { showAddPlayerDialog = false },
            containerColor = palette.surfaceCard,
            tonalElevation = 0.dp,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = stringResource(id = R.string.add_player_dialog_title),
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(id = R.string.preset_roster_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    OutlinedTextField(
                        value = rosterDraft,
                        onValueChange = { rosterDraft = it.take(20) },
                        singleLine = true,
                        label = { Text(stringResource(id = R.string.preset_roster_input_hint)) },
                        keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (rosterDraft.isNotBlank()) {
                                onAddRosterPlayer(rosterDraft)
                                rosterDraft = ""
                                showAddPlayerDialog = false
                            }
                        }),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (rosterDraft.isNotBlank()) {
                            onAddRosterPlayer(rosterDraft)
                            rosterDraft = ""
                        }
                        showAddPlayerDialog = false
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.obsidian,
                        contentColor = palette.onObsidian
                    )
                ) {
                    Text(stringResource(id = R.string.add_player), fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddPlayerDialog = false }) {
                    Text(stringResource(id = R.string.cancel), color = palette.textSecondary)
                }
            }
        )
    }
}

@Preview(uiMode = Configuration.UI_MODE_NIGHT_NO, showBackground = true)
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
fun GreetingPreview() {
    AppTheme {
        HomeScreen(
            isLoading = false,
            useNickNames = true,
            passPrivacyShield = true,
            turnLimit = 6,
            turnTimeoutSeconds = 60,
            presetRoster = listOf("小橘猫", "灵魂画手", "脑洞大王"),
            toggleUseNicknames = {},
            togglePassPrivacyShield = {},
            onSelectTurnLimit = {},
            onSelectTurnTimeout = {},
            onAddRosterPlayer = {},
            onRemoveRosterPlayer = {},
            onClearRoster = {},
            onStartGame = {},
            onNavigateToPreviousGames = {},
            onNavigateToLanMultiplayer = {},
            onNavigateToCredits = {},
            onNavigateToPrivacyPolicy = {},
        )
    }
}
