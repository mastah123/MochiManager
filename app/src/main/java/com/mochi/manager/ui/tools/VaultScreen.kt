package com.mochi.manager.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.ActionLog
import com.mochi.manager.data.ImgTools
import com.mochi.manager.data.LogKind
import com.mochi.manager.data.Vault
import kotlinx.coroutines.launch
import java.io.File

/** Lock files with a password (they become .mochi files) and unlock them again. */
@Composable
fun VaultScreen(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var lock by remember { mutableStateOf(true) }
    var picking by remember { mutableStateOf(false) }
    val items = remember { mutableStateListOf<String>() }
    var pw by remember { mutableStateOf("") }
    var pw2 by remember { mutableStateOf("") }
    var del by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }

    if (picking) PathPicker(
        if (lock) "Choose files to lock" else "Choose .mochi files to unlock",
        pickFolders = false, pickFiles = true, multi = true, onDismiss = { picking = false },
    ) { list ->
        list.forEach { if (it !in items) items.add(it) }
        picking = false
    }

    val ready = items.isNotEmpty() && pw.length >= 6 && (!lock || pw == pw2) && !busy

    fun run() {
        val list = items.toList()
        val p = pw.toCharArray()
        val doLock = lock
        val rm = del
        busy = true
        status = "Working ..."
        ImgTools.scope.launch {
            var ok = 0
            var failed = 0
            var wrong = 0
            for (path in list) {
                val f = File(path)
                try {
                    if (doLock) {
                        val dest = ImgTools.uniqueFile(f.parentFile ?: f.absoluteFile.parentFile!!, f.name, Vault.EXT)
                        Vault.encrypt(f, dest, p)
                        if (rm) f.delete()
                        ok++
                    } else if (!f.name.endsWith(".mochi", ignoreCase = true)) {
                        failed++
                    } else {
                        val stripped = f.name.dropLast(6)
                        var dest = File(f.parentFile, stripped)
                        var n = 1
                        while (dest.exists()) { dest = File(f.parentFile, "restored $n $stripped"); n++ }
                        try {
                            Vault.decrypt(f, dest, p)
                            if (rm) f.delete()
                            ok++
                        } catch (_: Vault.BadPassword) {
                            wrong++
                        }
                    }
                } catch (_: Throwable) {
                    failed++
                }
            }
            ActionLog.add(LogKind.ACTION, (if (doLock) "Locked " else "Unlocked ") + "$ok files with the vault")
            status = (if (doLock) "Locked $ok" else "Unlocked $ok") + " file${if (ok == 1) "" else "s"}" +
                (if (wrong > 0) ", $wrong: wrong password or damaged" else "") + (if (failed > 0) ", $failed failed" else "")
            if (wrong == 0) items.clear()
            busy = false
            ImgTools.toast(ctx, status)
        }
    }

    ToolPage(modifier) {
        ChipRow(listOf(true, false), lock, { if (it) "Lock files" else "Unlock files" }, !busy) { lock = it; items.clear(); status = "" }
        PickRow(if (lock) "Files to lock" else "Files to unlock (.mochi)", if (items.isEmpty()) null else "${items.size} chosen", Icons.Filled.InsertDriveFile, enabled = !busy) { picking = true }
        if (items.isNotEmpty()) ToolCard("${items.size} file${if (items.size == 1) "" else "s"}") {
            items.toList().forEach { Text(it, fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurface) }
            TextButton(onClick = { items.clear() }, enabled = !busy) { Text("Clear list") }
        }
        ToolCard("Password") {
            OutlinedTextField(pw, { pw = it }, label = { Text("Password (6 or more characters)") }, singleLine = true, enabled = !busy,
                visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
            if (lock) OutlinedTextField(pw2, { pw2 = it }, label = { Text("Type it again") }, singleLine = true, enabled = !busy,
                visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(),
                isError = pw2.isNotEmpty() && pw != pw2)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Checkbox(checked = del, onCheckedChange = { del = it }, enabled = !busy)
                Text(if (lock) "Delete the original after locking" else "Delete the .mochi file after unlocking", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
            }
            Button(modifier = Modifier.fillMaxWidth(), enabled = ready, onClick = { run() }) { Text(if (lock) "Lock" else "Unlock") }
            if (status.isNotEmpty()) Text(status, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
        }
        Hint("Locked files are saved next to the original as name.ext.mochi (AES-256). There is no way to recover a forgotten password, so keep it safe.")
    }
}
