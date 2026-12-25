package com.mochi.manager.ui.lock

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.mochi.manager.data.Lock
import com.mochi.manager.data.LockBio
import com.mochi.manager.ui.theme.LocalMochi

/**
 * A number pad. [onSubmit] gets the PIN and returns an error text, or null when it was accepted.
 * The typed digits are always cleared after a try.
 */
@Composable
fun PinPad(
    title: String,
    subtitle: String?,
    onSubmit: (String) -> String?,
    showFinger: Boolean = false,
    onFinger: () -> Unit = {},
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val accent = LocalMochi.current.accent

    @Composable
    fun Key(label: String, onClick: () -> Unit) {
        Box(
            Modifier.size(68.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant).clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) { Text(label, fontSize = 24.sp, color = MaterialTheme.colorScheme.onSurface) }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurface)
        if (subtitle != null) Text(subtitle, fontSize = 13.sp, color = MaterialTheme.colorScheme.outline)
        Row(Modifier.height(20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(pin.length) { Box(Modifier.size(14.dp).clip(CircleShape).background(accent)) }
        }
        Text(error ?: " ", fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9")).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                row.forEach { d -> Key(d) { if (pin.length < 8) { pin += d; error = null } } }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (showFinger) Box(Modifier.size(68.dp).clip(CircleShape).clickable(onClick = onFinger), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Fingerprint, null, tint = accent, modifier = Modifier.size(34.dp))
            } else Spacer(Modifier.size(68.dp))
            Key("0") { if (pin.length < 8) { pin += "0"; error = null } }
            Box(Modifier.size(68.dp).clip(CircleShape).clickable { pin = pin.dropLast(1) }, contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Filled.Backspace, null, tint = MaterialTheme.colorScheme.onSurface)
            }
        }
        Button(enabled = pin.length >= 4, onClick = {
            val e = onSubmit(pin)
            pin = ""
            error = e
        }) { Text("OK") }
    }
}

/** Covers the whole app until the PIN or fingerprint is right. */
@Composable
fun LockOverlay() {
    val ctx = LocalContext.current
    val bio = remember { Lock.fingerprint && LockBio.available(ctx) }
    LaunchedEffect(Unit) { if (bio) LockBio.prompt(ctx) { Lock.locked = false } }
    BackHandler(true) { (ctx as? Activity)?.moveTaskToBack(true) }
    Surface(
        Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } },
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            PinPad(
                title = "MochiManager is locked",
                subtitle = "Enter your PIN",
                onSubmit = { pin -> if (Lock.tryPin(pin)) { Lock.locked = false; null } else Lock.errorText() },
                showFinger = bio,
                onFinger = { LockBio.prompt(ctx) { Lock.locked = false } },
            )
        }
    }
}

/** Make a PIN, or change it ([verifyFirst] asks for the current one first). */
@Composable
fun PinSetupDialog(verifyFirst: Boolean, onDone: () -> Unit, onDismiss: () -> Unit) {
    var stage by remember { mutableStateOf(if (verifyFirst) 0 else 1) }
    var first by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                PinPad(
                    title = when (stage) { 0 -> "Current PIN"; 1 -> "Choose a PIN"; else -> "Type it again" },
                    subtitle = if (stage == 0) null else "4 to 8 digits",
                    onSubmit = { pin ->
                        when (stage) {
                            0 -> if (Lock.tryPin(pin)) { stage = 1; null } else Lock.errorText()
                            1 -> { first = pin; stage = 2; null }
                            else -> if (pin == first) { Lock.setPin(pin); onDone(); null } else { stage = 1; "They didn't match. Try again." }
                        }
                    },
                )
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    }
}
