package com.nuvio.tv.ui.components

import android.text.format.DateFormat
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.nuvio.tv.ui.theme.UiEffects
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Small top-right clock for the home screen; hidden when "Saati göster" is off. */
@Composable
fun HomeClock(modifier: Modifier = Modifier) {
    val enabled by UiEffects.showClock.collectAsState()
    if (!enabled) return
    val context = LocalContext.current
    val pattern = remember(context) { if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm a" }
    val format = remember(pattern) { SimpleDateFormat(pattern, Locale.getDefault()) }
    var now by remember { mutableStateOf(format.format(Date())) }
    LaunchedEffect(format) {
        while (true) {
            now = format.format(Date())
            val ms = System.currentTimeMillis()
            delay(60_000L - ms % 60_000L + 50L)
        }
    }
    Text(
        text = now,
        modifier = modifier.padding(top = 22.dp, end = 36.dp),
        style = TextStyle(
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            shadow = Shadow(Color.Black.copy(alpha = 0.6f), blurRadius = 8f)
        )
    )
}
