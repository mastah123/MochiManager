package com.mochi.manager.ui.components

import androidx.compose.runtime.compositionLocalOf

/** Settings that change how files and folders are drawn. */
val LocalThumbnails = compositionLocalOf { true }
val LocalFolderIcons = compositionLocalOf { true }
val LocalFolderSizes = compositionLocalOf { true }
