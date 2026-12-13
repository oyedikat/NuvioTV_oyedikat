package com.nuvio.tv.ui.screens.settings

import android.view.KeyEvent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.core.seekr.SeekrClient
import com.nuvio.tv.core.seekr.SeekrKeyCheck
import com.nuvio.tv.core.seekr.SeekrStore
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.launch

/** Settings row for the Seekr key that turns on scene thumbnails while seeking. */
@Composable
internal fun SeekrSettingsRow() {
    val context = LocalContext.current
    remember(context) { SeekrStore.ensureLoaded(context) }
    val apiKey by SeekrStore.apiKey.collectAsState()
    var showDialog by remember { mutableStateOf(false) }

    SettingsActionRow(
        title = stringResource(R.string.seekr_title),
        subtitle = stringResource(R.string.seekr_subtitle),
        value = stringResource(if (apiKey != null) R.string.seekr_on else R.string.seekr_no_key),
        onClick = { showDialog = true }
    )

    if (showDialog) {
        SeekrKeyDialog(
            currentValue = apiKey.orEmpty(),
            onDismiss = { showDialog = false }
        )
    }
}

@Composable
private fun SeekrKeyDialog(
    currentValue: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var value by remember(currentValue) { mutableStateOf(currentValue) }
    var checking by remember { mutableStateOf(false) }
    var inputFocused by remember { mutableStateOf(false) }
    val inputFocusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val invalidMsg = stringResource(R.string.seekr_invalid)
    val unverifiedMsg = stringResource(R.string.seekr_unverified)
    val savedMsg = stringResource(R.string.seekr_saved)
    val shape = RoundedCornerShape(10.dp)

    LaunchedEffect(Unit) { inputFocusRequester.requestFocus() }

    NuvioDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.seekr_title),
        subtitle = stringResource(R.string.seekr_dialog_subtitle),
        width = 700.dp
    ) {
        Card(
            onClick = { inputFocusRequester.requestFocus() },
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { inputFocused = it.isFocused || it.hasFocus },
            colors = CardDefaults.colors(
                containerColor = NuvioTheme.colors.BackgroundElevated,
                focusedContainerColor = NuvioTheme.colors.BackgroundElevated
            ),
            border = CardDefaults.border(
                border = Border(BorderStroke(NuvioTheme.spacing.hairline, NuvioTheme.colors.Border), shape = shape),
                focusedBorder = Border(NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), shape = shape)
            ),
            shape = CardDefaults.shape(shape),
            scale = CardDefaults.scale(focusedScale = 1f)
        ) {
            Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = NuvioTheme.spacing.md)) {
                BasicTextField(
                    value = value,
                    onValueChange = { value = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(inputFocusRequester)
                        .onKeyEvent { event ->
                            event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_CENTER &&
                                event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN
                        },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { keyboard?.hide() }),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = NuvioTheme.colors.TextPrimary),
                    cursorBrush = SolidColor(if (inputFocused) NuvioTheme.colors.Primary else Color.Transparent),
                    decorationBox = { inner ->
                        if (value.isBlank()) {
                            Text(
                                text = stringResource(R.string.seekr_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                color = NuvioTheme.colors.TextTertiary
                            )
                        }
                        inner()
                    }
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            val buttonColors = ButtonDefaults.colors(
                containerColor = NuvioTheme.colors.BackgroundElevated,
                contentColor = NuvioTheme.colors.TextPrimary
            )
            Button(onClick = onDismiss, colors = buttonColors) {
                Text(stringResource(R.string.action_cancel))
            }
            Spacer(modifier = Modifier.width(NuvioTheme.spacing.sm))
            Button(
                onClick = {
                    SeekrStore.setApiKey(context, null)
                    onDismiss()
                },
                colors = buttonColors
            ) {
                Text(stringResource(R.string.seekr_clear))
            }
            Spacer(modifier = Modifier.width(NuvioTheme.spacing.sm))
            Button(
                enabled = !checking && value.isNotBlank(),
                onClick = {
                    val key = value.trim()
                    checking = true
                    scope.launch {
                        when (SeekrClient.validate(key)) {
                            SeekrKeyCheck.INVALID -> {
                                Toast.makeText(context, invalidMsg, Toast.LENGTH_SHORT).show()
                                checking = false
                            }
                            SeekrKeyCheck.UNKNOWN -> {
                                SeekrStore.setApiKey(context, key)
                                Toast.makeText(context, unverifiedMsg, Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                            SeekrKeyCheck.VALID -> {
                                SeekrStore.setApiKey(context, key)
                                Toast.makeText(context, savedMsg, Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                        }
                    }
                },
                colors = buttonColors
            ) {
                Text(stringResource(R.string.seekr_save))
            }
        }
    }
}
