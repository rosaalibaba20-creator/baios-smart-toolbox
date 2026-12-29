package ir.baios.toolbox.voice

import android.content.Intent
import android.os.Handler
import android.os.Looper

/** Yellow-preview cancel and confirm handlers for [VoiceActivity]. */
internal fun VoiceActivity.cancelPending() {
        pending = null
        if (sessionActive) {
            status = "لغو شد؛ جلسه گفت‌وگو ادامه دارد."
            maybeRelisten()
        } else {
            status = "لغو شد."
        }
    }

    internal fun VoiceActivity.confirmPending(cmd: VoiceCommand) {
        pending = null
        // The confirmed action opens another app; the session does not
        // keep listening behind it.
        endSession(speak = false)
        when (cmd.action) {
            "message_prepare" -> {
                tools.prepareMessage(cmd.body)
                status = "برنامه پیام با متن آماده باز شد؛ گیرنده را انتخاب کن و دکمه ارسال را خودت بزن."
            }
            "call_prepare" -> {
                // body carries the number resolved from contacts (or a
                // spoken number); target is the person's name. Never
                // open an empty dialer.
                val number = ContactCallResolver.digitsOf(cmd.body)
                    .ifBlank { ContactCallResolver.digitsOf(cmd.target) }
                if (number.count { it.isDigit() } >= 3) {
                    tools.prepareCall(number)
                    status = "شماره‌گیر با شماره ${cmd.target} آماده باز شد؛ دکمه تماس را خودت بزن."
                } else {
                    status = "شماره‌ای برای «${cmd.target}» پیدا نشد؛ شماره‌گیر خالی باز نشد."
                }
            }
            "web_search" -> { tools.openWebSearch(cmd.body.ifBlank { cmd.text }); status = "جستجو باز شد؛ جلسه گفت‌وگو بسته شد." }
            "maps_search" -> { tools.openMapsSearch(cmd.body.ifBlank { cmd.text }); status = "نقشه باز شد؛ مسیر را خودت شروع کن. جلسه گفت‌وگو بسته شد." }
            "event_prepare" -> status =
                if (tools.prepareCalendarEvent(cmd.body.ifBlank { cmd.text }))
                    "فرم رویداد تقویم با عنوان آماده باز شد؛ تاریخ و ساعت را بررسی و خودت ذخیره کن."
                else "تقویم روی این گوشی باز نشد."
            "address_save" -> {
                val clean = cmd.body.trim().trim('،', ' ')
                if (clean.isBlank()) status = "نشانی گفته نشد؛ چیزی ذخیره نشد."
                else {
                    prefs().edit().putString("address-" + cmd.target, clean).apply()
                    status = "نشانی ${cmd.target} ذخیره شد: $clean"
                }
            }
            "business_card", "contact_save" -> {
                val name = cmd.target.ifBlank { "بدون نام" }
                val entry = name + if (cmd.body.isBlank()) "" else " — ${cmd.body}"
                status = if (addToList("cards", entry)) "کارت ذخیره شد: $entry"
                    else "این کارت قبلاً ذخیره شده است: $entry"
            }
            "order_prepare" -> {
                val draft = cmd.body.ifBlank { cmd.text }.trim()
                status = when {
                    draft.isBlank() -> "متن سفارش گفته نشد؛ چیزی ذخیره نشد."
                    addToList("order-drafts", draft) ->
                        "پیش‌نویس سفارش فقط روی گوشی ذخیره شد: $draft؛ به هیچ مغازه‌ای ارسال نشد و پرداختی انجام نشد."
                    else -> "این پیش‌نویس قبلاً روی گوشی ذخیره شده است: $draft"
                }
            }
            "lamp" -> {
                startActivity(Intent(this, SmartHomeDemoActivity::class.java))
                status = "صفحه نمایشی و محلی خانه هوشمند باز شد؛ هیچ لامپ واقعی کنترل نشد."
            }
            else -> status = "این فرمان در نسخه نخست فقط پس از آزمون گسترده فعال می‌شود."
        }
    }

/**
 * «با روحام تماس بگیر»: resolve the spoken name in the phone contacts
 * before any preview. A spoken number skips the lookup. Permission is
 * requested only for this command; without it, or when nobody matches,
 * no empty dialer is opened (rosa's phone test, 2026-12-29).
 */
internal fun VoiceActivity.prepareContactCall(cmd: VoiceCommand) {
    val spokenNumber = ContactCallResolver.digitsOf(cmd.target)
    if (spokenNumber.count { it.isDigit() } >= 7 &&
        cmd.target.none { it.isLetter() }
    ) {
        pending = cmd.copy(body = spokenNumber)
        status = "پیش‌نمایش تماس آماده است؛ شماره را بررسی کن و با لمس تأیید کن."
        return
    }
    if (cmd.target.isBlank()) {
        status = "نام کسی برای تماس شنیده نشد؛ مثلاً بگو «با روحام تماس بگیر»."
        if (sessionActive) maybeRelisten()
        return
    }
    if (androidx.core.content.ContextCompat.checkSelfPermission(
            this, android.Manifest.permission.READ_CONTACTS,
        ) != android.content.pm.PackageManager.PERMISSION_GRANTED
    ) {
        awaitingContactPermission = cmd
        status = "برای پیدا کردن «${cmd.target}» در مخاطبین، مجوز خواندن مخاطبین لازم است؛ " +
            "فقط برای همین جست‌وجو روی گوشی استفاده می‌شود."
        androidx.core.app.ActivityCompat.requestPermissions(
            this, arrayOf(android.Manifest.permission.READ_CONTACTS), 42,
        )
        return
    }
    resolveContactCall(cmd)
}

internal fun VoiceActivity.resolveContactCall(cmd: VoiceCommand) {
    when (val result = ContactCallResolver.lookup(this, cmd.target)) {
        is ContactLookupResult.Found -> {
            pending = cmd.copy(
                target = result.candidate.name,
                body = result.candidate.number,
            )
            status = "«${result.candidate.name}» در مخاطبین پیدا شد؛ " +
                "نام و شماره را بررسی کن و با لمس تأیید کن تا شماره‌گیر آماده باز شود."
        }
        is ContactLookupResult.Multiple -> {
            contactChoicesFor = cmd.target
            contactChoices = result.candidates
            status = "چند مخاطب شبیه «${cmd.target}» پیدا شد؛ یکی را با لمس انتخاب کن."
        }
        ContactLookupResult.NotFound -> {
            status = "«${cmd.target}» در مخاطبین گوشی پیدا نشد؛ شماره‌گیر خالی باز نکردم. " +
                "نام را همان‌طور که در مخاطبین ذخیره شده بگو، یا اول در مخاطبین ذخیره‌اش کن."
            if (sessionActive) maybeRelisten()
        }
    }
}

internal fun VoiceActivity.chooseContact(candidate: ContactCandidate) {
    val name = contactChoicesFor
    contactChoices = emptyList()
    contactChoicesFor = ""
    pending = VoiceCommand(
        action = "call_prepare",
        risk = VoiceRisk.YELLOW,
        text = "با $name تماس بگیر",
        target = candidate.name,
        body = candidate.number,
    )
    status = "«${candidate.name}» انتخاب شد؛ نام و شماره را بررسی کن و با لمس تأیید کن."
}

internal fun VoiceActivity.cancelContactChoices() {
    contactChoices = emptyList()
    contactChoicesFor = ""
    cancelPending()
}
