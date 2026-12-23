# BAIOS Smart Toolbox | جعبه‌ابزار هوشمند بایوس

قالب اولیه اپلیکیشن مستقل اندروید، برای توسعه، آزمون و انتقال انتخابی ابزارهای کاربردی به سایر محصولات BAIOS.

## وضعیت
نسخه 0.2.0 در شاخه توسعه رابط: تم بنفش و طلایی، پوسته فارسی راست‌به‌چپ، کاتالوگ قابل جست‌وجو، علاقه‌مندی‌ها، ابزارهای اخیر و مبدل طول مستقل. Build و آزمایش دستگاه هنوز تأیید نشده‌اند.

## فناوری
Android SDK 36 / minSdk 26، Kotlin 2.1.21، Jetpack Compose، AGP 8.10.1، JDK 17 و Gradle 8.11.1.

## ساختار
- `apps/android`: اپلیکیشن مستقل و میزبان ابزارها.
- `modules/tool-api`: قرارداد عمومی و مستقل از اپلیکیشن.
- `tools/example-converter`: یک نمونه ابزار قابل انتقال.
- `docs/INTEGRATION_FA.md`: راهنمای انتقال ابزارها به میزبان دیگر.
- `docs/UI_DESIGN_FA.md`: طراحی و جریان‌های رابط کاربری.

## ساخت
پس از نصب JDK 17، Android SDK 36 و Gradle 8.11.1:
```sh
gradle :apps:android:assembleDebug :apps:android:testDebugUnitTest :tools:example-converter:testDebugUnitTest :apps:android:lintDebug
```
APK آزمایشی در `apps/android/build/outputs/apk/debug/` ایجاد می‌شود.

## امنیت و مالکیت
این مخزن **عمومی** است. هیچ کد خصوصی از محصولات دیگر، داده واقعی، فایل امضا، کلید یا رمز را در آن قرار ندهید. اپلیکیشن فعلاً آفلاین و فاقد مجوزهای حساس است. انتشار APK واقعی و ادغام در محصول دیگر نیازمند بررسی و تأیید مالک است.
