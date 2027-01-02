package com.aether.dynamic.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

/**
 * Renders the actual installed launcher icon for this app / build variant via `PackageManager`.
 * Supports Android Adaptive Icons (foreground, background, and system mask) natively without
 * maintaining any duplicate or hand-drawn brand emblem.
 */
@Composable
fun LauncherAppIcon(
    size: Dp,
    contentDescription: String? = "Aether Dynamic",
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val px = with(LocalDensity.current) { size.roundToPx().coerceAtLeast(1) }
    val iconBitmap = remember(context.packageName, context.applicationInfo.icon, px) {
        val rawDrawable = context.packageManager.getApplicationIcon(context.applicationInfo)
        val drawable = rawDrawable.constantState?.newDrawable(context.resources)?.mutate() ?: rawDrawable
        val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, px, px)
        drawable.draw(canvas)
        bitmap.asImageBitmap()
    }
    Image(
        bitmap = iconBitmap,
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size),
    )
}
