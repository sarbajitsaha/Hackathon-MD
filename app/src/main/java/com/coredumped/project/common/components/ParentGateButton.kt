package com.coredumped.project.common.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.coredumped.project.R
import com.coredumped.project.common.utils.SoundEffects

/**
 * Simple 1-tap Settings / Parent Action button for low-tech parents and teachers.
 */
@Composable
fun ParentGateButton(
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 64.dp,
    iconSize: Dp = 32.dp,
    outerPadding: Dp = 16.dp,
    icon: ImageVector = Icons.Default.Settings,
    contentDescription: String? = null
) {
    val context = LocalContext.current
    val resolvedDesc = contentDescription ?: stringResource(R.string.settings_title)

    Box(
        modifier = modifier
            .padding(outerPadding)
            .size(buttonSize)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFF9500),
                        Color(0xFFFF2D55),
                        Color(0xFF5856D6)
                    )
                )
            )
            .clickable {
                SoundEffects.playTap(context)
                onUnlocked()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = resolvedDesc,
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
}
