package dev.develsinthedetails.eatpoopyoucat.ui.helpers

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.develsinthedetails.eatpoopyoucat.R
import dev.develsinthedetails.eatpoopyoucat.ui.theme.AppTheme
import dev.develsinthedetails.eatpoopyoucat.ui.theme.primaryButtonColors
import dev.develsinthedetails.eatpoopyoucat.ui.theme.swiss

@Composable
fun Spinner() {
    val palette = MaterialTheme.swiss
    Dialog(
        onDismissRequest = { },
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.surfaceCard,
            tonalElevation = 0.dp,
            border = BorderStroke(1.dp, palette.borderSubtle),
            modifier = Modifier.size(96.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.obsidian, strokeWidth = 3.dp)
            }
        }
    }
}

@Composable
fun SpinnerScreen() {
    val palette = MaterialTheme.swiss
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgCanvas),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = palette.obsidian, strokeWidth = 3.dp)
    }
}

@Composable
fun SubmitButton(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onSubmit: () -> Unit,
) {
    AppButton(
        imageVector = Icons.AutoMirrored.Rounded.Send,
        modifier = modifier,
        text = R.string.submit,
        iconDescription = R.string.submit,
        enabled = enabled,
        onClick = onSubmit,
    )
}

@Composable
fun ErrorText(isError: Boolean, textToDisplay: String, errorDetails: String = "") {
    if (isError) {
        val palette = MaterialTheme.swiss
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Text(
                text = textToDisplay,
                color = palette.vermilion,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            if (errorDetails.isNotBlank()) {
                Text(
                    text = errorDetails,
                    color = palette.vermilion,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    action: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val palette = MaterialTheme.swiss
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceCard,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(20.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = palette.vermilion
            )
        },
        title = {
            Text(
                text = stringResource(id = R.string.confirm_title),
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
        },
        text = {
            Text(
                text = stringResource(R.string.are_you_sure, action),
                color = palette.textSecondary
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.vermilion,
                    contentColor = Color.White
                )
            ) {
                Text(text = stringResource(id = R.string.yes), fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.no), color = palette.textSecondary)
            }
        }
    )
}

@Composable
fun AppButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    @StringRes text: Int? = null,
    @DrawableRes icon: Int? = null,
    @StringRes iconDescription: Int? = null,
    enabled: Boolean = true,
    colors: ButtonColors = primaryButtonColors(),
    elevation: ButtonElevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
    imageVector: ImageVector?
) {
    Button(
        modifier = modifier,
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        colors = colors,
        elevation = elevation,
    ) {
        if (text != null) {
            Text(stringResource(id = text), fontWeight = FontWeight.SemiBold)
        }
        if (icon != null && iconDescription != null) {
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                contentDescription = stringResource(id = iconDescription),
                painter = painterResource(id = icon),
            )
        }
        if (imageVector != null && icon == null && iconDescription != null) {
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = imageVector,
                contentDescription = stringResource(id = iconDescription),
            )
        }
    }
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun PreviewSubmit() {
    AppTheme {
        SubmitButton { }
    }
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun PreviewSpinner() {
    AppTheme {
        Spinner()
    }
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun PreviewSpinnerScreen() {
    AppTheme {
        SpinnerScreen()
    }
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun PreviewConfirmDialog() {
    AppTheme {
        Surface {
            ConfirmDialog(
                action = "Delete Game",
                onDismiss = {},
                onConfirm = {},
            )
        }
    }
}

@Composable
fun Dp.dpToPx() = with(LocalDensity.current) { this@dpToPx.toPx() }

@Composable
fun Int.pxToDp() = with(LocalDensity.current) { this@pxToDp.toDp() }
