# BAIOS Smart Toolbox | جعبه‌ابزار هوشمند بایوس

قالب اولیه اپلیکیشن مستقل اندروید، برای توسعه، آزمون و انتقال انتخابی ابزارهای کاربردی به سایر محصولات BAIOS.

## وضعیت
نسخه 0.4.0 (شاخه توسعه): ۱۳۱ ابزار دارای کد در ۱۳ دسته، ۳۱ ابزار افزوده، راهنمای فارسی و آیکون‌های گرافیکی بنفش/طلایی/فیروزه‌ای با رنگ‌بندی دسته‌ها. پذیرش Build، تست و دستگاه هنوز انجام نشده است.

## فناوری
Android SDK 36 / minSdk 26، Kotlin 2.1.21، Jetpack Compose، AGP 8.10.1، JDK 17 و Gradle 8.11.1.

## ساختار
- `apps/android`: اپلیکیشن مستقل و میزبان ابزارها.
- `modules/tool-api`: قرارداد عمومی و مستقل از اپلیکیشن.
- `tools/example-converter`: مبدل طول اولیه.
- `tools/everyday-suite`: ۹۹ ورودی مستقل قابل انتخاب با ToolEntry؛ UI و منطق مشترک ماژولار.
- `tools/media-suite`: ۲۱ ابزار عکس و PDF با انتخاب و ذخیره استاندارد فایل‌های اندروید.
- `tools/productivity-suite`: ۱۰ ابزار بهره‌وری، زمان و باتری.
- `docs/TOOL_REGISTER_131_FA.md`: فهرست ثبت‌شده همه ابزارهای دارای کد.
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
