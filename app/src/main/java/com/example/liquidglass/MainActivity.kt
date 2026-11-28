package com.example.liquidglass

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.offset
import androidx.core.view.WindowCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

private const val PREFERENCES = "liquid_glass_settings"
private const val GLASS_ENABLED = "glass_enabled"

class MainActivity : ComponentActivity(), SensorEventListener {
    private val tiltX = mutableFloatStateOf(0f)
    private val tiltY = mutableFloatStateOf(0f)
    private lateinit var sensorManager: SensorManager
    private var motionSensor: Sensor? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        motionSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        setContent {
            MaterialTheme {
                Launcher(tiltX = tiltX.floatValue, tiltY = tiltY.floatValue)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        motionSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onPause() {
        sensorManager.unregisterListener(this)
        super.onPause()
    }

    override fun onSensorChanged(event: SensorEvent) {
        val gravity = SensorManager.GRAVITY_EARTH
        val targetX = (event.values[0] / gravity).coerceIn(-0.8f, 0.8f)
        val targetY = (event.values[1] / gravity).coerceIn(-0.8f, 0.8f)
        tiltX.floatValue = tiltX.floatValue * 0.78f + targetX * 0.22f
        tiltY.floatValue = tiltY.floatValue * 0.78f + targetY * 0.22f
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

private data class AppEntry(
    val label: String,
    val packageName: String,
    val icon: Bitmap,
    val glassGlyph: Boolean = false
)

@Composable
private fun Launcher(tiltX: Float, tiltY: Float) {
    val context = LocalContext.current
    val apps = remember(context) { findApps(context) }
    val preferences = remember(context) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    }

    var drawerOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var glassEnabled by remember {
        mutableStateOf(preferences.getBoolean(GLASS_ENABLED, true))
    }
    var now by remember { mutableStateOf(Date()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = Date()
        }
    }
    BackHandler(drawerOpen) {
        drawerOpen = false
        query = ""
    }

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(Color(0x10071320)))
        Column(
            Modifier.fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(horizontal = 18.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().height(46.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = if (glassEnabled) "Liquid Glass · Вкл." else "Liquid Glass · Выкл.",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 12.sp
                )
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = glassEnabled,
                    onCheckedChange = { enabled ->
                        glassEnabled = enabled
                        preferences.edit().putBoolean(GLASS_ENABLED, enabled).apply()
                    }
                )
            }

            if (drawerOpen) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "‹",
                        modifier = Modifier.clickable {
                            drawerOpen = false
                            query = ""
                        }.padding(end = 14.dp),
                        color = Color.White,
                        fontSize = 34.sp
                    )
                    Column {
                        Text(
                            "Все приложения",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "${apps.size} приложений · блики от наклона",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 12.sp
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.18f))
                        .padding(12.dp)
                ) {
                    Text("⌕  ", color = Color.White, fontSize = 19.sp)
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(
                            color = Color.White,
                            fontSize = 16.sp
                        ),
                        decorationBox = { innerTextField ->
                            Box {
                                if (query.isEmpty()) {
                                    Text("Поиск приложений", color = Color.White.copy(alpha = 0.7f))
                                }
                                innerTextField()
                            }
                        }
                    )
                }
                val filteredApps = apps.filter {
                    it.label.contains(query, ignoreCase = true) ||
                        it.packageName.contains(query, ignoreCase = true)
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        GlassIcon(app, tiltX, tiltY, glassEnabled) {
                            launch(context, app.packageName)
                        }
                    }
                }
            } else {
                Text(
                    text = SimpleDateFormat("h:mm", Locale.getDefault()).format(now),
                    color = Color.White,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Light,
                    modifier = Modifier.padding(top = 6.dp)
                )
                val day = SimpleDateFormat("EEE", Locale.getDefault())
                    .format(now).uppercase(Locale.getDefault())
                val date = SimpleDateFormat("MMMM d", Locale.getDefault())
                    .format(now).uppercase(Locale.getDefault())
                Column(
                    Modifier.fillMaxWidth()
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(25.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.4f),
                                    Color.White.copy(alpha = 0.11f),
                                    Color(0x668EA6C0)
                                ),
                                start = Offset(tiltX * 150f, tiltY * 90f),
                                end = Offset(420f - tiltX * 100f, 180f - tiltY * 70f)
                            )
                        )
                        .padding(16.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(day, color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text(date, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                    }
                    Text(
                        text = SimpleDateFormat("d", Locale.getDefault()).format(now),
                        color = Color.White,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Light
                    )
                    Text("M     T     W     T     F     S     S", color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp)
                }

                Text(
                    text = "Приложения",
                    modifier = Modifier.padding(top = 18.dp, bottom = 10.dp),
                    color = Color.White,
                    fontSize = 14.sp
                )
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(apps.take(12), key = { it.packageName }) { app ->
                        GlassIcon(app, tiltX, tiltY, glassEnabled) {
                            launch(context, app.packageName)
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(25.dp))
                        .background(Color.White.copy(alpha = 0.2f))
                        .clickable { drawerOpen = true }
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text("⌕   Все приложения", color = Color.White, fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
private fun GlassIcon(
    app: AppEntry,
    tiltX: Float,
    tiltY: Float,
    glassEnabled: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(19.dp)
    val glassAmount by animateFloatAsState(
        targetValue = if (glassEnabled) 1f else 0f,
        animationSpec = tween(durationMillis = 280),
        label = "glass amount"
    )

    Column(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(64.dp)
                .shadow(
                    elevation = (8f * glassAmount).dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = 0.3f * glassAmount),
                    spotColor = Color.White.copy(alpha = 0.3f * glassAmount)
                )
                .clip(shape)
                .background(Color.White.copy(alpha = 0.08f * glassAmount)),
            contentAlignment = Alignment.Center
        ) {
            if (glassAmount > 0.01f && app.glassGlyph) {
                LiquidGlassOverlay(tiltX, tiltY, glassAmount)
            }
            Image(
                bitmap = app.icon.asImageBitmap(),
                contentDescription = app.label,
                modifier = Modifier.fillMaxSize()
                    .padding(4.dp)
                    .offset(x = (-tiltX * 1.8f).dp, y = (-tiltY * 1.8f).dp)
                    .clip(RoundedCornerShape(16.dp)),
                contentScale = ContentScale.Fit
            )
            if (glassAmount > 0.01f && !app.glassGlyph) {
                LiquidGlassOverlay(tiltX, tiltY, glassAmount)
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = app.label,
            color = Color.White,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LiquidGlassOverlay(tiltX: Float, tiltY: Float, strength: Float) {
    ComposeCanvas(Modifier.fillMaxSize()) {
        val radius = CornerRadius(19.dp.toPx(), 19.dp.toPx())
        val xShift = tiltX * size.width * 0.22f
        val yShift = tiltY * size.height * 0.22f
        val highlightCenter = Offset(
            x = size.width * (0.27f + tiltX * 0.23f),
            y = size.height * (0.18f + tiltY * 0.18f)
        )

        // Soft, changing transmission through the glass body.
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.34f),
                    Color(0x668EA4BB),
                    Color.White.copy(alpha = 0.06f),
                    Color(0x33465A70)
                ),
                start = Offset(-xShift, -yShift),
                end = Offset(size.width + xShift, size.height + yShift)
            ),
            cornerRadius = radius,
            alpha = strength
        )
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.62f),
                    Color(0x33DCEBFA),
                    Color.Transparent
                ),
                center = highlightCenter,
                radius = size.minDimension * 0.8f
            ),
            cornerRadius = radius,
            alpha = strength
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.74f),
                    Color.White.copy(alpha = 0.06f),
                    Color.Transparent,
                    Color(0x66798DA4)
                ),
                start = Offset(size.width * 0.12f + xShift, size.height * 0.05f + yShift),
                end = Offset(size.width * 0.95f - xShift, size.height * 0.92f - yShift)
            ),
            cornerRadius = radius,
            alpha = strength * 0.78f
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.72f),
            cornerRadius = radius,
            style = Stroke(width = 1.05.dp.toPx()),
            alpha = strength
        )
        drawRoundRect(
            color = Color(0xFF253242).copy(alpha = 0.44f),
            topLeft = Offset(1.6.dp.toPx(), 1.6.dp.toPx()),
            size = Size(size.width - 3.2.dp.toPx(), size.height - 3.2.dp.toPx()),
            cornerRadius = CornerRadius(17.dp.toPx(), 17.dp.toPx()),
            style = Stroke(width = 0.7.dp.toPx()),
            alpha = strength
        )

        // A narrow specular streak shifts with the accelerometer.
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.65f), Color.Transparent),
                start = Offset(size.width * 0.18f + xShift, size.height * 0.13f + yShift),
                end = Offset(size.width * 0.72f + xShift, size.height * 0.3f + yShift)
            ),
            start = Offset(size.width * 0.18f + xShift, size.height * 0.13f + yShift),
            end = Offset(size.width * 0.72f + xShift, size.height * 0.3f + yShift),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
            alpha = strength
        )
    }
}

private fun findApps(context: Context): List<AppEntry> {
    val packageManager = context.packageManager
    val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    @Suppress("DEPRECATION")
    val results: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= 33) {
        packageManager.queryIntentActivities(
            launcherIntent,
            PackageManager.ResolveInfoFlags.of(0)
        )
    } else {
        packageManager.queryIntentActivities(launcherIntent, 0)
    }

    return results.mapNotNull { result ->
        val packageName = result.activityInfo?.packageName ?: return@mapNotNull null
        try {
            val isFamilyLink = packageName.contains("familylink", ignoreCase = true)
            val isHomeDepot = packageName.contains("homedepot", ignoreCase = true) ||
                packageName.contains("home_depot", ignoreCase = true)
            val originalIcon = drawableToBitmap(result.loadIcon(packageManager), 192)
            AppEntry(
                label = result.loadLabel(packageManager).toString(),
                packageName = packageName,
                icon = when {
                    isFamilyLink -> extractBlueMark(originalIcon)
                    isHomeDepot -> extractGrayMark(originalIcon)
                    else -> originalIcon
                },
                glassGlyph = isFamilyLink || isHomeDepot
            )
        } catch (_: Exception) {
            null
        }
    }.distinctBy { it.packageName }
        .sortedBy { it.label.lowercase(Locale.getDefault()) }
}

/** Turns the Family Link white tile into a blue mark floating over the glass. */
private fun extractBlueMark(source: Bitmap): Bitmap {
    val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(source.width * source.height)
    source.getPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
    for (i in pixels.indices) {
        val color = pixels[i]
        val r = android.graphics.Color.red(color)
        val g = android.graphics.Color.green(color)
        val b = android.graphics.Color.blue(color)
        val sourceAlpha = android.graphics.Color.alpha(color)
        // White and near-white are the old icon plate; keep the blue artwork only.
        val blueStrength = (b - (r + g) / 2).coerceAtLeast(0)
        val alpha = (blueStrength * 1.7f).toInt().coerceIn(0, 255) * sourceAlpha / 255
        pixels[i] = android.graphics.Color.argb(alpha, 55, 115, 235)
    }
    output.setPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
    return output
}

/** Removes Home Depot's orange tile and recolors its white wordmark in cool gray. */
private fun extractGrayMark(source: Bitmap): Bitmap {
    val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(source.width * source.height)
    source.getPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
    for (i in pixels.indices) {
        val color = pixels[i]
        val r = android.graphics.Color.red(color)
        val g = android.graphics.Color.green(color)
        val b = android.graphics.Color.blue(color)
        val sourceAlpha = android.graphics.Color.alpha(color)
        // Orange background is close to (255, 96, 0); its antialiased edge fades away too.
        val orangeDistance = maxOf(
            kotlin.math.abs(r - 249),
            kotlin.math.abs(g - 96),
            kotlin.math.abs(b - 0)
        )
        val alpha = ((orangeDistance - 18) * 1.7f).toInt().coerceIn(0, 255) * sourceAlpha / 255
        pixels[i] = android.graphics.Color.argb(alpha, 205, 209, 216)
    }
    output.setPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
    return output
}

private fun launch(context: Context, packageName: String) {
    try {
        context.packageManager.getLaunchIntentForPackage(packageName)?.let(context::startActivity)
    } catch (_: Exception) {
        // Ignore apps that are disabled or no longer launchable.
    }
}

private fun drawableToBitmap(drawable: Drawable, size: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val previousBounds = android.graphics.Rect(drawable.bounds)
    drawable.setBounds(0, 0, size, size)
    drawable.draw(canvas)
    drawable.bounds = previousBounds
    return bitmap
}
