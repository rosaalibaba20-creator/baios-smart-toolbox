package ir.baios.toolbox.storefront

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.tinyasr.TinyAsrRecognizer
import ir.baios.toolbox.tinyasr.TinyAsrStore
import ir.baios.toolbox.ui.AuroraPalette
import java.io.File
import java.io.FileOutputStream

private val SfBg = AuroraPalette.Ink
private val SfCard = AuroraPalette.ReadingPanel
private val SfDeep = AuroraPalette.Inset
private val SfAccent = AuroraPalette.Lime
private val SfText = AuroraPalette.Text
private val SfMuted = Color(0xFFB7C5D3)
private val SfWarn = Color(0xFFFFD180)
private val SfDanger = Color(0xFFFFB4B4)

private enum class StorefrontTab(val titleFa: String) {
    CENTER("مرکز ویترین"),
    ADD("افزودن محصول"),
    REVIEW("بررسی و تأیید"),
    PREVIEW("پیش‌نمایش مشتری"),
    MANAGE("مدیریت محصولات")
}

/**
 * Q28 Phase 1 — «ویترین‌ساز هوشمند بایوس».
 * 100% local on phone, business-room storage strictly separated from personal data.
 * Uses existing TinyASR when installed, falling back to Android SpeechRecognizer.
 * Photos and voice stay on device; zero backend, server upload, or paid API.
 */
class SmartStorefrontActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                SmartStorefrontScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

private fun savePhotoLocally(context: Context, bitmap: Bitmap): String? {
    return runCatching {
        val dir = LocalStorefrontStore.photoDirectory(context)
        val file = File(dir, "prod_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
        }
        file.absolutePath
    }.getOrNull()
}

private fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        }
    }.getOrNull()
}

private fun analyzeBitmapColor(bitmap: Bitmap): PhotoAnalysisResult {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) {
        return PhotoAnalysisResult(0, 0, null, "ابعاد عکس قابل خواندن نبود.")
    }
    // Sample central 50% grid (actual product region) — no fake progress or invented specs.
    val startX = (w * 0.25f).toInt()
    val endX = (w * 0.75f).toInt().coerceAtLeast(startX + 1)
    val startY = (h * 0.25f).toInt()
    val endY = (h * 0.75f).toInt().coerceAtLeast(startY + 1)
    val stepX = ((endX - startX) / 10).coerceAtLeast(1)
    val stepY = ((endY - startY) / 10).coerceAtLeast(1)

    var sumR = 0L
    var sumG = 0L
    var sumB = 0L
    var count = 0L
    var y = startY
    while (y < endY) {
        var x = startX
        while (x < endX) {
            val px = bitmap.getPixel(x, y)
            sumR += android.graphics.Color.red(px)
            sumG += android.graphics.Color.green(px)
            sumB += android.graphics.Color.blue(px)
            count++
            x += stepX
        }
        y += stepY
    }
    val detectedColor = if (count > 0L) {
        SmartStorefrontParser.classifyColorFromRgb(
            (sumR / count).toInt(),
            (sumG / count).toInt(),
            (sumB / count).toInt()
        )
    } else null

    val colorPart = if (detectedColor != null) "رنگ غالب تقریبی از مرکز عکس: $detectedColor" else "رنگ مشخص نبود"
    return PhotoAnalysisResult(
        width = w,
        height = h,
        detectedColor = detectedColor,
        summaryFa = "عکس محلی (${SmartStorefrontParser.toPersianDigits(w.toString())}×${SmartStorefrontParser.toPersianDigits(h.toString())})؛ $colorPart."
    )
}

@Composable
private fun SmartStorefrontScreen(
    context: Context,
    onBack: () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        var products by remember { mutableStateOf(LocalStorefrontStore.loadAll(context)) }
        var tab by remember { mutableStateOf(StorefrontTab.CENTER) }
        var entryMode by remember { mutableStateOf(StorefrontEntryMode.PHOTO_AND_SPEECH) }

        // Active capture state
        var speechInput by remember { mutableStateOf("") }
        var multiInput by remember { mutableStateOf("") }
        var photoPath by remember { mutableStateOf<String?>(null) }
        var photoAnalysis by remember { mutableStateOf<PhotoAnalysisResult?>(null) }
        var processingMessage by remember { mutableStateOf<String?>(null) }

        // Voice engine state (TinyASR first, Android SpeechRecognizer fallback)
        var listening by remember { mutableStateOf(false) }
        var voiceEngineLabel by remember {
            val ready = TinyAsrStore(context).isReady()
            mutableStateOf(if (ready) "موتور گفتار: TinyASR محلی" else "موتور گفتار: تشخیص صدای گوشی (جایگزین TinyASR)")
        }
        var tinyAsrRef by remember { mutableStateOf<TinyAsrRecognizer?>(null) }
        var androidSrRef by remember { mutableStateOf<SpeechRecognizer?>(null) }

        // Review state
        var activeProduct by remember { mutableStateOf<StorefrontProduct?>(null) }
        var feedback by remember { mutableStateOf<String?>(null) }

        // Manage / Preview filters
        var manageQuery by remember { mutableStateOf("") }
        var manageStatusFilter by remember { mutableStateOf<StorefrontStatus?>(null) }
        var previewQuery by remember { mutableStateOf("") }

        val stopListening: () -> Unit = {
            listening = false
            tinyAsrRef?.stop()
            androidSrRef?.stopListening()
        }

        DisposableEffect(Unit) {
            onDispose {
                tinyAsrRef?.destroy()
                androidSrRef?.destroy()
            }
        }

        val startAndroidFallback: () -> Unit = {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                listening = false
                feedback = "تشخیص صدای گوشی در دسترس نیست؛ می‌توانید متن محصول را مستقیم بنویسید."
            } else {
                androidSrRef?.destroy()
                val sr = SpeechRecognizer.createSpeechRecognizer(context)
                androidSrRef = sr
                voiceEngineLabel = "موتور گفتار: تشخیص صدای گوشی (جایگزین TinyASR)"
                sr.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) { listening = true }
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() { listening = false }
                    override fun onError(error: Int) {
                        listening = false
                        feedback = "گفتار دریافت نشد؛ دوباره امتحان کنید یا متن را دستی بنویسید."
                    }
                    override fun onResults(results: Bundle?) {
                        listening = false
                        val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()?.trim().orEmpty()
                        if (heard.isNotEmpty()) {
                            if (entryMode == StorefrontEntryMode.MULTI) {
                                multiInput = if (multiInput.isBlank()) heard else "$multiInput\n$heard"
                            } else {
                                speechInput = if (speechInput.isBlank()) heard else "$speechInput $heard"
                            }
                            feedback = "متن گفتار محلی دریافت شد."
                        }
                    }
                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
                }
                sr.startListening(intent)
            }
        }

        val startVoiceCapture: () -> Unit = {
            val tinyStore = TinyAsrStore(context)
            if (tinyStore.isReady()) {
                voiceEngineLabel = "موتور گفتار: TinyASR محلی"
                listening = true
                tinyAsrRef?.destroy()
                val rec = TinyAsrRecognizer(
                    context = context,
                    store = tinyStore,
                    onPartial = { },
                    onFinal = { text ->
                        listening = false
                        if (text.isNotBlank()) {
                            if (entryMode == StorefrontEntryMode.MULTI) {
                                multiInput = if (multiInput.isBlank()) text else "$multiInput\n$text"
                            } else {
                                speechInput = if (speechInput.isBlank()) text else "$speechInput $text"
                            }
                            feedback = "متن با TinyASR محلی روی گوشی تبدیل شد."
                        }
                    },
                    onError = {
                        listening = false
                        startAndroidFallback()
                    }
                )
                tinyAsrRef = rec
                rec.start()
            } else {
                startAndroidFallback()
            }
        }

        val micPermLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) startVoiceCapture()
            else feedback = "اجازه میکروفون داده نشد؛ می‌توانید متن محصول را دستی وارد کنید."
        }

        val onMicTap = {
            if (listening) {
                stopListening()
            } else {
                val hasPerm = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPerm) startVoiceCapture()
                else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }

        val cameraLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.TakePicturePreview()
        ) { bmp ->
            if (bmp != null) {
                val saved = savePhotoLocally(context, bmp)
                val analysis = analyzeBitmapColor(bmp)
                photoPath = saved
                photoAnalysis = analysis
                feedback = "عکس روی گوشی ذخیره و تحلیل اولیه انجام شد (بدون ارسال به سرور)."
            }
        }

        val pickerLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                val bmp = decodeBitmapFromUri(context, uri)
                if (bmp != null) {
                    photoPath = savePhotoLocally(context, bmp)
                    photoAnalysis = analyzeBitmapColor(bmp)
                    feedback = "تصویر انتخاب‌شده روی گوشی ذخیره و تحلیل اولیه شد."
                } else {
                    feedback = "خواندن تصویر ممکن نبود."
                }
            }
        }

        val summary = remember(products) { SmartStorefrontOps.summarize(products) }

        Surface(modifier = Modifier.fillMaxSize(), color = Color.Transparent) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "ویترین‌ساز هوشمند بایوس",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = SfAccent
                        )
                        Text(
                            "بخشی موجود • نمایشی و محلی روی گوشی (اتاق کسب‌وکار)",
                            fontSize = 12.sp,
                            color = SfMuted
                        )
                    }
                    TextButton(onClick = onBack) {
                        Text("بازگشت", color = SfAccent, fontSize = 15.sp)
                    }
                }

                // Honest local-only banner
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SfAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, SfAccent.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "نمایشی و فقط روی گوشی: فروشنده عکس می‌گیرد و صحبت می‌کند؛ بایوس پیش‌نویس آماده می‌کند؛ فروشنده تأیید می‌کند. هیچ عکس، صدا یا داده‌ای به سرور ارسال نمی‌شود.",
                        color = SfAccent,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                // Tab bar
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(StorefrontTab.entries) { item ->
                        if (item == StorefrontTab.REVIEW && activeProduct == null) return@items
                        FilterChip(
                            selected = tab == item,
                            onClick = { tab = item },
                            label = { Text(item.titleFa, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SfAccent,
                                selectedLabelColor = SfBg,
                                containerColor = SfCard,
                                labelColor = SfText
                            )
                        )
                    }
                }

                feedback?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SfDeep,
                        border = BorderStroke(1.dp, SfAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(msg, color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                            TextButton(onClick = { feedback = null }) {
                                Text("بستن", color = SfAccent, fontSize = 11.sp)
                            }
                        }
                    }
                }

                when (tab) {
                    StorefrontTab.CENTER -> CenterView(
                        summary = summary,
                        onAddProduct = {
                            processingMessage = null
                            tab = StorefrontTab.ADD
                        },
                        onOpenManage = { tab = StorefrontTab.MANAGE },
                        onOpenPreview = { tab = StorefrontTab.PREVIEW },
                        recentProducts = products.take(3),
                        onOpenProduct = { p ->
                            activeProduct = p
                            tab = StorefrontTab.REVIEW
                        }
                    )

                    StorefrontTab.ADD -> AddProductView(
                        entryMode = entryMode,
                        onEntryModeChange = { entryMode = it },
                        speechInput = speechInput,
                        onSpeechChange = { speechInput = it },
                        multiInput = multiInput,
                        onMultiChange = { multiInput = it },
                        photoPath = photoPath,
                        photoAnalysis = photoAnalysis,
                        listening = listening,
                        voiceEngineLabel = voiceEngineLabel,
                        processingMessage = processingMessage,
                        onMicTap = onMicTap,
                        onTakePhoto = { cameraLauncher.launch(null) },
                        onPickPhoto = {
                            pickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onClearPhoto = {
                            photoPath = null
                            photoAnalysis = null
                        },
                        onProcess = {
                            // Real local processing — NO fake progress percentages or timers.
                            if (entryMode == StorefrontEntryMode.MULTI) {
                                val lines = SmartStorefrontParser.splitMultiProductInput(multiInput)
                                if (lines.isEmpty()) {
                                    processingMessage = "حداقل یک خط محصول بنویسید یا با صدا ثبت کنید."
                                } else {
                                    val createdList = mutableListOf<StorefrontProduct>()
                                    var snapshot = products
                                    lines.forEach { line ->
                                        val draft = SmartStorefrontParser.buildDraft(
                                            id = LocalStorefrontStore.nextId(context),
                                            rawSpeech = line,
                                            photoAnalysis = null,
                                            photoPath = null,
                                            entryMode = StorefrontEntryMode.MULTI,
                                            existingProducts = snapshot
                                        )
                                        createdList += draft
                                        snapshot = listOf(draft) + snapshot
                                    }
                                    LocalStorefrontStore.saveAll(context, snapshot)
                                    products = snapshot
                                    multiInput = ""
                                    activeProduct = createdList.first()
                                    processingMessage = null
                                    feedback = "${SmartStorefrontParser.toPersianDigits(createdList.size.toString())} پیش‌نویس واقعی ساخته و روی گوشی ذخیره شد."
                                    tab = StorefrontTab.REVIEW
                                }
                            } else {
                                val needsPhoto = entryMode == StorefrontEntryMode.PHOTO || entryMode == StorefrontEntryMode.PHOTO_AND_SPEECH
                                val needsSpeech = entryMode == StorefrontEntryMode.SPEECH || entryMode == StorefrontEntryMode.PHOTO_AND_SPEECH
                                if (needsPhoto && photoPath == null && entryMode == StorefrontEntryMode.PHOTO) {
                                    processingMessage = "ابتدا یک عکس بگیرید یا از گالری انتخاب کنید."
                                } else if (needsSpeech && speechInput.isBlank() && photoPath == null) {
                                    processingMessage = "گفتار یا متن محصول را وارد کنید تا پیش‌نویس ساخته شود."
                                } else {
                                    val draft = SmartStorefrontParser.buildDraft(
                                        id = LocalStorefrontStore.nextId(context),
                                        rawSpeech = if (entryMode == StorefrontEntryMode.PHOTO) "" else speechInput,
                                        photoAnalysis = if (needsPhoto) photoAnalysis else null,
                                        photoPath = if (needsPhoto) photoPath else null,
                                        entryMode = entryMode,
                                        existingProducts = products
                                    )
                                    products = LocalStorefrontStore.upsert(context, draft)
                                    activeProduct = draft
                                    speechInput = ""
                                    photoPath = null
                                    photoAnalysis = null
                                    processingMessage = null
                                    feedback = "پیش‌نویس محلی آماده شد؛ لطفاً فیلدهای مشخص‌شده را بررسی و تأیید کنید."
                                    tab = StorefrontTab.REVIEW
                                }
                            }
                        }
                    )

                    StorefrontTab.REVIEW -> {
                        val current = activeProduct
                        if (current == null) {
                            Text("محصولی برای بررسی انتخاب نشده است.", color = SfMuted)
                        } else {
                            ReviewProductView(
                                product = current,
                                onSaveDraft = { updated ->
                                    products = LocalStorefrontStore.upsert(context, updated)
                                    activeProduct = updated
                                    feedback = "پیش‌نویس روی گوشی ذخیره شد."
                                },
                                onApprove = { updated ->
                                    val approved = SmartStorefrontOps.approveForLater(updated)
                                    products = LocalStorefrontStore.upsert(context, approved)
                                    activeProduct = approved
                                    feedback = "محصول تأیید شد و آماده انتشار است."
                                },
                                onPublish = { updated, confirmed ->
                                    val outcome = SmartStorefrontOps.publish(updated, confirmed)
                                    products = LocalStorefrontStore.upsert(context, outcome.product)
                                    activeProduct = outcome.product
                                    feedback = outcome.messageFa
                                },
                                onArchive = { updated ->
                                    val archived = SmartStorefrontOps.archive(updated)
                                    products = LocalStorefrontStore.upsert(context, archived)
                                    activeProduct = archived
                                    feedback = "محصول به بایگانی منتقل شد."
                                },
                                onBackToManage = { tab = StorefrontTab.MANAGE }
                            )
                        }
                    }

                    StorefrontTab.PREVIEW -> CustomerPreviewView(
                        products = remember(products, previewQuery) {
                            SmartStorefrontOps.filterProducts(
                                products = products,
                                query = previewQuery,
                                publishedOnly = true
                            )
                        },
                        query = previewQuery,
                        onQueryChange = { previewQuery = it }
                    )

                    StorefrontTab.MANAGE -> ManageProductsView(
                        products = remember(products, manageQuery, manageStatusFilter) {
                            SmartStorefrontOps.filterProducts(
                                products = products,
                                query = manageQuery,
                                statusFilter = manageStatusFilter
                            )
                        },
                        query = manageQuery,
                        onQueryChange = { manageQuery = it },
                        statusFilter = manageStatusFilter,
                        onStatusFilterChange = { manageStatusFilter = it },
                        onOpenProduct = { p ->
                            activeProduct = p
                            tab = StorefrontTab.REVIEW
                        },
                        onQuickArchive = { p ->
                            val archived = SmartStorefrontOps.archive(p)
                            products = LocalStorefrontStore.upsert(context, archived)
                            feedback = "محصول بایگانی شد."
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CenterView(
    summary: StorefrontSummary,
    onAddProduct: () -> Unit,
    onOpenManage: () -> Unit,
    onOpenPreview: () -> Unit,
    recentProducts: List<StorefrontProduct>,
    onOpenProduct: (StorefrontProduct) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = onAddProduct,
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SfAccent)
        ) {
            Text(
                "+ افزودن محصول جدید (عکس / گفتار فارسی)",
                color = SfBg,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("کل محصولات", summary.total, Modifier.weight(1f))
            StatCard("منتشرشده", summary.published, Modifier.weight(1f))
            StatCard("پیش‌نویس", summary.drafts, Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("نیازمند تکمیل", summary.needsCompletion, Modifier.weight(1f), warn = summary.needsCompletion > 0)
            StatCard("ناموجود", summary.outOfStock, Modifier.weight(1f), warn = summary.outOfStock > 0)
            StatCard("بایگانی", summary.archived, Modifier.weight(1f))
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onOpenManage,
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, SfAccent)
            ) {
                Text("مدیریت محصولات", color = SfAccent, fontSize = 13.sp)
            }
            OutlinedButton(
                onClick = onOpenPreview,
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, SfAccent)
            ) {
                Text("پیش‌نمایش مشتری", color = SfAccent, fontSize = 13.sp)
            }
        }

        if (recentProducts.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = SfCard),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "هنوز محصولی ثبت نشده است. با دکمه «افزودن محصول» از عکس، گفتار فارسی یا ثبت چند محصول شروع کنید.",
                    color = SfMuted,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            Text("آخرین پیش‌نویس‌ها و محصولات", color = SfAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            recentProducts.forEach { p ->
                ProductSummaryCard(product = p, onClick = { onOpenProduct(p) })
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: Int, modifier: Modifier = Modifier, warn: Boolean = false) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SfCard),
        border = if (warn) BorderStroke(1.dp, SfWarn.copy(alpha = 0.6f)) else null
    ) {
        Column(
            Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                SmartStorefrontParser.toPersianDigits(value.toString()),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = if (warn) SfWarn else SfAccent
            )
            Text(label, fontSize = 11.sp, color = SfMuted)
        }
    }
}

@Composable
private fun AddProductView(
    entryMode: StorefrontEntryMode,
    onEntryModeChange: (StorefrontEntryMode) -> Unit,
    speechInput: String,
    onSpeechChange: (String) -> Unit,
    multiInput: String,
    onMultiChange: (String) -> Unit,
    photoPath: String?,
    photoAnalysis: PhotoAnalysisResult?,
    listening: Boolean,
    voiceEngineLabel: String,
    processingMessage: String?,
    onMicTap: () -> Unit,
    onTakePhoto: () -> Unit,
    onPickPhoto: () -> Unit,
    onClearPhoto: () -> Unit,
    onProcess: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("مسیر ثبت محصول را انتخاب کنید:", color = SfText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StorefrontEntryMode.entries) { mode ->
                FilterChip(
                    selected = entryMode == mode,
                    onClick = { onEntryModeChange(mode) },
                    label = { Text(mode.titleFa, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SfAccent,
                        selectedLabelColor = SfBg,
                        containerColor = SfCard,
                        labelColor = SfText
                    )
                )
            }
        }

        if (entryMode == StorefrontEntryMode.PHOTO || entryMode == StorefrontEntryMode.PHOTO_AND_SPEECH) {
            Card(
                colors = CardDefaults.cardColors(containerColor = SfCard),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("عکس محصول (فقط روی گوشی)", color = SfAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onTakePhoto,
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, SfAccent)
                        ) {
                            Text("عکس گرفتن", color = SfAccent, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = onPickPhoto,
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, SfAccent)
                        ) {
                            Text("انتخاب از گالری", color = SfAccent, fontSize = 12.sp)
                        }
                    }
                    if (photoPath != null) {
                        LocalPhotoPreview(photoPath, Modifier.fillMaxWidth().height(150.dp))
                        photoAnalysis?.let {
                            Text(it.summaryFa, color = SfMuted, fontSize = 11.sp)
                        }
                        TextButton(onClick = onClearPhoto) {
                            Text("حذف عکس انتخاب‌شده", color = SfDanger, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        if (entryMode == StorefrontEntryMode.SPEECH || entryMode == StorefrontEntryMode.PHOTO_AND_SPEECH) {
            Card(
                colors = CardDefaults.cardColors(containerColor = SfCard),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(voiceEngineLabel, color = SfMuted, fontSize = 11.sp)
                    Button(
                        onClick = onMicTap,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = if (listening) SfWarn else SfDeep)
                    ) {
                        Text(
                            if (listening) "در حال شنیدن... (برای توقف بزنید)" else "شروع گفتار فارسی",
                            color = if (listening) SfBg else SfAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedTextField(
                        value = speechInput,
                        onValueChange = onSpeechChange,
                        label = { Text("متن گفتار (نمونه: کفش مردانه مشکی، سایز ۴۱ تا ۴۴، یک میلیون و دویست هزار تومان، سه جفت موجوده)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                }
            }
        }

        if (entryMode == StorefrontEntryMode.MULTI) {
            Card(
                colors = CardDefaults.cardColors(containerColor = SfCard),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ثبت چند محصول (هر محصول در یک خط)", color = SfAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(voiceEngineLabel, color = SfMuted, fontSize = 11.sp)
                    OutlinedButton(
                        onClick = onMicTap,
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, SfAccent)
                    ) {
                        Text(if (listening) "توقف ضبط" else "افزودن یک خط با صدا", color = SfAccent)
                    }
                    OutlinedTextField(
                        value = multiInput,
                        onValueChange = onMultiChange,
                        label = { Text("هر خط یک محصول جداگانه...") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 4
                    )
                }
            }
        }

        processingMessage?.let {
            Text(it, color = SfWarn, fontSize = 12.sp)
        }

        Button(
            onClick = onProcess,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SfAccent)
        ) {
            Text("پردازش واقعی و ساخت پیش‌نویس", color = SfBg, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ReviewProductView(
    product: StorefrontProduct,
    onSaveDraft: (StorefrontProduct) -> Unit,
    onApprove: (StorefrontProduct) -> Unit,
    onPublish: (StorefrontProduct, Boolean) -> Unit,
    onArchive: (StorefrontProduct) -> Unit,
    onBackToManage: () -> Unit
) {
    var name by remember(product.id) { mutableStateOf(product.name) }
    var brand by remember(product.id) { mutableStateOf(product.brand) }
    var category by remember(product.id) { mutableStateOf(product.category) }
    var color by remember(product.id) { mutableStateOf(product.color) }
    var size by remember(product.id) { mutableStateOf(product.size) }
    var priceText by remember(product.id) { mutableStateOf(product.priceToman?.toString() ?: "") }
    var stockText by remember(product.id) { mutableStateOf(product.stock?.toString() ?: "") }
    var description by remember(product.id) { mutableStateOf(product.description) }
    var tagsText by remember(product.id) { mutableStateOf(product.tags.joinToString("، ")) }
    var sources by remember(product.id) { mutableStateOf(product.fieldSources) }
    var uncertain by remember(product.id) { mutableStateOf(product.uncertainFields) }
    var conflicts by remember(product.id) { mutableStateOf(product.conflicts) }
    var touchConfirmed by remember(product.id) { mutableStateOf(product.sellerApproved) }

    val buildEdited: () -> StorefrontProduct = {
        val parsedPrice = SmartStorefrontParser.toAsciiDigits(priceText).replace(",", "").trim().toLongOrNull()
        val parsedStock = SmartStorefrontParser.toAsciiDigits(stockText).trim().toIntOrNull()
        val parsedTags = tagsText.split('،', ',').map { it.trim() }.filter { it.isNotEmpty() }
        product.copy(
            name = name.trim(),
            brand = brand.trim(),
            category = category.trim(),
            color = color.trim(),
            size = size.trim(),
            priceToman = parsedPrice,
            stock = parsedStock,
            description = description.trim(),
            tags = parsedTags,
            fieldSources = sources,
            uncertainFields = uncertain,
            conflicts = conflicts,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    val markSellerEdited: (String) -> Unit = { key ->
        sources = sources.toMutableMap().apply { this[key] = FieldSource.SELLER_INPUT }
        uncertain = uncertain - key
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                "وضعیت: ${product.status.titleFa} • $STOREFRONT_DEMO_LABEL",
                color = SfAccent,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            TextButton(onClick = onBackToManage) {
                Text("فهرست محصولات", color = SfMuted, fontSize = 12.sp)
            }
        }

        if (product.photoPath != null) {
            LocalPhotoPreview(product.photoPath, Modifier.fillMaxWidth().height(160.dp))
        }

        product.duplicateWarningFa?.let { warn ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SfWarn.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, SfWarn),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("هشدار تکراری احتمالی: $warn", color = SfWarn, fontSize = 12.sp, modifier = Modifier.padding(10.dp))
            }
        }

        conflicts.filter { !it.resolved }.forEach { conflict ->
            Card(
                colors = CardDefaults.cardColors(containerColor = SfDanger.copy(alpha = 0.12f)),
                border = BorderStroke(1.dp, SfDanger),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "تناقض عکس و گفتار در «${conflict.fieldLabelFa}»",
                        color = SfDanger,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Text("عکس می‌گوید: ${conflict.photoValue} | گفتار می‌گوید: ${conflict.speechValue}", color = SfText, fontSize = 12.sp)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val resolved = SmartStorefrontOps.resolveConflict(
                                    buildEdited(), conflict.fieldKey, conflict.photoValue, FieldSource.PHOTO
                                )
                                color = resolved.color
                                sources = resolved.fieldSources
                                uncertain = resolved.uncertainFields
                                conflicts = resolved.conflicts
                                onSaveDraft(resolved)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("انتخاب عکس (${conflict.photoValue})", color = SfText, fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                val resolved = SmartStorefrontOps.resolveConflict(
                                    buildEdited(), conflict.fieldKey, conflict.speechValue, FieldSource.SPEECH
                                )
                                color = resolved.color
                                sources = resolved.fieldSources
                                uncertain = resolved.uncertainFields
                                conflicts = resolved.conflicts
                                onSaveDraft(resolved)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("انتخاب گفتار (${conflict.speechValue})", color = SfText, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        FieldEditorCard(
            label = "نام محصول",
            value = name,
            onValueChange = { name = it; markSellerEdited(StorefrontField.NAME) },
            source = sources[StorefrontField.NAME],
            isUncertain = StorefrontField.NAME in uncertain || name.isBlank()
        )
        FieldEditorCard(
            label = "برند",
            value = brand,
            onValueChange = { brand = it; markSellerEdited(StorefrontField.BRAND) },
            source = sources[StorefrontField.BRAND],
            isUncertain = StorefrontField.BRAND in uncertain || brand.isBlank()
        )
        FieldEditorCard(
            label = "دسته‌بندی",
            value = category,
            onValueChange = { category = it; markSellerEdited(StorefrontField.CATEGORY) },
            source = sources[StorefrontField.CATEGORY],
            isUncertain = StorefrontField.CATEGORY in uncertain || category.isBlank()
        )
        FieldEditorCard(
            label = "رنگ",
            value = color,
            onValueChange = { color = it; markSellerEdited(StorefrontField.COLOR) },
            source = sources[StorefrontField.COLOR],
            isUncertain = StorefrontField.COLOR in uncertain || color.isBlank()
        )
        FieldEditorCard(
            label = "اندازه / سایز",
            value = size,
            onValueChange = { size = it; markSellerEdited(StorefrontField.SIZE) },
            source = sources[StorefrontField.SIZE],
            isUncertain = StorefrontField.SIZE in uncertain || size.isBlank()
        )
        FieldEditorCard(
            label = "قیمت (تومان)",
            value = priceText,
            onValueChange = { priceText = it; markSellerEdited(StorefrontField.PRICE) },
            source = sources[StorefrontField.PRICE],
            isUncertain = StorefrontField.PRICE in uncertain || priceText.isBlank(),
            numeric = true
        )
        FieldEditorCard(
            label = "موجودی (عدد/جفت)",
            value = stockText,
            onValueChange = { stockText = it; markSellerEdited(StorefrontField.STOCK) },
            source = sources[StorefrontField.STOCK],
            isUncertain = StorefrontField.STOCK in uncertain || stockText.isBlank(),
            numeric = true
        )
        FieldEditorCard(
            label = "توضیح",
            value = description,
            onValueChange = { description = it; markSellerEdited(StorefrontField.DESCRIPTION) },
            source = sources[StorefrontField.DESCRIPTION],
            isUncertain = StorefrontField.DESCRIPTION in uncertain || description.isBlank(),
            multiline = true
        )
        FieldEditorCard(
            label = "برچسب‌ها (با کاما فارسی جدا کنید)",
            value = tagsText,
            onValueChange = { tagsText = it; markSellerEdited(StorefrontField.TAGS) },
            source = sources[StorefrontField.TAGS],
            isUncertain = StorefrontField.TAGS in uncertain || tagsText.isBlank()
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = SfCard),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = touchConfirmed,
                    onCheckedChange = { touchConfirmed = it },
                    colors = CheckboxDefaults.colors(checkedColor = SfAccent, checkmarkColor = SfBg)
                )
                Text(
                    "تأیید لمسی فروشنده: نام، قیمت و موجودی این محصول را بررسی و تأیید می‌کنم.",
                    color = SfText,
                    fontSize = 12.sp
                )
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onSaveDraft(buildEdited()) },
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, SfAccent)
            ) {
                Text("ذخیره پیش‌نویس", color = SfAccent, fontSize = 12.sp)
            }
            OutlinedButton(
                onClick = { onApprove(buildEdited()) },
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, SfMuted)
            ) {
                Text("علامت تأییدشده", color = SfText, fontSize = 12.sp)
            }
        }

        Button(
            onClick = { onPublish(buildEdited(), touchConfirmed) },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SfAccent)
        ) {
            Text("انتشار در ویترین نمایشی محلی", color = SfBg, fontWeight = FontWeight.Bold)
        }

        if (product.status != StorefrontStatus.ARCHIVED) {
            TextButton(onClick = { onArchive(buildEdited()) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("بایگانی این محصول", color = SfDanger, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun FieldEditorCard(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    source: FieldSource?,
    isUncertain: Boolean,
    numeric: Boolean = false,
    multiline: Boolean = false
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SfCard),
        border = if (isUncertain) BorderStroke(1.dp, SfWarn.copy(alpha = 0.7f)) else null,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(label, color = SfText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    source?.let {
                        SourceBadge("منبع: ${it.titleFa}", SfAccent)
                    }
                    if (isUncertain) {
                        SourceBadge(STOREFRONT_NEEDS_CONFIRM_LABEL, SfWarn)
                    }
                }
            }
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = !multiline,
                minLines = if (multiline) 2 else 1,
                keyboardOptions = if (numeric) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default
            )
        }
    }
}

@Composable
private fun SourceBadge(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            text,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun CustomerPreviewView(
    products: List<StorefrontProduct>,
    query: String,
    onQueryChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "پیش‌نمایش ویترین از دید مشتری ($STOREFRONT_DEMO_LABEL)",
            color = SfAccent,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            label = { Text("جست‌وجو در محصولات منتشرشده") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        if (products.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = SfCard),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "هنوز هیچ محصول منتشرشده‌ای در ویترین نمایشی وجود ندارد. فقط محصولاتی که با تأیید لمسی فروشنده منتشر شده‌اند اینجا نمایش داده می‌شوند.",
                    color = SfMuted,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            products.forEach { p ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = SfCard),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (p.photoPath != null) {
                            LocalPhotoPreview(p.photoPath, Modifier.fillMaxWidth().height(150.dp))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(p.name, color = SfText, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                            SourceBadge(STOREFRONT_DEMO_LABEL, SfAccent)
                        }
                        val priceText = p.priceToman?.let { SmartStorefrontParser.formatToman(it) } ?: "قیمت نامشخص"
                        Text(priceText, color = SfAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        val meta = buildList {
                            if (p.category.isNotBlank()) add(p.category)
                            if (p.color.isNotBlank()) add("رنگ: ${p.color}")
                            if (p.size.isNotBlank()) add("سایز: ${p.size}")
                            p.stock?.let { add(if (it == 0) "ناموجود" else "موجودی: ${SmartStorefrontParser.toPersianDigits(it.toString())}") }
                        }.joinToString(" • ")
                        if (meta.isNotBlank()) Text(meta, color = SfMuted, fontSize = 12.sp)
                        if (p.description.isNotBlank()) Text(p.description, color = SfText, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ManageProductsView(
    products: List<StorefrontProduct>,
    query: String,
    onQueryChange: (String) -> Unit,
    statusFilter: StorefrontStatus?,
    onStatusFilterChange: (StorefrontStatus?) -> Unit,
    onOpenProduct: (StorefrontProduct) -> Unit,
    onQuickArchive: (StorefrontProduct) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            label = { Text("جست‌وجوی محصول (نام، برند، رنگ، دسته)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { onStatusFilterChange(null) },
                    label = { Text("همه", fontSize = 11.sp) }
                )
            }
            items(StorefrontStatus.entries) { st ->
                FilterChip(
                    selected = statusFilter == st,
                    onClick = { onStatusFilterChange(st) },
                    label = { Text(st.titleFa, fontSize = 11.sp) }
                )
            }
        }
        if (products.isEmpty()) {
            Text("محصولی با این فیلتر پیدا نشد.", color = SfMuted, fontSize = 13.sp)
        } else {
            products.forEach { p ->
                ProductSummaryCard(
                    product = p,
                    onClick = { onOpenProduct(p) },
                    onArchive = if (p.status != StorefrontStatus.ARCHIVED) ({ onQuickArchive(p) }) else null
                )
            }
        }
    }
}

@Composable
private fun ProductSummaryCard(
    product: StorefrontProduct,
    onClick: () -> Unit,
    onArchive: (() -> Unit)? = null
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = SfCard),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    product.name.ifBlank { "محصول بدون نام" },
                    color = SfText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f)
                )
                SourceBadge(product.status.titleFa, if (product.status == StorefrontStatus.PUBLISHED) SfAccent else SfWarn)
            }
            val priceLabel = product.priceToman?.let { SmartStorefrontParser.formatToman(it) } ?: "قیمت نیازمند تأیید"
            val stockLabel = product.stock?.let {
                if (it == 0) "ناموجود" else "موجودی: ${SmartStorefrontParser.toPersianDigits(it.toString())}"
            } ?: "موجودی نامشخص"
            Text("$priceLabel • $stockLabel • $STOREFRONT_DEMO_LABEL", color = SfMuted, fontSize = 12.sp)
            if (product.hasUnresolvedConflicts) {
                Text("دارای تناقض عکس و گفتار", color = SfDanger, fontSize = 11.sp)
            }
            if (product.duplicateWarningFa != null) {
                Text("هشدار تکراری احتمالی", color = SfWarn, fontSize = 11.sp)
            }
            onArchive?.let {
                TextButton(onClick = it, modifier = Modifier.align(Alignment.End)) {
                    Text("بایگانی", color = SfDanger, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun LocalPhotoPreview(path: String, modifier: Modifier = Modifier) {
    val bmp = remember(path) { runCatching { BitmapFactory.decodeFile(path) }.getOrNull() }
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = "عکس محصول محلی",
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(RoundedCornerShape(12.dp))
        )
    } else {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(12.dp))
                .background(SfDeep),
            contentAlignment = Alignment.Center
        ) {
            Text("عکس محلی در دسترس نیست", color = SfMuted, fontSize = 11.sp)
        }
    }
}
