package dev.develsinthedetails.eatpoopyoucat.ui.updates

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.develsinthedetails.eatpoopyoucat.R
import dev.develsinthedetails.eatpoopyoucat.ui.theme.swiss
import dev.develsinthedetails.eatpoopyoucat.updates.VerifiedHaokeUpdate
import dev.develsinthedetails.eatpoopyoucat.utilities.AppLocaleManager

@Composable
fun HaokeUpdateDialog(
    update: VerifiedHaokeUpdate,
    onLater: () -> Unit,
    onIgnore: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val palette = MaterialTheme.swiss
    val openLinkFailed = stringResource(id = R.string.open_link_failed)
    val notes = if (AppLocaleManager.isChinese()) {
        update.notesZh.ifBlank { update.notesEn }
    } else {
        update.notesEn.ifBlank { update.notesZh }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceCard,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = stringResource(id = R.string.update_available_title, update.versionName),
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (notes.isNotBlank()) {
                    Text(
                        text = notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val opened = runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(update.releasePageUrl)).apply {
                            addCategory(Intent.CATEGORY_BROWSABLE)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    }.isSuccess
                    if (!opened) {
                        Toast.makeText(context, openLinkFailed, Toast.LENGTH_SHORT).show()
                    }
                    onDismiss()
                },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.obsidian,
                    contentColor = palette.onObsidian
                )
            ) {
                Text(stringResource(id = R.string.update_open_page), fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onIgnore) {
                    Text(stringResource(id = R.string.update_ignore), color = palette.textSecondary)
                }
                TextButton(onClick = onLater) {
                    Text(stringResource(id = R.string.update_later), color = palette.textPrimary)
                }
            }
        }
    )
}
