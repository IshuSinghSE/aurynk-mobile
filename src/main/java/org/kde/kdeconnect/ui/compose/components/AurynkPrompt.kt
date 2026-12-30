/*
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only
 */

package org.kde.kdeconnect.ui.compose.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun AurynkPrompt(
    title: String,
    message: String,
    positive: String?,
    negative: String?,
    onPositive: () -> Unit,
    onNegative: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().padding(12.dp)
            .background(Color(0xFF14162A), RoundedCornerShape(28.dp))
            .verticalScroll(rememberScrollState()).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Headline(title, message)
        if (positive != null) PillButton(positive, onPositive, primary = true)
        if (negative != null) PillButton(negative, onNegative)
    }
}
