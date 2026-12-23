package ir.baios.toolbox.voice

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.MediaStore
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

    /** Strong, unmistakable vibration; false when the phone has no vibrator
     *  or the system refuses, so the UI can say so honestly and fall back.
     *  The earlier 200 ms pulses at default amplitude were easy to miss and
     *  some phones scale them down with the touch-vibration intensity. */
    fun vibrate(pattern: LongArray = longArrayOf(0, 500, 150, 500, 150, 800)): Boolean {
        return try {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.applicationContext
                    .getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)
                    ?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.applicationContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator == null || !vibrator.hasVibrator()) return false
            val amplitudes = IntArray(pattern.size) { i ->
                if (i % 2 == 0) 0 else VibrationEffect.DEFAULT_AMPLITUDE
            }
            // Full amplitude where the hardware supports it.
            if (vibrator.hasAmplitudeControl()) {
                for (i in amplitudes.indices) if (i % 2 == 1) amplitudes[i] = 255
            }
            val effect = VibrationEffect.createWaveform(pattern, amplitudes, -1)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // Alarm usage keeps the pattern at full strength instead of
                // the (often lowered) touch-feedback intensity.
                val attributes = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_ALARM)
                    .build()
                vibrator.vibrate(effect, attributes)
            } else {
                vibrator.vibrate(effect)
            }
            true
        } catch (e: Exception) {
            false
        }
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

    /** Open an app the user picked as a shortcut; false when not installed. */
    fun openApp(packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return true
    }
}
