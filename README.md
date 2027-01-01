# BAIOS Smart Toolbox | جعبه‌ابزار هوشمند بایوس

قالب اولیه اپلیکیشن مستقل اندروید، برای توسعه، آزمون و انتقال انتخابی ابزارهای کاربردی به سایر محصولات BAIOS.

## وضعیت
نسخه 0.5.0 (شاخه توسعه): ۲۰۰ ابزار دارای کد در ۱۴ دسته؛ ۶۹ ورودی تکمیلی، راهنمای فارسی و آیکون‌های گرافیکی هماهنگ با تم بایوس. هدف عددی کدنویسی تحقق یافته، اما ساخت APK و پذیرش عملی هنوز انجام نشده است. برخی نامزدهای دقیق اولیه محدود یا جایگزین شده‌اند؛ گزارش تفاوت‌ها در docs/WAVE_3_REPORT_FA.md.

## فناوری
Android SDK 36 / minSdk 26، Kotlin 2.1.21، Jetpack Compose، AGP 8.10.1، JDK 17 و Gradle 8.11.1.

## ساختار
- `apps/android`: اپلیکیشن مستقل و میزبان ابزارها.
- `modules/tool-api`: قرارداد عمومی و مستقل از اپلیکیشن.
- `tools/example-converter`: مبدل طول اولیه.
- `tools/everyday-suite`: ۱۲۰ ورودی مستقل قابل انتخاب با ToolEntry؛ UI و منطق مشترک ماژولار.
- `tools/media-suite`: ۵۵ ابزار عکس، PDF، صدا و ویدیو با انتخاب و ذخیره استاندارد فایل‌های اندروید.
- `tools/productivity-suite`: ۲۴ ابزار بهره‌وری، زمان و دستگاه.
- `docs/TOOL_REGISTER_200_FA.md`: فهرست ثبت‌شده همه ابزارهای دارای کد.
- `docs/THIRD_PARTY_SOURCES.md`: منابع و مجوزهای واردشده.
- `docs/INTEGRATION_FA.md`: راهنمای انتقال ابزارها به میزبان دیگر.
- `docs/UI_DESIGN_FA.md`: طراحی و جریان‌های رابط کاربری.

## ساخت
پس از نصب JDK 17، Android SDK 36 و Gradle 8.11.1:
```sh
gradle :apps:android:assembleDebug :apps:android:testDebugUnitTest :tools:example-converter:testDebugUnitTest :tools:everyday-suite:testDebugUnitTest :tools:media-suite:testDebugUnitTest :tools:productivity-suite:testDebugUnitTest :apps:android:lintDebug :tools:media-suite:lintDebug :tools:productivity-suite:lintDebug
```
APK آزمایشی در `apps/android/build/outputs/apk/debug/` ایجاد می‌شود.

## امنیت و مالکیت
این مخزن **عمومی** است. هیچ کد خصوصی از محصولات دیگر، داده واقعی، فایل امضا، کلید یا رمز را در آن قرار ندهید. اپلیکیشن آفلاین است و ابزارهای جدید نیازمند مجوز حساس یا API پولی نیستند؛ انتخاب فایل تحت کنترل کاربر است. انتشار APK واقعی و ادغام در محصول دیگر نیازمند بررسی و تأیید مالک است.
