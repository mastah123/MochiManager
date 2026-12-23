package com.mochi.manager.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochi.manager.data.AppSettings
import com.mochi.manager.ui.theme.Accent
import com.mochi.manager.ui.theme.AppTheme
import com.mochi.manager.ui.theme.ThemeDef
import com.mochi.manager.ui.theme.ThemeMode
import com.mochi.manager.ui.theme.ThemeSpec
import com.mochi.manager.ui.theme.isDark
import com.mochi.manager.ui.theme.resolveSpec
import com.mochi.manager.ui.theme.toDef
import com.mochi.manager.ui.theme.toSpec

private class ThemeRow(val id: String, val name: String, val spec: ThemeSpec)

private val PRESET_COLORS = listOf(
    0xFFFFFFFF, 0xFFFFFDF6, 0xFFF6EFE4, 0xFFFAF6F6, 0xFFF4EFE8, 0xFFE2D4E0,
    0xFF949AB1, 0xFF7C7E9D, 0xFF4C5372, 0xFFB88B6F, 0xFF8B6F4F, 0xFFA78CAB,
    0xFF4B2E52, 0xFF6B7F6E, 0xFFA6D3A0, 0xFFF9B17A, 0xFFFFE59A, 0xFFFFB5C1,
    0xFFD4B06A, 0xFF5D7EA8, 0xFF2D3250, 0xFF142B52, 0xFF0A1026, 0xFF161E33,
    0xFF232925, 0xFF111111, 0xFF333333, 0xFF8E7BE6, 0xFFE8799F, 0xFF5DB88F,
).map { it.toInt() }

/** List of themes with a preview, a check on the one in use and an edit button. */
@Composable
fun ThemeScreen(settings: AppSettings, modifier: Modifier = Modifier) {
    val system = isSystemInDarkTheme()
    var editId by remember { mutableStateOf<String?>(null) }
    var newDef by remember { mutableStateOf<ThemeDef?>(null) }

    val rows = ArrayList<ThemeRow>()
    AppTheme.entries.forEach { t ->
        if (t == AppTheme.MOCHI) {
            rows.add(ThemeRow(t.name, t.label, resolveSpec(t, t.isDark(settings.themeMode, system), settings.accent)))
        } else if (t.name !in settings.hiddenThemes) {
            val o = settings.defs.firstOrNull { it.id == t.name }
            rows.add(
                if (o != null) ThemeRow(t.name, o.name, o.toSpec())
                else ThemeRow(t.name, t.label, resolveSpec(t, t.fixedDark == true, settings.accent)),
            )
        }
    }
    settings.defs.filter { d -> AppTheme.entries.none { it.name == d.id } }
        .forEach { rows.add(ThemeRow(it.id, it.name, it.toSpec())) }

    val canRestore = settings.hiddenThemes.isNotEmpty() ||
        settings.defs.any { d -> AppTheme.entries.any { it.name == d.id } }

    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding(),
    ) {
        rows.forEach { row ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { settings.selectTheme(row.id) }
                    .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ThemePreview(row.spec)
                Text(
                    row.name,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .padding(start = 16.dp)
                        .weight(1f),
                )
                if (settings.themeId == row.id) {
                    Box(
                        Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                    }
                }
                IconButton(onClick = { editId = row.id }) {
                    Icon(Icons.Filled.Edit, "Edit", tint = MaterialTheme.colorScheme.outline)
                }
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant),
            )
        }
        TextButton(
            onClick = {
                val cur = rows.firstOrNull { it.id == settings.themeId } ?: rows.first()
                newDef = cur.spec.toDef("c${System.currentTimeMillis()}", "My theme")
            },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Icon(Icons.Filled.Add, null, tint = MaterialTheme.colorScheme.primary)
            Text("New theme", color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 8.dp))
        }
        if (canRestore) {
            TextButton(onClick = { settings.restoreThemes() }, modifier = Modifier.padding(horizontal = 8.dp)) {
                Text("Restore built-in themes", color = MaterialTheme.colorScheme.outline)
            }
        }
    }

    val id = editId
    if (id == AppTheme.MOCHI.name) {
        DefaultThemeDialog(settings) { editId = null }
    } else if (id != null) {
        val row = rows.firstOrNull { it.id == id }
        if (row != null) {
            val initial = settings.defs.firstOrNull { it.id == id } ?: row.spec.toDef(id, row.name)
            EditThemeDialog(
                initial = initial,
                isNew = false,
                onSave = { settings.saveDef(it); editId = null },
                onDelete = { settings.deleteTheme(id); editId = null },
                onDismiss = { editId = null },
            )
        }
    }
    val fresh = newDef
    if (fresh != null) {
        EditThemeDialog(
            initial = fresh,
            isNew = true,
            onSave = { settings.saveDef(it); settings.selectTheme(it.id); newDef = null },
            onDelete = null,
            onDismiss = { newDef = null },
        )
    }
}

@Composable
private fun EditThemeDialog(
    initial: ThemeDef,
    isNew: Boolean,
    onSave: (ThemeDef) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initial.name) }
    var header by remember { mutableStateOf(initial.header) }
    var bg by remember { mutableStateOf(initial.bg) }
    var card by remember { mutableStateOf(initial.card) }
    var accent by remember { mutableStateOf(initial.accent) }
    var text by remember { mutableStateOf(initial.text) }
    var armed by remember { mutableStateOf(false) }
    val draft = ThemeDef(initial.id, name, header, bg, card, accent, text)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "New theme" else "Edit theme") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ThemePreview(draft.toSpec())
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(24) },
                        singleLine = true,
                        label = { Text("Name") },
                        modifier = Modifier
                            .padding(start = 12.dp)
                            .weight(1f),
                    )
                }
                ColorField("Header", header) { header = it }
                ColorField("Background", bg) { bg = it }
                ColorField("Cards", card) { card = it }
                ColorField("Accent", accent) { accent = it }
                ColorField("Text", text) { text = it }
                if (onDelete != null) {
                    TextButton(onClick = { if (armed) onDelete() else armed = true }) {
                        Text(if (armed) "Tap again to delete" else "Delete theme", color = Color(0xFFE5566A))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(draft.copy(name = name.trim().ifEmpty { "My theme" })) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun ColorField(label: String, value: Int, onChange: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var hex by remember { mutableStateOf(String.format("%06X", value and 0xFFFFFF)) }
    Column(Modifier.padding(top = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(value))
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    .clickable { open = !open },
            )
            OutlinedTextField(
                value = hex,
                onValueChange = { t ->
                    val h = t.uppercase().filter { it in "0123456789ABCDEF" }.take(6)
                    hex = h
                    if (h.length == 6) onChange(0xFF000000.toInt() or h.toInt(16))
                },
                singleLine = true,
                prefix = { Text("#") },
                modifier = Modifier
                    .padding(start = 8.dp)
                    .width(112.dp),
            )
        }
        if (open) {
            PRESET_COLORS.chunked(6).forEach { colors ->
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    colors.forEach { c ->
                        Box(
                            Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                .clickable {
                                    hex = String.format("%06X", c and 0xFFFFFF)
                                    onChange(c)
                                },
                        )
                    }
                }
            }
        }
    }
}

/** Light/Dark and pastel color for the Default Theme (these used to live in Settings). */
@Composable
private fun DefaultThemeDialog(settings: AppSettings, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Default Theme") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Mode", fontSize = 13.sp, color = MaterialTheme.colorScheme.outline)
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        val on = settings.themeMode == mode
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface)
                                .border(
                                    1.dp,
                                    if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(12.dp),
                                )
                                .clickable { settings.updateThemeMode(mode) }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                mode.label,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                Text("Color", fontSize = 13.sp, color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(top = 16.dp))
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Accent.entries.forEach { a ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { settings.updateAccent(a) },
                        ) {
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(a.swatch)
                                    .then(
                                        if (settings.accent == a) {
                                            Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        } else {
                                            Modifier
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (settings.accent == a) {
                                    Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                            Text(a.label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
}

/** A tiny drawing of the Home page in the theme's colors. */
@Composable
private fun ThemePreview(spec: ThemeSpec) {
    val p = spec.palette
    Column(
        Modifier
            .width(64.dp)
            .height(64.dp)
            .clip(RoundedCornerShape(6.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
            .background(spec.scheme.background),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(16.dp)
                .background(Brush.horizontalGradient(listOf(p.headerStart, p.headerEnd))),
        )
        Row(
            Modifier.padding(horizontal = 5.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            repeat(2) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(p.card)
                        .border(0.5.dp, spec.scheme.outlineVariant, RoundedCornerShape(3.dp)),
                )
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            p.tiles.take(4).forEach { c ->
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(c),
                )
            }
        }
    }
}
