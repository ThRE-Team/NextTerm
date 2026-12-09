/*
 * Kieboard - Custom Background Aspect-Ratio Image Cropper
 * Copyright (C) 2026 ThRE Team
 */
package id.thre.kieboard

import android.app.Activity
import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import id.thre.ui.EnjoyTheme
import id.thre.ui.NextSimpleTopBar
import id.thre.ui.rememberNextBorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class ImageCropActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        super.onCreate(savedInstanceState)

        val sourceType = intent.getStringExtra(EXTRA_SOURCE_TYPE) ?: KieboardPrefs.BG_CUSTOM
        val isWallpaperSource = sourceType == KieboardPrefs.BG_WALLPAPER
        val sourceUri = resolveSourceUri(intent)

        if (!isWallpaperSource && sourceUri == null) {
            Toast.makeText(this, "Invalid or missing image", Toast.LENGTH_SHORT).show()
            setResult(Activity.RESULT_CANCELED)
            finish()
            return
        }

        val prefs = KieboardPrefs(this)
        val requestedRatio = intent.getFloatExtra(EXTRA_ASPECT_RATIO, 0f)
        val targetAspectRatio = if (requestedRatio > 0.1f) {
            requestedRatio
        } else {
            computeDefaultKeyboardAspectRatio(this, prefs)
        }

        setContent {
            EnjoyTheme {
                ImageCropScreen(
                    sourceUri = sourceUri,
                    sourceType = sourceType,
                    targetAspectRatio = targetAspectRatio,
                    onCancel = {
                        setResult(Activity.RESULT_CANCELED)
                        finish()
                    },
                    onCropSaved = { savedFile ->
                        val resultIntent = Intent().apply {
                            putExtra(EXTRA_OUTPUT_PATH, savedFile.absolutePath)
                            data = Uri.fromFile(savedFile)
                        }
                        setResult(Activity.RESULT_OK, resultIntent)
                        finish()
                    }
                )
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun resolveSourceUri(intent: Intent?): Uri? {
        if (intent == null) return null
        intent.data?.let { return it }
        intent.getStringExtra(EXTRA_IMAGE_URI)
            ?.takeIf { it.isNotBlank() }
            ?.let { return runCatching { Uri.parse(it) }.getOrNull() }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_SOURCE_URI, Uri::class.java)
        } else {
            intent.getParcelableExtra(EXTRA_SOURCE_URI)
        }
    }

    private fun computeDefaultKeyboardAspectRatio(context: Context, prefs: KieboardPrefs): Float {
        val dm = context.resources.displayMetrics
        val screenWidthPx = min(dm.widthPixels, dm.heightPixels).toFloat().coerceAtLeast(360f)
        val density = dm.density.coerceAtLeast(1f)
        val scaleFactor = (prefs.heightScale / 100f).coerceIn(0.7f, 1.3f)
        val estimatedKeyboardHeightPx = (258f * density * scaleFactor).coerceAtLeast(140f)
        return (screenWidthPx / estimatedKeyboardHeightPx).coerceIn(1.1f, 3.2f)
    }

    companion object {
        const val EXTRA_SOURCE_URI = "extra_source_uri"
        const val EXTRA_ASPECT_RATIO = "extra_aspect_ratio"
        const val EXTRA_OUTPUT_PATH = "extra_output_path"
        const val EXTRA_SOURCE_TYPE = "extra_source_type"
        const val EXTRA_IMAGE_URI = "extra_image_uri"

        fun createIntent(
            context: Context,
            sourceUri: Uri,
            aspectRatio: Float = 0f
        ): Intent {
            return Intent(context, ImageCropActivity::class.java).apply {
                data = sourceUri
                putExtra(EXTRA_SOURCE_URI, sourceUri)
                if (aspectRatio > 0f) {
                    putExtra(EXTRA_ASPECT_RATIO, aspectRatio)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ImageCropScreen(
    sourceUri: Uri?,
    sourceType: String,
    targetAspectRatio: Float,
    onCancel: () -> Unit,
    onCropSaved: (File) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cardBorder = rememberNextBorder()

    var loadedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var userScale by remember { mutableFloatStateOf(1f) }
    var userOffset by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(sourceUri, sourceType) {
        isLoading = true
        val bmp = withContext(Dispatchers.IO) {
            if (sourceType == KieboardPrefs.BG_WALLPAPER) {
                decodeSystemWallpaperBitmap(context, maxDimension = 2048)
            } else if (sourceUri != null) {
                decodeSampledRotatedBitmap(context, sourceUri, maxDimension = 2048)
            } else {
                null
            }
        }
        loadedBitmap = bmp
        isLoading = false
        if (bmp == null) {
            Toast.makeText(context, "Failed to load image", Toast.LENGTH_SHORT).show()
            onCancel()
        }
    }

    val cropRect = remember(canvasSize, targetAspectRatio) {
        computeCropRect(canvasSize, targetAspectRatio)
    }

    val baseScale = remember(loadedBitmap, cropRect) {
        val bmp = loadedBitmap
        if (bmp == null || cropRect.width <= 0f || cropRect.height <= 0f) {
            1f
        } else {
            max(
                cropRect.width / bmp.width.toFloat(),
                cropRect.height / bmp.height.toFloat()
            )
        }
    }

    fun clampOffset(rawOffset: Offset, scaleMultiplier: Float): Offset {
        val bmp = loadedBitmap ?: return Offset.Zero
        if (cropRect.width <= 0f || cropRect.height <= 0f) return Offset.Zero

        val effectiveScale = baseScale * scaleMultiplier
        val scaledW = bmp.width * effectiveScale
        val scaledH = bmp.height * effectiveScale

        val maxOffsetX = max(0f, (scaledW - cropRect.width) / 2f)
        val maxOffsetY = max(0f, (scaledH - cropRect.height) / 2f)

        return Offset(
            x = rawOffset.x.coerceIn(-maxOffsetX, maxOffsetX),
            y = rawOffset.y.coerceIn(-maxOffsetY, maxOffsetY)
        )
    }

    Scaffold(
        containerColor = Color(0xFF0C0E12),
        topBar = {
            NextSimpleTopBar(
                title = "Crop Keyboard Wallpaper",
                subtitle = String.format(Locale.US, "Ratio %.2f : 1", targetAspectRatio),
                pillBorder = cardBorder,
                onBack = onCancel
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF14171D))
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        userScale = 1f
                        userOffset = Offset.Zero
                    },
                    enabled = !isSaving && loadedBitmap != null
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Reset",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Reset")
                }

                OutlinedButton(
                    onClick = onCancel,
                    enabled = !isSaving
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Cancel",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Cancel")
                }

                Button(
                    onClick = {
                        val bmp = loadedBitmap ?: return@Button
                        if (isSaving || cropRect.width <= 0f || cropRect.height <= 0f) return@Button
                        isSaving = true
                        scope.launch {
                            val savedFile = withContext(Dispatchers.IO) {
                                performCropAndSave(
                                    context = context,
                                    source = bmp,
                                    sourceType = sourceType,
                                    cropRect = cropRect,
                                    baseScale = baseScale,
                                    userScale = userScale,
                                    userOffset = userOffset
                                )
                            }
                            isSaving = false
                            if (savedFile != null) {
                                onCropSaved(savedFile)
                            } else {
                                Toast.makeText(
                                    context,
                                    "Failed to save cropped image",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    enabled = !isSaving && loadedBitmap != null,
                    modifier = Modifier.weight(1f)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Save",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Apply", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .onSizeChanged { canvasSize = it }
                .pointerInput(loadedBitmap, cropRect, baseScale) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (userScale * zoom).coerceIn(1f, 5f)
                        val nextOffset = clampOffset(userOffset + pan, nextScale)
                        userScale = nextScale
                        userOffset = nextOffset
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            val bmp = loadedBitmap
            if (isLoading || bmp == null) {
                CircularProgressIndicator()
            } else {
                val imageBitmap = remember(bmp) { bmp.asImageBitmap() }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val effectiveScale = baseScale * userScale
                    val drawW = bmp.width * effectiveScale
                    val drawH = bmp.height * effectiveScale

                    val drawLeft = cropRect.center.x - (drawW / 2f) + userOffset.x
                    val drawTop = cropRect.center.y - (drawH / 2f) + userOffset.y

                    drawImage(
                        image = imageBitmap,
                        dstOffset = IntOffset(drawLeft.roundToInt(), drawTop.roundToInt()),
                        dstSize = IntSize(drawW.roundToInt(), drawH.roundToInt())
                    )

                    val holePath = Path().apply {
                        addRect(cropRect)
                    }
                    clipPath(holePath, clipOp = ClipOp.Difference) {
                        drawRect(color = Color.Black.copy(alpha = 0.68f))
                    }

                    drawRect(
                        color = Color.White,
                        topLeft = cropRect.topLeft,
                        size = cropRect.size,
                        style = Stroke(width = 2.dp.toPx())
                    )

                    val gridColor = Color.White.copy(alpha = 0.32f)
                    val gridStroke = 1.dp.toPx()
                    for (i in 1..2) {
                        val x = cropRect.left + (cropRect.width * i / 3f)
                        drawLine(
                            color = gridColor,
                            start = Offset(x, cropRect.top),
                            end = Offset(x, cropRect.bottom),
                            strokeWidth = gridStroke
                        )
                        val y = cropRect.top + (cropRect.height * i / 3f)
                        drawLine(
                            color = gridColor,
                            start = Offset(cropRect.left, y),
                            end = Offset(cropRect.right, y),
                            strokeWidth = gridStroke
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Pinch to zoom • Drag to adjust position",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

private fun computeCropRect(canvasSize: IntSize, aspectRatio: Float): Rect {
    if (canvasSize.width <= 0 || canvasSize.height <= 0) return Rect.Zero
    val horizontalMargin = canvasSize.width * 0.06f
    val verticalMargin = canvasSize.height * 0.14f

    val maxW = (canvasSize.width - horizontalMargin * 2f).coerceAtLeast(100f)
    val maxH = (canvasSize.height - verticalMargin * 2f).coerceAtLeast(100f)

    var rectW = maxW
    var rectH = rectW / aspectRatio
    if (rectH > maxH) {
        rectH = maxH
        rectW = rectH * aspectRatio
    }

    val left = (canvasSize.width - rectW) / 2f
    val top = (canvasSize.height - rectH) / 2f
    return Rect(offset = Offset(left, top), size = Size(rectW, rectH))
}

@Suppress("MissingPermission")
private fun decodeSystemWallpaperBitmap(context: Context, maxDimension: Int): Bitmap? {
    return runCatching {
        val wm = WallpaperManager.getInstance(context)
        val drawable = wm.drawable ?: return null
        val origW = drawable.intrinsicWidth.takeIf { it > 0 } ?: 1080
        val origH = drawable.intrinsicHeight.takeIf { it > 0 } ?: 2400

        var scale = 1
        while (origW / scale > maxDimension || origH / scale > maxDimension) {
            scale *= 2
        }
        val w = (origW / scale).coerceAtLeast(1)
        val h = (origH / scale).coerceAtLeast(1)

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bmp)
        drawable.setBounds(0, 0, w, h)
        drawable.draw(canvas)
        bmp
    }.getOrNull()
}

private fun decodeSampledRotatedBitmap(
    context: Context,
    uri: Uri,
    maxDimension: Int
): Bitmap? {
    return runCatching {
        val boundsOpts = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }

        val srcW = boundsOpts.outWidth
        val srcH = boundsOpts.outHeight
        if (srcW <= 0 || srcH <= 0) return null

        var sampleSize = 1
        while (srcW / sampleSize > maxDimension || srcH / sampleSize > maxDimension) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val rotationDegrees = resolveExifRotation(context, uri)
        if (rotationDegrees == 0) {
            rawBitmap
        } else {
            val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
            val rotated = Bitmap.createBitmap(
                rawBitmap,
                0,
                0,
                rawBitmap.width,
                rawBitmap.height,
                matrix,
                true
            )
            if (rotated != rawBitmap) {
                rawBitmap.recycle()
            }
            rotated
        }
    }.getOrNull()
}

private fun resolveExifRotation(context: Context, uri: Uri): Int {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val exif = ExifInterface(input)
            when (
                exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            ) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        } ?: 0
    }.getOrDefault(0)
}

private fun performCropAndSave(
    context: Context,
    source: Bitmap,
    sourceType: String,
    cropRect: Rect,
    baseScale: Float,
    userScale: Float,
    userOffset: Offset
): File? {
    return runCatching {
        val effectiveScale = baseScale * userScale
        val drawW = source.width * effectiveScale
        val drawH = source.height * effectiveScale

        val drawLeft = cropRect.center.x - (drawW / 2f) + userOffset.x
        val drawTop = cropRect.center.y - (drawH / 2f) + userOffset.y

        val srcLeft = ((cropRect.left - drawLeft) / effectiveScale)
            .roundToInt()
            .coerceIn(0, source.width - 1)
        val srcTop = ((cropRect.top - drawTop) / effectiveScale)
            .roundToInt()
            .coerceIn(0, source.height - 1)
        val srcWidth = (cropRect.width / effectiveScale)
            .roundToInt()
            .coerceIn(1, source.width - srcLeft)
        val srcHeight = (cropRect.height / effectiveScale)
            .roundToInt()
            .coerceIn(1, source.height - srcTop)

        val cropped = Bitmap.createBitmap(source, srcLeft, srcTop, srcWidth, srcHeight)

        val maxOutputWidth = 1440
        val finalBitmap = if (cropped.width > maxOutputWidth) {
            val ratio = maxOutputWidth.toFloat() / cropped.width.toFloat()
            val targetH = (cropped.height * ratio).roundToInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(cropped, maxOutputWidth, targetH, true)
            if (scaled != cropped) cropped.recycle()
            scaled
        } else {
            cropped
        }

        val prefs = KieboardPrefs(context)
        val outFile = prefs.getBackgroundImageFile()
        outFile.parentFile?.mkdirs()
        FileOutputStream(outFile).use { fos ->
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)
        }
        if (finalBitmap != source) {
            finalBitmap.recycle()
        }

        prefs.backgroundMode = when (sourceType) {
            KieboardPrefs.BG_WALLPAPER -> KieboardPrefs.BG_WALLPAPER
            KieboardPrefs.BG_FE -> KieboardPrefs.BG_FE
            else -> KieboardPrefs.BG_CUSTOM
        }
        outFile
    }.getOrNull()
}
