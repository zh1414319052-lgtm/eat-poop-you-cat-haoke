package dev.develsinthedetails.eatpoopyoucat.ui

import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.develsinthedetails.eatpoopyoucat.BuildConfig
import dev.develsinthedetails.eatpoopyoucat.R
import dev.develsinthedetails.eatpoopyoucat.ui.helpers.Scaffolds
import dev.develsinthedetails.eatpoopyoucat.ui.theme.AppTheme
import dev.develsinthedetails.eatpoopyoucat.ui.theme.SwissBrandEmblem
import dev.develsinthedetails.eatpoopyoucat.ui.theme.SwissCard
import dev.develsinthedetails.eatpoopyoucat.ui.theme.SwissPrimaryButton
import dev.develsinthedetails.eatpoopyoucat.ui.theme.swiss
import dev.develsinthedetails.eatpoopyoucat.ui.updates.HaokeUpdateDialog
import dev.develsinthedetails.eatpoopyoucat.updates.HaokeUpdateCheckOutcome
import dev.develsinthedetails.eatpoopyoucat.updates.HaokeUpdateManager
import dev.develsinthedetails.eatpoopyoucat.updates.VerifiedHaokeUpdate
import dev.develsinthedetails.eatpoopyoucat.utilities.AppLocaleManager
import dev.develsinthedetails.eatpoopyoucat.utilities.ReadMetadata
import kotlinx.coroutines.launch

private const val HAOKE_TOOLS_URL = "https://haoke.org"
private const val UPSTREAM_REPO_URL = "https://github.com/JamesOsborn-SE/eat-poop-you-cat-android"
private const val UPSTREAM_ISSUES_URL = "https://github.com/JamesOsborn-SE/eat-poop-you-cat-android/issues"
private const val WEBLATE_URL = "https://hosted.weblate.org/engage/eat-poop-you-cat-android/"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreditsScreen(playerId: String = "", onBack: () -> Unit) {
    val context = LocalContext.current
    val palette = MaterialTheme.swiss
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val localeTag = AppLocaleManager.metadataDirectoryName()
    val description = remember(context, localeTag) {
        ReadMetadata(context).getFullDescription()
    }
    val openLinkFailedText = stringResource(id = R.string.open_link_failed)
    val upToDateText = stringResource(id = R.string.update_up_to_date, BuildConfig.VERSION_NAME)
    val checkFailedText = stringResource(id = R.string.update_check_failed)

    var checkingUpdate by remember { mutableStateOf(false) }
    var updateStatusNote by remember { mutableStateOf<String?>(null) }
    var pendingUpdate by remember { mutableStateOf<VerifiedHaokeUpdate?>(null) }

    fun openExternalUrl(url: String) {
        val opened = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess
        if (!opened) {
            Toast.makeText(context, openLinkFailedText, Toast.LENGTH_SHORT).show()
        }
    }

    fun triggerManualUpdateCheck() {
        if (checkingUpdate) return
        checkingUpdate = true
        updateStatusNote = null
        coroutineScope.launch {
            try {
                when (val outcome = HaokeUpdateManager.checkForUpdates(context, manual = true)) {
                    is HaokeUpdateCheckOutcome.UpdateAvailable -> {
                        if (HaokeUpdateManager.markPresentOrSkip(context, outcome.update, manual = true)) {
                            pendingUpdate = outcome.update
                        }
                    }
                    is HaokeUpdateCheckOutcome.UpToDate -> {
                        updateStatusNote = upToDateText
                        Toast.makeText(context, upToDateText, Toast.LENGTH_SHORT).show()
                    }
                    is HaokeUpdateCheckOutcome.Failed, null -> {
                        updateStatusNote = checkFailedText
                        Toast.makeText(context, checkFailedText, Toast.LENGTH_SHORT).show()
                    }
                }
            } finally {
                checkingUpdate = false
            }
        }
    }

    Scaffolds.Backable(
        title = stringResource(id = R.string.about),
        onBack = onBack
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            color = palette.bgCanvas
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 480.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SwissBrandEmblem(size = 72.dp)

                    Text(
                        text = stringResource(id = R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center
                    )

                    SwissCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = stringResource(id = R.string.haoke_edition_notice),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                            Text(
                                text = stringResource(id = R.string.license_label),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.vermilion
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SwissPrimaryButton(
                                    onClick = { triggerManualUpdateCheck() },
                                    enabled = !checkingUpdate,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (checkingUpdate) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = palette.onObsidian
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.SystemUpdate,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(id = R.string.check_haoke_updates),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                            if (updateStatusNote != null) {
                                Text(
                                    text = updateStatusNote!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                            OutlinedButton(
                                onClick = { openExternalUrl(HAOKE_TOOLS_URL) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, palette.borderChip),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = palette.textPrimary
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(id = R.string.haoke_tools),
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    if (description.isNotBlank()) {
                        SwissCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Text(
                                modifier = Modifier.fillMaxWidth(),
                                text = description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TextButton(onClick = { openExternalUrl(UPSTREAM_REPO_URL) }) {
                            Text(text = stringResource(id = R.string.upstream_repository), color = palette.textSecondary)
                        }
                        TextButton(onClick = { openExternalUrl(WEBLATE_URL) }) {
                            Text(text = stringResource(id = R.string.translations_welcome), color = palette.textSecondary)
                        }
                        TextButton(onClick = { openExternalUrl(UPSTREAM_ISSUES_URL) }) {
                            Text(text = stringResource(id = R.string.issues), color = palette.textSecondary)
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = palette.borderSubtle)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.version_label, BuildConfig.VERSION_NAME),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        Text(
                            text = stringResource(R.string.git_hash_label, stringResource(R.string.git_hash)),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        if (BuildConfig.DEBUG) {
                            Text(
                                text = stringResource(R.string.debugging_on_label, BuildConfig.DEBUG),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                            Text(
                                text = stringResource(R.string.playerid, playerId),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }

    pendingUpdate?.let { update ->
        HaokeUpdateDialog(
            update = update,
            onLater = {
                HaokeUpdateManager.onUserLater(context, update)
                pendingUpdate = null
            },
            onIgnore = {
                HaokeUpdateManager.onUserIgnore(context, update)
                pendingUpdate = null
            },
            onDismiss = { pendingUpdate = null }
        )
    }
}

@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview
@Composable
fun PreviewCreditsScreen() {
    AppTheme {
        CreditsScreen {}
    }
}
