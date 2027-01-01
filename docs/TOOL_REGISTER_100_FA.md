# فهرست ۱۰۰ ابزار دارای پیاده‌سازی — 0.3.0

این فهرست شامل ۱۰۰ ورودی واقعی دارای کد و مسیر رابط است (۹۹ مورد جدید و مبدل طول قبلی). وضعیت ساخت APK، CI و آزمون دستگاه هنوز تأیید نشده است. منبع به معنی اقتباس/مرجع قابلیت است؛ کد مستقیم واردشده در THIRD_PARTY_SOURCES.md به تفکیک مشخص شده است. ابزارهای آتی در این کاتالوگ ثبت نشده‌اند.

| شماره | ابزار | دسته | شناسه پایدار | مرجع |
|---|---|---|---|---|
| 1 | مبدل طول | تبدیل واحد | `baios.length-converter` | `baios:existing` |
| 2 | آمار متن | متن | `baios.text-stats` | `devtoys:TextStatsTool.kt` |
| 3 | حذف خطوط تکراری | متن | `baios.text-dedupe` | `omni:string/remove-duplicate-lines` |
| 4 | تغییر حروف لاتین | متن | `baios.text-case` | `omni:string/uppercase` |
| 5 | پاک‌سازی متن فارسی | متن | `baios.text-normalize-fa` | `baios:original` |
| 6 | حذف فاصله اضافی | متن | `baios.text-whitespace` | `baios:original` |
| 7 | حذف خطوط خالی | متن | `baios.text-remove-empty` | `omni:list/find-unique` |
| 8 | جست‌وجو و جایگزینی | متن | `baios.text-find-replace` | `omni:string/text-replacer` |
| 9 | استخراج ایمیل از متن | متن | `baios.text-emails` | `omni:string/email-extractor` |
| 10 | استخراج پیوندها | متن | `baios.text-urls` | `baios:original` |
| 11 | استخراج عددها | متن | `baios.text-numbers` | `omni:number/sum` |
| 12 | معکوس متن | متن | `baios.text-reverse` | `omni:string/reverse` |
| 13 | آزمون وارون‌خوانی | متن | `baios.text-palindrome` | `omni:string/palindrome` |
| 14 | تکرار متن | متن | `baios.text-repeat` | `omni:string/repeat` |
| 15 | کوتاه کردن متن | متن | `baios.text-truncate` | `omni:string/truncate` |
| 16 | اتصال خطوط | متن | `baios.text-join` | `omni:string/join` |
| 17 | تفکیک متن | متن | `baios.text-split` | `omni:string/split` |
| 18 | شناسایی نویسه نامرئی | متن | `baios.text-hidden` | `omni:string/hidden-character-detector` |
| 19 | ساخت نامک | متن | `baios.text-slug` | `omni:string/slug-generator` |
| 20 | مرتب‌کردن فهرست | فهرست | `baios.list-sort` | `omni:list/sort` |
| 21 | معکوس فهرست | فهرست | `baios.list-reverse` | `omni:list/reverse` |
| 22 | قرعه و ترتیب تصادفی | فهرست | `baios.list-shuffle` | `omni:list/shuffle` |
| 23 | موارد تک‌بار | فهرست | `baios.list-single` | `omni:list/find-unique` |
| 24 | فراوانی فهرست | فهرست | `baios.list-frequency` | `omni:list/find-most-popular` |
| 25 | گروه‌بندی فهرست | فهرست | `baios.list-group` | `omni:list/group` |
| 26 | چرخش فهرست | فهرست | `baios.list-rotate` | `omni:list/rotate` |
| 27 | انتخاب ابتدا یا انتهای فهرست | فهرست | `baios.list-limit` | `omni:list/truncate` |
| 28 | پیشوند و پسوند موارد | فهرست | `baios.list-wrap` | `omni:list/wrap` |
| 29 | حذف پیشوند و پسوند | فهرست | `baios.list-unwrap` | `omni:list/unwrap` |
| 30 | مقایسه دو فهرست | فهرست | `baios.list-compare` | `baios:original` |
| 31 | شماره‌گذاری فهرست | فهرست | `baios.list-number` | `baios:original` |
| 32 | آمار اعداد | محاسبات | `baios.math-summary` | `omni:number/sum` |
| 33 | محاسبه درصد | محاسبات | `baios.math-percent` | `baios:original` |
| 34 | درصد تغییر | محاسبات | `baios.math-change` | `baios:original` |
| 35 | دنباله حسابی | محاسبات | `baios.math-sequence` | `omni:number/arithmetic-sequence` |
| 36 | تناسب مستقیم | محاسبات | `baios.math-ratio` | `baios:original` |
| 37 | محاسبه دایره | محاسبات | `baios.math-circle` | `baios:original` |
| 38 | محاسبه مستطیل | محاسبات | `baios.math-rectangle` | `baios:original` |
| 39 | مساحت مثلث | محاسبات | `baios.math-triangle` | `baios:original` |
| 40 | حجم مکعب مستطیل | محاسبات | `baios.math-volume` | `baios:original` |
| 41 | آزمون عدد اول | محاسبات | `baios.math-prime` | `baios:original` |
| 42 | قیمت پس از تخفیف | روزمره و مالی | `baios.life-discount` | `baios:original` |
| 43 | دُنگی | روزمره و مالی | `baios.life-bill-split` | `baios:original` |
| 44 | محاسبه انعام | روزمره و مالی | `baios.life-tip` | `baios:original` |
| 45 | مقایسه قیمت واحد | روزمره و مالی | `baios.life-unit-price` | `baios:original` |
| 46 | افزودن مالیات فرضی | روزمره و مالی | `baios.life-tax` | `baios:original` |
| 47 | مانده بودجه | روزمره و مالی | `baios.life-budget` | `baios:original` |
| 48 | هدف پس‌انداز | روزمره و مالی | `baios.life-savings` | `baios:original` |
| 49 | هزینه سوخت سفر | روزمره و مالی | `baios.life-fuel` | `baios:original` |
| 50 | هزینه مصرف برق | روزمره و مالی | `baios.life-electricity` | `baios:original` |
| 51 | مدت سفر | روزمره و مالی | `baios.life-travel-time` | `baios:original` |
| 52 | تنظیم مقدار دستور غذا | روزمره و مالی | `baios.life-recipe` | `baios:original` |
| 53 | برآورد رنگ دیوار | روزمره و مالی | `baios.life-paint` | `baios:original` |
| 54 | سود و درصد حاشیه | روزمره و مالی | `baios.life-profit` | `baios:original` |
| 55 | فاصله دو تاریخ | زمان و تاریخ | `baios.date-difference` | `omni:time/time-between-dates` |
| 56 | محاسبه تاریخ آینده | زمان و تاریخ | `baios.date-add` | `baios:original` |
| 57 | روز هفته | زمان و تاریخ | `baios.date-weekday` | `omni:time/date-weekday-calculator` |
| 58 | سن تقویمی | زمان و تاریخ | `baios.date-age` | `baios:original` |
| 59 | سال کبیسه میلادی | زمان و تاریخ | `baios.date-leap` | `omni:time/check-leap-years` |
| 60 | روزهای کاری | زمان و تاریخ | `baios.date-business-days` | `devtoys:DateMath.kt` |
| 61 | تبدیل زمان یونیکس | زمان و تاریخ | `baios.date-epoch` | `devtoys:DateMath.kt` |
| 62 | تبدیل ساعت جهانی | زمان و تاریخ | `baios.date-zone` | `baios:original` |
| 63 | تبدیل مدت زمان | زمان و تاریخ | `baios.date-duration` | `omni:time/convert-time-to-seconds` |
| 64 | ثانیه به مدت زمان | زمان و تاریخ | `baios.date-seconds` | `omni:time/convert-seconds-to-time` |
| 65 | کدگذاری Base64 | دیجیتال | `baios.digital-base64` | `omni:string/base64` |
| 66 | کدگذاری URL | دیجیتال | `baios.digital-url` | `omni:string/url-encode` |
| 67 | قالب‌بندی JSON | دیجیتال | `baios.digital-json` | `omni:json/prettify` |
| 68 | شناسه UUID | دیجیتال | `baios.digital-uuid` | `devtoys:UUIDTool.kt` |
| 69 | تولید رمز تصادفی | دیجیتال | `baios.digital-password` | `omni:string/password-generator` |
| 70 | اثر انگشت متن | دیجیتال | `baios.digital-hash` | `devtoys:HashCalculatorTool.kt` |
| 71 | عدد تصادفی | دیجیتال | `baios.digital-random` | `omni:number/random-number-generator` |
| 72 | انتخاب تصادفی از فهرست | دیجیتال | `baios.digital-choice` | `omni:list/shuffle` |
| 73 | مبدل مبنای عددی | دیجیتال | `baios.digital-base` | `devtoys:NumberBaseConverterTool.kt` |
| 74 | شناساگر یونیکد | دیجیتال | `baios.digital-unicode` | `omni:string/unicode` |
| 75 | تبدیل ROT13 | دیجیتال | `baios.digital-rot13` | `omni:string/rot13` |
| 76 | مبدل فرمت رنگ | رنگ و طراحی | `baios.color-format` | `devtoys:ColorMath.kt` |
| 77 | کنتراست رنگ | رنگ و طراحی | `baios.color-contrast` | `devtoys:ColorMath.kt` |
| 78 | طیف رنگ | رنگ و طراحی | `baios.color-palette` | `devtoys:ColorMath.kt` |
| 79 | نام نزدیک‌ترین رنگ | رنگ و طراحی | `baios.color-nearest` | `devtoys:ColorMath.kt` |
| 80 | ماشین حساب ساده | محاسبات | `baios.math-calculator` | `baios:original` |
| 81 | ب.م.م و ک.م.م | محاسبات | `baios.math-gcd` | `baios:original` |
| 82 | جابجایی سطر و ستون CSV | جدول و داده | `baios.data-transpose` | `omni:csv/transpose-csv` |
| 83 | CSV به TSV | جدول و داده | `baios.data-csv-tsv` | `omni:csv/csv-to-tsv` |
| 84 | TSV به CSV | جدول و داده | `baios.data-tsv-csv` | `omni:csv/tsv-to-json` |
| 85 | CSV به JSON | جدول و داده | `baios.data-csv-json` | `omni:csv/csv-to-json` |
| 86 | JSON به CSV | جدول و داده | `baios.data-json-csv` | `omni:json/json-to-csv` |
| 87 | مرتب‌سازی کلیدهای JSON | جدول و داده | `baios.data-json-sort` | `omni:json/sort` |
| 88 | بررسی کامل بودن CSV | جدول و داده | `baios.data-csv-check` | `omni:csv/find-incomplete-csv-records` |
| 89 | مبدل حجم داده | تبدیل واحد | `baios.convert-data-size` | `devtoys:UnitConverterTool.kt` |
| 90 | مبدل سرعت انتقال داده | تبدیل واحد | `baios.convert-data-rate` | `devtoys:UnitConverterTool.kt` |
| 91 | مبدل زمان | تبدیل واحد | `baios.convert-time` | `devtoys:UnitConverterTool.kt` |
| 92 | مبدل دما | تبدیل واحد | `baios.convert-temperature` | `devtoys:UnitConverterTool.kt` |
| 93 | مبدل جرم | تبدیل واحد | `baios.convert-mass` | `devtoys:UnitConverterTool.kt` |
| 94 | مبدل سرعت | تبدیل واحد | `baios.convert-speed` | `devtoys:UnitConverterTool.kt` |
| 95 | مبدل حجم | تبدیل واحد | `baios.convert-volume` | `devtoys:UnitConverterTool.kt` |
| 96 | مبدل مساحت | تبدیل واحد | `baios.convert-area` | `devtoys:UnitConverterTool.kt` |
| 97 | مبدل فشار | تبدیل واحد | `baios.convert-pressure` | `devtoys:UnitConverterTool.kt` |
| 98 | مبدل انرژی | تبدیل واحد | `baios.convert-energy` | `devtoys:UnitConverterTool.kt` |
| 99 | ساخت کد QR | دیجیتال | `baios.qr-generator` | `zxing:core-3.5.3` |
| 100 | کرنومتر | زمان و تاریخ | `baios.stopwatch` | `baios:original` |
