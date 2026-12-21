package com.novacam.ai

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import java.nio.ByteOrder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.Gravity
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.ByteBufferExtractor
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.imagesegmenter.ImageSegmenter
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer

class MainActivity : ComponentActivity() {
    private lateinit var previewView: PreviewView
    private lateinit var captureExecutor: ExecutorService
    private var imageCapture: ImageCapture? = null
    private var selectedLook = Look.NATURAL
    private lateinit var status: TextView
    private val permissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startCamera() else toast("يلزم السماح باستخدام الكاميرا لتشغيل التطبيق")
    }

    enum class Look { NATURAL, FILM, VIVID, PORTRAIT, NIGHT }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        captureExecutor = Executors.newSingleThreadExecutor()
        buildInterface()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera()
        } else permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    private fun buildInterface() {
        val root = FrameLayout(this).apply { setBackgroundColor(Color.rgb(8, 9, 11)) }
        previewView = PreviewView(this).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
        root.addView(previewView, FrameLayout.LayoutParams(-1, -1))

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(10))
            background = android.graphics.drawable.GradientDrawable().apply {
                colors = intArrayOf(0xCC08090B.toInt(), 0x0008090B)
                orientation = android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM
            }
        }
        val brand = TextView(this).apply {
            text = "N O V A   C A M   A I"
            textSize = 17f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            letterSpacing = 0.08f
        }
        val sub = TextView(this).apply {
            text = "OFFLINE COMPUTATIONAL CAMERA · BETA 0.3"
            textSize = 9f
            setTextColor(0xFFD9B46B.toInt())
            gravity = Gravity.CENTER
            setPadding(0, dp(5), 0, 0)
        }
        top.addView(brand)
        top.addView(sub)
        root.addView(top, FrameLayout.LayoutParams(-1, dp(78), Gravity.TOP))

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(16), dp(12), dp(16), dp(24))
            background = android.graphics.drawable.GradientDrawable().apply {
                colors = intArrayOf(0x0008090B, 0xEE08090B.toInt(), 0xFF08090B.toInt())
                orientation = android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM
            }
        }
        status = TextView(this).apply {
            text = "النمط: طبيعي  •  المعالجة محلية"
            textSize = 12f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(12))
        }
        bottom.addView(status)
        val looks = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        looks.addView(lookButton("طبيعي", Look.NATURAL), weightedParams())
        looks.addView(lookButton("سينمائي", Look.FILM), weightedParams())
        looks.addView(lookButton("حيوي", Look.VIVID), weightedParams())
        looks.addView(lookButton("Portrait AI", Look.PORTRAIT), weightedParams())
        looks.addView(lookButton("Night AI", Look.NIGHT), weightedParams())
        bottom.addView(looks)
        val shutter = Button(this).apply {
            text = "●   التقاط الصورة"
            textSize = 17f
            isAllCaps = false
            setTextColor(Color.BLACK)
            backgroundTintList = android.content.res.ColorStateList.valueOf(0xFFD9B46B.toInt())
            setOnClickListener { takePhoto() }
        }
        val shutterParams = LinearLayout.LayoutParams(-1, dp(58)).apply { topMargin = dp(14) }
        bottom.addView(shutter, shutterParams)
        val foot = TextView(this).apply {
            text = "Portrait AI محلي · تُحفظ النسخة المحسّنة في المعرض"
            textSize = 10f
            setTextColor(0xFFB8B8B8.toInt())
            gravity = Gravity.CENTER
            setPadding(0, dp(9), 0, 0)
        }
        bottom.addView(foot)
        root.addView(bottom, FrameLayout.LayoutParams(-1, dp(220), Gravity.BOTTOM))
        setContentView(root)
    }

    private fun lookButton(label: String, look: Look): Button = Button(this).apply {
        text = label
        textSize = 12f
        isAllCaps = false
        setTextColor(Color.WHITE)
        backgroundTintList = android.content.res.ColorStateList.valueOf(0x55333333)
        setOnClickListener {
            selectedLook = look
            status.text = when (look) { Look.PORTRAIT -> "Portrait AI · نموذج محلي"; Look.NIGHT -> "Night AI · نموذج محلي"; else -> "النمط: $label  •  المعالجة محلية" }
            toast("تم اختيار نمط $label")
        }
    }

    private fun weightedParams() = LinearLayout.LayoutParams(0, dp(44), 1f).apply { marginStart = dp(3); marginEnd = dp(3) }

    private fun startCamera() {
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            val provider = providerFuture.get()
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .setJpegQuality(96)
                .build()
            try {
                provider.unbindAll()
                provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture)
            } catch (e: Exception) { toast("تعذر تشغيل الكاميرا: ${e.localizedMessage}") }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun takePhoto() {
        val capture = imageCapture ?: run { toast("الكاميرا ما زالت تتهيأ"); return }
        val folder = File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "NovaCam").apply { mkdirs() }
        val name = "NOVA_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.jpg"
        val original = File(folder, name)
        status.text = "جارٍ التقاط الصورة ومعالجتها…"
        val options = ImageCapture.OutputFileOptions.Builder(original).build()
        capture.takePicture(options, captureExecutor, object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                try {
                    val bitmap = decodeForProcessing(original.absolutePath)
                        ?: throw IllegalStateException("تعذر قراءة الصورة")
                    val lookAtCapture = selectedLook
                    val enhanced = when (lookAtCapture) {
                        Look.PORTRAIT -> applyPortraitAi(bitmap)
                        Look.NIGHT -> applyNightAi(bitmap)
                        else -> enhance(bitmap, lookAtCapture)
                    }
                    val savedUri = saveToGallery(enhanced, name)
                    bitmap.recycle()
                    enhanced.recycle()
                    runOnUiThread {
                        status.text = when (lookAtCapture) {
                            Look.PORTRAIT -> "Portrait AI: اكتمل الفصل محلياً"
                            Look.NIGHT -> "Night AI: اكتمل تحسين الإضاءة محلياً"
                            else -> "تم حفظ الصورة · ${lookAtCapture.name}"
                        }
                        toast(if (savedUri != null) "تم حفظ الصورة المحسّنة في المعرض" else "تم حفظ الصورة داخل مجلد التطبيق")
                    }
                } catch (e: Exception) {
                    runOnUiThread { status.text = "تعذرت المعالجة"; toast("حدث خطأ: ${e.localizedMessage}") }
                }
            }
            override fun onError(exception: ImageCaptureException) {
                runOnUiThread { status.text = "فشل الالتقاط"; toast("تعذر التقاط الصورة") }
            }
        })
    }

    // Lightweight deterministic local image enhancement. This is not a generative AI model.
    private fun enhance(source: Bitmap, look: Look): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(source.width * source.height)
        source.getPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
        val saturation = when (look) { Look.NATURAL -> 1.04f; Look.FILM -> 0.91f; Look.VIVID -> 1.17f; Look.PORTRAIT -> 1.02f; Look.NIGHT -> 1.0f }
        val contrast = when (look) { Look.NATURAL -> 1.035f; Look.FILM -> 1.06f; Look.VIVID -> 1.08f; Look.PORTRAIT -> 1.02f; Look.NIGHT -> 1.0f }
        val warmth = when (look) { Look.NATURAL -> 1.0f; Look.FILM -> 1.035f; Look.VIVID -> 1.0f; Look.PORTRAIT -> 1.0f; Look.NIGHT -> 1.0f }
        for (i in pixels.indices) {
            val c = pixels[i]
            var r = Color.red(c).toFloat()
            var g = Color.green(c).toFloat()
            var b = Color.blue(c).toFloat()
            val luma = 0.213f * r + 0.715f * g + 0.072f * b
            r = luma + (r - luma) * saturation
            g = luma + (g - luma) * saturation
            b = luma + (b - luma) * saturation
            r = ((r - 128f) * contrast + 128f) * warmth
            g = (g - 128f) * contrast + 128f
            b = (b - 128f) * contrast + 128f / warmth
            pixels[i] = Color.argb(Color.alpha(c), r.toInt().coerceIn(0,255), g.toInt().coerceIn(0,255), b.toInt().coerceIn(0,255))
        }
        out.setPixels(pixels, 0, source.width, 0, 0, source.width, source.height)
        return out
    }

    // Decode at a safe working resolution to avoid exhausting the phone's RAM on 64MP JPEGs.
    private fun decodeForProcessing(path: String): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2048) sample *= 2
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeFile(path, options)
    }

    // Real local low-light enhancement using the bundled Zero-DCE Lite TFLite model.
    // Model I/O: [1, 512, 512, 3], RGB float32 in [0,1].
    private fun applyNightAi(source: Bitmap): Bitmap {
        val modelBytes = assets.open("zerodce_512.tflite").use { it.readBytes() }
        val modelBuffer = ByteBuffer.allocateDirect(modelBytes.size).order(ByteOrder.nativeOrder())
        modelBuffer.put(modelBytes)
        modelBuffer.rewind()
        val interpreter = Interpreter(modelBuffer, Interpreter.Options().setNumThreads(3))
        try {
            val inputBitmap = Bitmap.createScaledBitmap(source, 512, 512, true)
            val input = ByteBuffer.allocateDirect(1 * 512 * 512 * 3 * 4).order(ByteOrder.nativeOrder())
            for (y in 0 until 512) {
                for (x in 0 until 512) {
                    val c = inputBitmap.getPixel(x, y)
                    input.putFloat(Color.red(c) / 255f)
                    input.putFloat(Color.green(c) / 255f)
                    input.putFloat(Color.blue(c) / 255f)
                }
            }
            input.rewind()
            val output = ByteBuffer.allocateDirect(1 * 512 * 512 * 3 * 4).order(ByteOrder.nativeOrder())
            interpreter.run(input, output)
            output.rewind()
            val modelPixels = IntArray(512 * 512)
            for (i in modelPixels.indices) {
                val r = (output.float.coerceIn(0f, 1f) * 255f).toInt()
                val g = (output.float.coerceIn(0f, 1f) * 255f).toInt()
                val b = (output.float.coerceIn(0f, 1f) * 255f).toInt()
                modelPixels[i] = Color.rgb(r, g, b)
            }
            inputBitmap.recycle()
            val modelOutput = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
            modelOutput.setPixels(modelPixels, 0, 512, 0, 0, 512, 512)
            val finalBitmap = Bitmap.createScaledBitmap(modelOutput, source.width, source.height, true)
            if (finalBitmap !== modelOutput) modelOutput.recycle()
            return finalBitmap
        } finally {
            interpreter.close()
        }
    }

    // Real on-device ML: MediaPipe Selfie Segmenter predicts a person-confidence mask.
    // The model is bundled in assets, so inference itself never uses the network.
    private fun applyPortraitAi(source: Bitmap): Bitmap {
        val modelOptions = BaseOptions.builder()
            .setModelAssetPath("selfie_segmenter.tflite")
            .setDelegate(Delegate.CPU)
            .build()
        val segmenterOptions = ImageSegmenter.ImageSegmenterOptions.builder()
            .setBaseOptions(modelOptions)
            .setRunningMode(RunningMode.IMAGE)
            .setOutputCategoryMask(false)
            .setOutputConfidenceMasks(true)
            .build()

        val segmenter = ImageSegmenter.createFromOptions(this, segmenterOptions)
        try {
            val input = BitmapImageBuilder(source).build()
            val result = segmenter.segment(input)
            val masksOptional = result.confidenceMasks()
            if (!masksOptional.isPresent) throw IllegalStateException("لم يرجع نموذج Portrait قناعاً للصورة")
            val maskImage = masksOptional.get()[0]
            val maskBuffer = ByteBufferExtractor.extract(maskImage)
                .order(ByteOrder.nativeOrder()).asFloatBuffer()
            val maskWidth = maskImage.width
            val maskHeight = maskImage.height
            val maskValues = FloatArray(maskWidth * maskHeight)
            maskBuffer.rewind()
            maskBuffer.get(maskValues, 0, minOf(maskValues.size, maskBuffer.remaining()))

            // A low-resolution background copy creates a lightweight optical-style blur.
            val blurW = maxOf(1, source.width / 14)
            val blurH = maxOf(1, source.height / 14)
            val tiny = Bitmap.createScaledBitmap(source, blurW, blurH, true)
            val blurred = Bitmap.createScaledBitmap(tiny, source.width, source.height, true)
            if (tiny !== blurred) tiny.recycle()

            val w = source.width
            val h = source.height
            val srcPixels = IntArray(w * h)
            val bgPixels = IntArray(w * h)
            source.getPixels(srcPixels, 0, w, 0, 0, w, h)
            blurred.getPixels(bgPixels, 0, w, 0, 0, w, h)
            val outPixels = IntArray(w * h)

            for (y in 0 until h) {
                val my = (y * maskHeight / h).coerceIn(0, maskHeight - 1)
                for (x in 0 until w) {
                    val mx = (x * maskWidth / w).coerceIn(0, maskWidth - 1)
                    val confidence = maskValues[my * maskWidth + mx].coerceIn(0f, 1f)
                    // Smooth the transition to reduce hard cut-out edges.
                    val alpha = ((confidence - 0.28f) / 0.52f).coerceIn(0f, 1f)
                    val idx = y * w + x
                    val fg = srcPixels[idx]
                    val bg = bgPixels[idx]
                    val inv = 1f - alpha
                    val r = (Color.red(fg) * alpha + Color.red(bg) * inv).toInt()
                    val g = (Color.green(fg) * alpha + Color.green(bg) * inv).toInt()
                    val b = (Color.blue(fg) * alpha + Color.blue(bg) * inv).toInt()
                    outPixels[idx] = Color.rgb(r, g, b)
                }
            }
            val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            output.setPixels(outPixels, 0, w, 0, 0, w, h)
            blurred.recycle()
            return output
        } finally {
            segmenter.close()
        }
    }

    private fun saveToGallery(bitmap: Bitmap, fileName: String): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "Edited_$fileName")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/NovaCamAI")
        }
        val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        if (uri != null) {
            contentResolver.openOutputStream(uri)?.use { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 96, stream)) throw IllegalStateException("فشل حفظ JPEG")
            } ?: throw IllegalStateException("تعذر فتح ملف الصورة")
        }
        return uri
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    override fun onDestroy() {
        super.onDestroy()
        if (::captureExecutor.isInitialized) captureExecutor.shutdown()
    }
}
