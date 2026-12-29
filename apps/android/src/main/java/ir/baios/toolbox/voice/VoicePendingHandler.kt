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
                tools.prepareCall(cmd.target.filter { it.isDigit() || it == '+' })
                status = "شماره‌گیر باز شد؛ شماره را بررسی کن و دکمه تماس را خودت بزن."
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
