package dev.develsinthedetails.eatpoopyoucat.ui.helpers

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.develsinthedetails.eatpoopyoucat.R
import dev.develsinthedetails.eatpoopyoucat.ui.theme.AppTheme
import dev.develsinthedetails.eatpoopyoucat.ui.theme.swiss

@OptIn(ExperimentalMaterial3Api::class)
object Scaffolds {

    @Composable
    private fun swissTopBarColors() = TopAppBarDefaults.centerAlignedTopAppBarColors(
        containerColor = MaterialTheme.swiss.bgCanvas,
        scrolledContainerColor = MaterialTheme.swiss.surfaceCard,
        titleContentColor = MaterialTheme.swiss.textPrimary,
        navigationIconContentColor = MaterialTheme.swiss.textPrimary,
        actionIconContentColor = MaterialTheme.swiss.textPrimary,
    )

    @Composable
    fun InGame(
        title: String,
        bottomBar: @Composable () -> Unit = {},
        floatingActionButton: @Composable () -> Unit = {},
        onEnd: () -> Unit = {},
        content: @Composable (PaddingValues) -> Unit,
    ) {
        var showMenu by remember { mutableStateOf(false) }
        var showEndGameConfirm by remember { mutableStateOf(false) }
        val palette = MaterialTheme.swiss

        BackHandler(enabled = true) {
            showEndGameConfirm = true
        }
        val extraContent = @Composable { padding: PaddingValues ->
            content(padding)
            if (showEndGameConfirm) {
                ConfirmDialog(
                    onDismiss = { showEndGameConfirm = false },
                    onConfirm = {
                        showEndGameConfirm = false
                        onEnd()
                    },
                    action = stringResource(R.string.end_game_for_all)
                )
            }
        }
        Scaffold(
            containerColor = palette.bgCanvas,
            topBar = {
                Column {
                    CenterAlignedTopAppBar(
                        colors = swissTopBarColors(),
                        title = {
                            Text(
                                text = title,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        actions = {
                            IconButton(onClick = { showMenu = !showMenu }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = stringResource(R.string.open)
                                )
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                                containerColor = palette.surfaceCard,
                                tonalElevation = 0.dp,
                                shadowElevation = 6.dp,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, palette.borderSubtle),
                            ) {
                                DropdownMenuItem(
                                    onClick = {
                                        showMenu = false
                                        showEndGameConfirm = true
                                    },
                                    text = {
                                        Text(
                                            text = stringResource(id = R.string.end_game_for_all),
                                            color = palette.vermilion,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                )
                            }
                        },
                    )
                    HorizontalDivider(thickness = 1.dp, color = palette.borderSubtle)
                }
            },
            bottomBar = bottomBar,
            content = extraContent,
            floatingActionButton = {
                Box(modifier = Modifier.imePadding()) {
                    floatingActionButton()
                }
            },
        )
    }

    @Composable
    fun Home(
        title: String,
        bottomBar: @Composable () -> Unit = {},
        content: @Composable (PaddingValues) -> Unit,
    ) {
        val palette = MaterialTheme.swiss
        Scaffold(
            containerColor = palette.bgCanvas,
            topBar = {
                Column {
                    CenterAlignedTopAppBar(
                        modifier = Modifier.fillMaxWidth(),
                        colors = swissTopBarColors(),
                        title = {
                            Text(
                                text = title,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        actions = {},
                    )
                    HorizontalDivider(thickness = 1.dp, color = palette.borderSubtle)
                }
            },
            bottomBar = bottomBar,
            content = content
        )
    }

    @Composable
    fun PreviousGames(
        title: String,
        onBackupGames: () -> Unit,
        onBack: () -> Unit,
        onImportGames: ManagedActivityResultLauncher<String, Uri?>?,
        bottomBar: @Composable () -> Unit = {},
        content: @Composable (PaddingValues) -> Unit,
    ) {
        var showMenu by remember { mutableStateOf(false) }
        val palette = MaterialTheme.swiss

        Scaffold(
            containerColor = palette.bgCanvas,
            topBar = {
                Column {
                    CenterAlignedTopAppBar(
                        colors = swissTopBarColors(),
                        title = {
                            Text(
                                text = title,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(id = R.string.back)
                                )
                            }
                        },
                        actions = {
                            IconButton(onClick = { showMenu = !showMenu }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = stringResource(R.string.open)
                                )
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                                containerColor = palette.surfaceCard,
                                tonalElevation = 0.dp,
                                shadowElevation = 6.dp,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, palette.borderSubtle),
                            ) {
                                DropdownMenuItem(
                                    onClick = {
                                        showMenu = false
                                        onImportGames?.launch("*/*")
                                    },
                                    text = {
                                        Text(
                                            text = stringResource(id = R.string.import_games),
                                            color = palette.textPrimary
                                        )
                                    }
                                )
                                DropdownMenuItem(
                                    onClick = {
                                        showMenu = false
                                        onBackupGames()
                                    },
                                    text = {
                                        Text(
                                            text = stringResource(id = R.string.backup_games),
                                            color = palette.textPrimary
                                        )
                                    }
                                )
                            }
                        },
                    )
                    HorizontalDivider(thickness = 1.dp, color = palette.borderSubtle)
                }
            },
            bottomBar = bottomBar,
            content = content
        )
    }

    @Composable
    fun PreviousGame(
        title: String,
        onContinueGame: () -> Unit,
        onShareGame: () -> Unit,
        onBackupGame: () -> Unit,
        onBack: () -> Unit,
        onImportGame: ManagedActivityResultLauncher<String, Uri?>?,
        bottomBar: @Composable () -> Unit = {},
        floatingActionButton: @Composable () -> Unit = {},
        content: @Composable (PaddingValues) -> Unit,
    ) {
        var showMenu by remember { mutableStateOf(false) }
        val palette = MaterialTheme.swiss

        Scaffold(
            containerColor = palette.bgCanvas,
            topBar = {
                Column {
                    CenterAlignedTopAppBar(
                        colors = swissTopBarColors(),
                        title = {
                            val parts = title.split("\n", limit = 2)
                            if (parts.size == 2 && parts[1].isNotBlank()) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = parts[0],
                                        textAlign = TextAlign.Center,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = parts[1],
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                            } else {
                                Text(
                                    text = title,
                                    textAlign = TextAlign.Center,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(id = R.string.back)
                                )
                            }
                        },
                        actions = {
                            IconButton(onClick = { showMenu = !showMenu }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = stringResource(R.string.open)
                                )
                            }
                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false },
                                containerColor = palette.surfaceCard,
                                tonalElevation = 0.dp,
                                shadowElevation = 6.dp,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, palette.borderSubtle),
                            ) {
                                DropdownMenuItem(
                                    onClick = {
                                        showMenu = false
                                        onShareGame()
                                    },
                                    text = {
                                        Text(
                                            text = stringResource(id = R.string.share_this_game),
                                            color = palette.textPrimary
                                        )
                                    }
                                )
                                DropdownMenuItem(
                                    onClick = {
                                        showMenu = false
                                        onContinueGame()
                                    },
                                    text = {
                                        Text(
                                            text = stringResource(id = R.string.continue_previous_game),
                                            color = palette.textPrimary
                                        )
                                    }
                                )
                                DropdownMenuItem(
                                    onClick = {
                                        showMenu = false
                                        onBackupGame()
                                    },
                                    text = {
                                        Text(
                                            text = stringResource(id = R.string.backup_games),
                                            color = palette.textPrimary
                                        )
                                    }
                                )
                                DropdownMenuItem(
                                    onClick = {
                                        showMenu = false
                                        onImportGame?.launch("*/*")
                                    },
                                    text = {
                                        Text(
                                            text = stringResource(id = R.string.import_games),
                                            color = palette.textPrimary
                                        )
                                    }
                                )
                            }
                        },
                    )
                    HorizontalDivider(thickness = 1.dp, color = palette.borderSubtle)
                }
            },
            bottomBar = bottomBar,
            floatingActionButton = floatingActionButton,
            content = content
        )
    }

    @Composable
    fun Backable(
        title: String,
        onBack: () -> Unit,
        content: @Composable (PaddingValues) -> Unit,
    ) {
        val palette = MaterialTheme.swiss
        Scaffold(
            containerColor = palette.bgCanvas,
            topBar = {
                Column {
                    CenterAlignedTopAppBar(
                        colors = swissTopBarColors(),
                        title = {
                            Text(
                                text = title,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(id = R.string.back)
                                )
                            }
                        },
                    )
                    HorizontalDivider(thickness = 1.dp, color = palette.borderSubtle)
                }
            },
            content = content
        )
    }
}

@Preview
@Composable
fun HomeBarPreview() {
    AppTheme {
        Scaffolds.Home(
            title = stringResource(
                id = R.string.welcome_message,
                stringResource(id = R.string.app_name)
            ), {}
        ) {}
    }
}
