/*
 * SPDX-FileCopyrightText: 2024 Albert Vaca Cintora <albertvaka@gmail.com>
 *
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only OR LicenseRef-KDE-Accepted-GPL
 */

package org.kde.kdeconnect.ui.compose

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import org.kde.kdeconnect.ui.ThemeUtil

@Composable
fun KdeTheme(context : Context, content: @Composable () -> Unit) {
    val colorScheme = darkColorScheme(
        primary = Color(0xFF3B82F6),
        onPrimary = Color.White,
        background = Color(0xFF0C0D18),
        onBackground = Color(0xFFF5F5F7),
        surface = Color(0xFF0C0D18),
        onSurface = Color(0xFFF5F5F7),
        onSurfaceVariant = Color(0xFFB9BCC9),
    ).let { if (ThemeUtil.isBlack) it.copy(background = Color.Black, surface = Color.Black) else it }
    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}
