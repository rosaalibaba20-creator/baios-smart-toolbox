package ir.baios.toolbox

import android.content.Context

/**
 * Displayed app version (rosa, 2026-12-26): every update must carry a
 * visible version number so it is always clear which build is installed.
 *
 * The number comes from the installed package itself. In CI the
 * versionName is `0.10.<run number>` (see apps/android/build.gradle.kts),
 * so it rises by at least one step with every merged update and the APK
 * file name carries the same number. Reports must state this version.
 */
object AppVersion {
    fun format(versionName: String?): String {
        val clean = versionName?.trim().orEmpty()
        return if (clean.isEmpty()) "نسخه نامشخص" else "نسخه $clean"
    }

    fun label(context: Context): String {
        val name = runCatching {
            context.packageManager
                .getPackageInfo(context.packageName, 0)
                .versionName
        }.getOrNull()
        return format(name)
    }
}
