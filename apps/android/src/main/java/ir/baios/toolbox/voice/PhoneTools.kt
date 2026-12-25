package ir.baios.toolbox.voice

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.MediaStore
import android.provider.CalendarContract
import android.provider.Settings
import android.view.KeyEvent

/** Low-risk phone hardware actions for the customer toolbox.
 *  Permissions: VIBRATE only for these helpers. Torch via CameraManager
 *  needs no CAMERA permission. RECORD_AUDIO is requested only when the
 *  user taps the microphone; CAMERA only for magnifier/photo preview.
 *  Call/message helpers only prepare intents: the user presses the final
 *  call/send button in the system app. Nothing is sent automatically. */
class PhoneTools(private val context: Context) {

    fun setFlashlight(on: Boolean): Boolean {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val cameraId = manager.cameraIdList.firstOrNull { id ->
            manager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return false
        return try {
            manager.setTorchMode(cameraId, on)
            true
        } catch (e: Exception) {
            false
        }
    }

    /** Strong, unmistakable vibration through several independent paths.
     *
     *  Real-phone report 2026-12-23: the single waveform path produced
     *  no felt vibration at all, and the code could not tell why — some
     *  phones mute one usage class (alarm / ringtone / touch) in their
     *  sound settings while leaving the others on. So an explicit
     *  "vibrate" command now fires, spaced in time so they do not cancel
     *  each other: (1) full-amplitude waveform with alarm usage,
     *  (2) one-shot with ringtone usage, (3) the legacy pattern API.
     *  Returns a short diagnostic for the screen (hasVibrator, amplitude
     *  control, SDK, per-path errors) so one phone test distinguishes
     *  "no hardware", "system refused" and "settings muted it". */
    fun vibrate(pattern: LongArray = longArrayOf(0, 500, 150, 500, 150, 800)): Boolean =
        vibrateDiagnostic(pattern).second

    fun vibrateDiagnostic(
        pattern: LongArray = longArrayOf(0, 500, 150, 500, 150, 800),
    ): Pair<String, Boolean> {
        val vibrator: Vibrator? = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.applicationContext
                    .getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)
                    ?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.applicationContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (t: Throwable) {
            null
        }
        if (vibrator == null || !vibrator.hasVibrator()) {
            return "این گوشی ویبره سخت‌افزاری گزارش نمی‌کند." to false
        }
        val errors = mutableListOf<String>()
        fun attempt(name: String, block: () -> Unit) {
            try {
                vibrator.cancel()
                block()
            } catch (t: Throwable) {
                errors += "$name: ${t.javaClass.simpleName}"
            }
        }
        // Path 1: full-amplitude waveform, alarm usage.
        attempt("موج") {
            val amplitudes = IntArray(pattern.size) { i ->
                when {
                    i % 2 == 0 -> 0
                    vibrator.hasAmplitudeControl() -> 255
                    else -> VibrationEffect.DEFAULT_AMPLITUDE
                }
            }
            val effect = VibrationEffect.createWaveform(pattern, amplitudes, -1)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                vibrator.vibrate(
                    effect,
                    VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_ALARM)
                        .build(),
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(
                    effect,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
            }
        }
        val handler = Handler(Looper.getMainLooper())
        // Path 2: plain one-shot, ringtone usage (different settings gate).
        handler.postDelayed({
            attempt("تک‌ضربه") {
                val effect = VibrationEffect.createOneShot(
                    700, VibrationEffect.DEFAULT_AMPLITUDE,
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    vibrator.vibrate(
                        effect,
                        VibrationAttributes.Builder()
                            .setUsage(VibrationAttributes.USAGE_RINGTONE)
                            .build(),
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(
                        effect,
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                }
            }
        }, 2_300)
        // Path 3: legacy pattern API, still honoured by OEM firmware that
        // mishandles VibrationEffect amplitudes.
        handler.postDelayed({
            attempt("الگوی قدیمی") {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0, 600, 200, 600), -1)
            }
        }, 3_400)
        val diag = "ویبره با سه مسیر فرستاده شد (موج، تک‌ضربه، الگوی قدیمی)؛ " +
            "سخت‌افزار: بله، کنترل شدت: " +
            (if (vibrator.hasAmplitudeControl()) "بله" else "نه") +
            if (errors.isEmpty()) "." else "؛ خطا: ${errors.joinToString("، ")}"
        return diag to errors.isEmpty()
    }

    fun adjustVolume(up: Boolean) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
            AudioManager.FLAG_SHOW_UI,
        )
    }

    fun batteryPercent(): Pair<Int, Boolean>? {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return null
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level < 0 || scale <= 0) return null
        val charging = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ==
            BatteryManager.BATTERY_STATUS_CHARGING
        return (level * 100 / scale) to charging
    }

    /** Media key dispatch; works only when a media session accepts it.
     *  The UI must report honestly when nothing is playing. */
    fun mediaKey(keyCode: Int) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
    }

    fun openCamera(selfie: Boolean) {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
            if (selfie) putExtra("android.intent.extras.CAMERA_FACING", 1)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    /** Yellow: dialer pre-filled, user presses call. No CALL_PHONE permission. */
    fun prepareCall(number: String) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    /** Yellow: messaging app pre-filled, user presses send. No SEND_SMS. */
    fun prepareMessage(body: String) {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).apply {
            putExtra("sms_body", body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openMapsSearch(query: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(query)}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun openWebSearch(query: String) {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun openSettings() {
        context.startActivity(
            Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    fun openMusicApp(): Boolean = try {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_MUSIC)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent); true
    } catch (e: Exception) { false }

    /** Only user-selected shortcut names reach here; no app scanning. */
    fun openShortcut(name: String): Boolean {
        // Each shortcut tries the standard category intent first, then a
        // fallback, because a single hard-coded class/URI is missing on
        // many phones (calculator, gallery and contacts especially).
        val intents: List<Intent> = when (name) {
            "ساعت" -> listOf(
                Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS),
                Intent(Intent.ACTION_MAIN).addCategory("android.intent.category.APP_CLOCK"),
            )
            "ماشین حساب" -> listOf(
                Intent(Intent.ACTION_MAIN).addCategory("android.intent.category.APP_CALCULATOR"),
                Intent(Intent.ACTION_MAIN).setClassName(
                    "com.android.calculator2", "com.android.calculator2.Calculator"),
            )
            "گالری" -> listOf(
                Intent(Intent.ACTION_MAIN).addCategory("android.intent.category.APP_GALLERY"),
                Intent(Intent.ACTION_VIEW).setType("image/*"),
            )
            "تنظیمات" -> listOf(Intent(Settings.ACTION_SETTINGS))
            "دوربین" -> listOf(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
            "تقویم" -> listOf(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR),
            )
            "مخاطبین" -> listOf(
                Intent(Intent.ACTION_MAIN).addCategory("android.intent.category.APP_CONTACTS"),
                Intent(Intent.ACTION_VIEW, Uri.parse("content://contacts/people/")),
            )
            else -> return false
        }
        for (intent in intents) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return true
            } catch (e: Exception) { /* try the next route */ }
        }
        return false
    }

    /** Yellow: calendar form pre-filled; user saves it. No calendar permission. */
    fun prepareCalendarEvent(title: String): Boolean = try {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent); true
    } catch (e: Exception) { false }

    /** Omid batch 1: open a named app (Telegram, Instagram, Eitaa,
     *  email, browser). Known packages first, standard intent
     *  fallback; false when nothing on the phone can open it. */
    fun openNamedApp(name: String): Boolean {
        val packages = when (name) {
            "تلگرام" -> listOf("org.telegram.messenger", "org.telegram.messenger.web")
            "اینستاگرام" -> listOf("com.instagram.android")
            "ایتا" -> listOf("ir.eitaa.messenger")
            "ایمیل" -> listOf("com.google.android.gm")
            else -> emptyList()
        }
        for (pkg in packages) if (openApp(pkg)) return true
        val fallback: Intent? = when (name) {
            "ایمیل" -> Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_EMAIL)
            "مرورگر" -> Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_BROWSER)
            else -> null
        }
        if (fallback != null) {
            return try {
                fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fallback); true
            } catch (e: Exception) { false }
        }
        return false
    }

    /** Show the phone VPN settings (Omid: «فیلترشکن‌ها را نشان بده»). */
    fun openVpnSettings(): Boolean = try {
        val intent = Intent(Settings.ACTION_VPN_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent); true
    } catch (e: Exception) { false }

    /** Play a named song/artist through the phone music player. */
    fun playMusicSearch(query: String): Boolean = try {
        val intent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
            putExtra(android.app.SearchManager.QUERY, query)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent); true
    } catch (e: Exception) { false }

    /** Open an app the user picked as a shortcut; false when not installed. */
    fun openApp(packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return true
    }
}
