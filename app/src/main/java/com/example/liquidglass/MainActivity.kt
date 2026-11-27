package com.example.liquidglass

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    LiquidGlassScreen()
                }
            }
        }
    }
}

data class AppEntry(
    val label: String,
    val packageName: String,
    val icon: Drawable
)

@Composable
fun LiquidGlassScreen() {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var selected by remember { mutableStateOf<AppEntry?>(null) }
    var busy by remember { mutableStateOf(false) }
    var savedPath by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val loaded = loadLaunchableApps(context)
        apps = loaded
        selected = loaded.firstOrNull()
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Liquid Glass Icon Maker", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))

        Box(
            Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFF777777)),
            contentAlignment = Alignment.Center
        ) {
            val entry = selected
            if (entry != null) {
                val bmp = remember(entry.packageName) {
                    makeLiquidGlassIcon(entry, size = 512)
                }
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = entry.label,
                    modifier = Modifier.size(190.dp),
                    contentScale = ContentScale.Fit
                )
            } else {
                Text("Загрузка приложений…")
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                enabled = selected != null && !busy,
                onClick = {
                    val entry = selected ?: return@Button
                    busy = true
                    val bmp = makeLiquidGlassIcon(entry, size = 1024)
                    savedPath = savePng(context, bmp, "liquid_${entry.packageName}_${ts()}.png")
                    busy = false
                    Toast.makeText(
                        context,
                        savedPath ?: "Не удалось сохранить",
                        Toast.LENGTH_LONG
                    ).show()
                }
            ) { Text(if (busy) "Сохранение…" else "Сохранить PNG") }

            OutlinedButton(onClick = { openGallery(context) }) {
                Text("Открыть галерею")
            }
        }

        savedPath?.let {
            Spacer(Modifier.height(8.dp))
            Text("Сохранено: $it", style = MaterialTheme.typography.bodySmall)
        }

        Spacer(Modifier.height(12.dp))
        Text("Приложения", style = MaterialTheme.typography.titleMedium)

        LazyColumn(Modifier.fillMaxSize()) {
            items(apps, key = { it.packageName }) { app ->
                Card(
                    onClick = { selected = app },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    ListItem(
                        headlineContent = { Text(app.label) },
                        supportingContent = { Text(app.packageName) },
                        leadingContent = {
                            Image(
                                bitmap = drawableToBitmap(app.icon, 96).asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier.size(42.dp)
                            )
                        }
                    )
                }
                HorizontalDivider()
            }
        }
    }
}

private fun loadLaunchableApps(context: Context): List<AppEntry> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    @Suppress("DEPRECATION")
    val list: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= 33) {
        pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
    } else {
        pm.queryIntentActivities(intent, 0)
    }
    return list
        .map {
            AppEntry(
                label = it.loadLabel(pm).toString(),
                packageName = it.activityInfo.packageName,
                icon = it.loadIcon(pm)
            )
        }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase(Locale.getDefault()) }
}

private fun ts(): String =
    SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

private fun drawableToBitmap(d: Drawable, size: Int): Bitmap {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    d.setBounds(0, 0, size, size)
    d.draw(c)
    return bmp
}

private fun makeLiquidGlassIcon(app: AppEntry, size: Int): Bitmap {
    val icon = drawableToBitmap(app.icon, size)

    // "матовое стекло": сильно уменьшаем и растягиваем обратно с фильтрацией
    val tiny = Bitmap.createScaledBitmap(icon, (size / 8).coerceAtLeast(1), (size / 8).coerceAtLeast(1), true)
    val frosted = Bitmap.createScaledBitmap(tiny, size, size, true)

    val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)

    // мягкая тень
    val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(70, 0, 0, 0)
        maskFilter = BlurMaskFilter(size * 0.05f, BlurMaskFilter.Blur.NORMAL)
    }
    canvas.drawRoundRect(
        RectF(size * 0.08f, size * 0.10f, size * 0.92f, size * 0.94f),
        size * 0.25f, size * 0.25f, shadow
    )

    // стеклянная пластина
    val plate = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(92, 245, 245, 245)
    }
    val rect = RectF(size * 0.10f, size * 0.08f, size * 0.90f, size * 0.90f)
    canvas.drawRoundRect(rect, size * 0.24f, size * 0.24f, plate)

    // иконка внутри стекла
    val contentPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        alpha = 205
    }
    val inner = RectF(size * 0.22f, size * 0.20f, size * 0.78f, size * 0.78f)
    canvas.drawBitmap(frosted, null, inner, contentPaint)

    // белое стеклянное свечение
    val glass = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, size * 0.08f, 0f, size * 0.90f,
            intArrayOf(
                android.graphics.Color.argb(170, 255, 255, 255),
                android.graphics.Color.argb(60, 255, 255, 255),
                android.graphics.Color.argb(95, 30, 30, 30)
            ),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRoundRect(rect, size * 0.24f, size * 0.24f, glass)

    // блик сверху
    val spec = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, size * 0.10f, 0f, size * 0.38f,
            android.graphics.Color.argb(150, 255, 255, 255),
            android.graphics.Color.argb(0, 255, 255, 255),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRoundRect(
        RectF(size * 0.18f, size * 0.12f, size * 0.82f, size * 0.40f),
        size * 0.20f, size * 0.20f, spec
    )

    // тонкая светлая кайма
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = size * 0.012f
        color = android.graphics.Color.argb(190, 255, 255, 255)
    }
    canvas.drawRoundRect(rect, size * 0.24f, size * 0.24f, stroke)

    // легкий шум
    val rnd = Random(app.packageName.hashCode())
    val noise = Paint(Paint.ANTI_ALIAS_FLAG)
    val n = size / 3
    for (i in 0 until n) {
        val x = rnd.nextInt(size).toFloat()
        val y = rnd.nextInt(size).toFloat()
        noise.color = android.graphics.Color.argb(rnd.nextInt(12), 255, 255, 255)
        canvas.drawCircle(x, y, rnd.nextInt(2).toFloat() + 0.5f, noise)
    }

    return out
}

private fun savePng(context: Context, bmp: Bitmap, name: String): String? {
    val values = android.content.ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, name)
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        if (Build.VERSION.SDK_INT >= 29) {
            put(MediaStore.Images.Media.RELATIVE_PATH, android.os.Environment.DIRECTORY_PICTURES + "/LiquidGlassIcons")
        }
    }
    val uri: Uri? = context.contentResolver.insert(
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
    )
    return uri?.let {
        context.contentResolver.openOutputStream(it)?.use { os ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, os)
        }
        "Pictures/LiquidGlassIcons/$name"
    }
}

private fun openGallery(context: Context) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        data = Uri.parse("content://media/external/images/media/")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    context.startActivity(Intent.createChooser(intent, "Открыть галерею"))
}
