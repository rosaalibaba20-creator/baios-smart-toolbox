# فهرست ۲۰۰ ابزار دارای کد — نسخه نامزد 0.5.0

صد ابزار موج اول، ۳۱ ابزار نسخه 0.4.0، ۶۹ ابزار تکمیلی نسخه 0.5.0. این فهرست صرفاً وجود مسیر رابط و منطق را ثبت می‌کند، نه قبولی Build یا آزمون عملی. همه ورودی‌ها عنوان، شرح و راهنمای فارسی دارند؛ نام استاندارد فرمت و واحد فنی حفظ شده است. آیکون‌های متناسب با تم بایوس ممکن است بین ابزارهای هم‌نوع مشترک باشند. محدودیت‌ها و گزینه‌های جایگزین نامزدهای اصلی در ROADMAP_200_FA.md آمده است.

| شماره کاتالوگ | ابزار | دسته | شناسه پایدار | آیکون | منبع |
|---|---|---|---|---|---|
| 1 | مبدل طول | تبدیل واحد | `baios.length-converter` | `tb_ruler_8` | baios:existing |
| 2 | آمار متن | متن | `baios.text-stats` | `tb_chart_0` | devtoys:TextStatsTool.kt |
| 3 | حذف خطوط تکراری | متن | `baios.text-dedupe` | `tb_text_0` | omni:string/remove-duplicate-lines |
| 4 | تغییر حروف لاتین | متن | `baios.text-case` | `tb_text_0` | omni:string/uppercase |
| 5 | پاک‌سازی متن فارسی | متن | `baios.text-normalize-fa` | `tb_text_0` | baios:original |
| 6 | حذف فاصله اضافی | متن | `baios.text-whitespace` | `tb_text_0` | baios:original |
| 7 | حذف خطوط خالی | متن | `baios.text-remove-empty` | `tb_text_0` | omni:list/find-unique |
| 8 | جست‌وجو و جایگزینی | متن | `baios.text-find-replace` | `tb_search_0` | omni:string/text-replacer |
| 9 | استخراج ایمیل از متن | متن | `baios.text-emails` | `tb_link_0` | omni:string/email-extractor |
| 10 | استخراج پیوندها | متن | `baios.text-urls` | `tb_link_0` | baios:original |
| 11 | استخراج عددها | متن | `baios.text-numbers` | `tb_chart_0` | omni:number/sum |
| 12 | معکوس متن | متن | `baios.text-reverse` | `tb_arrows_0` | omni:string/reverse |
| 13 | آزمون وارون‌خوانی | متن | `baios.text-palindrome` | `tb_search_0` | omni:string/palindrome |
| 14 | تکرار متن | متن | `baios.text-repeat` | `tb_text_0` | omni:string/repeat |
| 15 | کوتاه کردن متن | متن | `baios.text-truncate` | `tb_text_0` | omni:string/truncate |
| 16 | اتصال خطوط | متن | `baios.text-join` | `tb_arrows_0` | omni:string/join |
| 17 | تفکیک متن | متن | `baios.text-split` | `tb_arrows_0` | omni:string/split |
| 18 | شناسایی نویسه نامرئی | متن | `baios.text-hidden` | `tb_search_0` | omni:string/hidden-character-detector |
| 19 | ساخت نامک | متن | `baios.text-slug` | `tb_text_0` | omni:string/slug-generator |
| 20 | مرتب‌کردن فهرست | فهرست | `baios.list-sort` | `tb_sort_1` | omni:list/sort |
| 21 | معکوس فهرست | فهرست | `baios.list-reverse` | `tb_arrows_1` | omni:list/reverse |
| 22 | قرعه و ترتیب تصادفی | فهرست | `baios.list-shuffle` | `tb_dice_1` | omni:list/shuffle |
| 23 | موارد تک‌بار | فهرست | `baios.list-single` | `tb_search_1` | omni:list/find-unique |
| 24 | فراوانی فهرست | فهرست | `baios.list-frequency` | `tb_chart_1` | omni:list/find-most-popular |
| 25 | گروه‌بندی فهرست | فهرست | `baios.list-group` | `tb_groups_1` | omni:list/group |
| 26 | چرخش فهرست | فهرست | `baios.list-rotate` | `tb_arrows_1` | omni:list/rotate |
| 27 | انتخاب ابتدا یا انتهای فهرست | فهرست | `baios.list-limit` | `tb_sort_1` | omni:list/truncate |
| 28 | پیشوند و پسوند موارد | فهرست | `baios.list-wrap` | `tb_arrows_1` | omni:list/wrap |
| 29 | حذف پیشوند و پسوند | فهرست | `baios.list-unwrap` | `tb_arrows_1` | omni:list/unwrap |
| 30 | مقایسه دو فهرست | فهرست | `baios.list-compare` | `tb_arrows_1` | baios:original |
| 31 | شماره‌گذاری فهرست | فهرست | `baios.list-number` | `tb_sort_1` | baios:original |
| 32 | آمار اعداد | محاسبات | `baios.math-summary` | `tb_chart_2` | omni:number/sum |
| 33 | محاسبه درصد | محاسبات | `baios.math-percent` | `tb_percent_2` | baios:original |
| 34 | درصد تغییر | محاسبات | `baios.math-change` | `tb_arrows_2` | baios:original |
| 35 | دنباله حسابی | محاسبات | `baios.math-sequence` | `tb_calculator_2` | omni:number/arithmetic-sequence |
| 36 | تناسب مستقیم | محاسبات | `baios.math-ratio` | `tb_arrows_2` | baios:original |
| 37 | محاسبه دایره | محاسبات | `baios.math-circle` | `tb_circle_2` | baios:original |
| 38 | محاسبه مستطیل | محاسبات | `baios.math-rectangle` | `tb_rectangle_2` | baios:original |
| 39 | مساحت مثلث | محاسبات | `baios.math-triangle` | `tb_triangle_2` | baios:original |
| 40 | حجم مکعب مستطیل | محاسبات | `baios.math-volume` | `tb_cube_2` | baios:original |
| 41 | آزمون عدد اول | محاسبات | `baios.math-prime` | `tb_search_2` | baios:original |
| 42 | قیمت پس از تخفیف | روزمره و مالی | `baios.life-discount` | `tb_percent_3` | baios:original |
| 43 | دُنگی | روزمره و مالی | `baios.life-bill-split` | `tb_arrows_3` | baios:original |
| 44 | محاسبه انعام | روزمره و مالی | `baios.life-tip` | `tb_percent_3` | baios:original |
| 45 | مقایسه قیمت واحد | روزمره و مالی | `baios.life-unit-price` | `tb_wallet_3` | baios:original |
| 46 | افزودن مالیات فرضی | روزمره و مالی | `baios.life-tax` | `tb_percent_3` | baios:original |
| 47 | مانده بودجه | روزمره و مالی | `baios.life-budget` | `tb_wallet_3` | baios:original |
| 48 | هدف پس‌انداز | روزمره و مالی | `baios.life-savings` | `tb_wallet_3` | baios:original |
| 49 | هزینه سوخت سفر | روزمره و مالی | `baios.life-fuel` | `tb_fuel_3` | baios:original |
| 50 | هزینه مصرف برق | روزمره و مالی | `baios.life-electricity` | `tb_bolt_3` | baios:original |
| 51 | مدت سفر | روزمره و مالی | `baios.life-travel-time` | `tb_travel_3` | baios:original |
| 52 | تنظیم مقدار دستور غذا | روزمره و مالی | `baios.life-recipe` | `tb_recipe_3` | baios:original |
| 53 | برآورد رنگ دیوار | روزمره و مالی | `baios.life-paint` | `tb_paint_3` | baios:original |
| 54 | سود و درصد حاشیه | روزمره و مالی | `baios.life-profit` | `tb_chart_3` | baios:original |
| 55 | فاصله دو تاریخ | زمان و تاریخ | `baios.date-difference` | `tb_calendar_4` | omni:time/time-between-dates |
| 56 | محاسبه تاریخ آینده | زمان و تاریخ | `baios.date-add` | `tb_calendar_4` | baios:original |
| 57 | روز هفته | زمان و تاریخ | `baios.date-weekday` | `tb_calendar_4` | omni:time/date-weekday-calculator |
| 58 | سن تقویمی | زمان و تاریخ | `baios.date-age` | `tb_calendar_4` | baios:original |
| 59 | سال کبیسه میلادی | زمان و تاریخ | `baios.date-leap` | `tb_calendar_4` | omni:time/check-leap-years |
| 60 | روزهای کاری | زمان و تاریخ | `baios.date-business-days` | `tb_calendar_4` | devtoys:DateMath.kt |
| 61 | تبدیل زمان یونیکس | زمان و تاریخ | `baios.date-epoch` | `tb_clock_4` | devtoys:DateMath.kt |
| 62 | تبدیل ساعت جهانی | زمان و تاریخ | `baios.date-zone` | `tb_globe_4` | baios:original |
| 63 | تبدیل مدت زمان | زمان و تاریخ | `baios.date-duration` | `tb_arrows_4` | omni:time/convert-time-to-seconds |
| 64 | ثانیه به مدت زمان | زمان و تاریخ | `baios.date-seconds` | `tb_clock_4` | omni:time/convert-seconds-to-time |
| 65 | کدگذاری Base64 | دیجیتال | `baios.digital-base64` | `tb_arrows_5` | omni:string/base64 |
| 66 | کدگذاری URL | دیجیتال | `baios.digital-url` | `tb_link_5` | omni:string/url-encode |
| 67 | قالب‌بندی JSON | دیجیتال | `baios.digital-json` | `tb_code_5` | omni:json/prettify |
| 68 | شناسه UUID | دیجیتال | `baios.digital-uuid` | `tb_hash_5` | devtoys:UUIDTool.kt |
| 69 | تولید رمز تصادفی | دیجیتال | `baios.digital-password` | `tb_lock_5` | omni:string/password-generator |
| 70 | اثر انگشت متن | دیجیتال | `baios.digital-hash` | `tb_hash_5` | devtoys:HashCalculatorTool.kt |
| 71 | عدد تصادفی | دیجیتال | `baios.digital-random` | `tb_dice_5` | omni:number/random-number-generator |
| 72 | انتخاب تصادفی از فهرست | دیجیتال | `baios.digital-choice` | `tb_dice_5` | omni:list/shuffle |
| 73 | مبدل مبنای عددی | دیجیتال | `baios.digital-base` | `tb_code_5` | devtoys:NumberBaseConverterTool.kt |
| 74 | شناساگر یونیکد | دیجیتال | `baios.digital-unicode` | `tb_hash_5` | omni:string/unicode |
| 75 | تبدیل ROT13 | دیجیتال | `baios.digital-rot13` | `tb_arrows_5` | omni:string/rot13 |
| 76 | مبدل فرمت رنگ | رنگ و طراحی | `baios.color-format` | `tb_arrows_6` | devtoys:ColorMath.kt |
| 77 | کنتراست رنگ | رنگ و طراحی | `baios.color-contrast` | `tb_contrast_6` | devtoys:ColorMath.kt |
| 78 | طیف رنگ | رنگ و طراحی | `baios.color-palette` | `tb_color_6` | devtoys:ColorMath.kt |
| 79 | نام نزدیک‌ترین رنگ | رنگ و طراحی | `baios.color-nearest` | `tb_search_6` | devtoys:ColorMath.kt |
| 80 | ماشین حساب ساده | محاسبات | `baios.math-calculator` | `tb_calculator_2` | baios:original |
| 81 | ب.م.م و ک.م.م | محاسبات | `baios.math-gcd` | `tb_calculator_2` | baios:original |
| 82 | جابجایی سطر و ستون CSV | جدول و داده | `baios.data-transpose` | `tb_arrows_7` | omni:csv/transpose-csv |
| 83 | CSV به TSV | جدول و داده | `baios.data-csv-tsv` | `tb_arrows_7` | omni:csv/csv-to-tsv |
| 84 | TSV به CSV | جدول و داده | `baios.data-tsv-csv` | `tb_arrows_7` | omni:csv/tsv-to-json |
| 85 | CSV به JSON | جدول و داده | `baios.data-csv-json` | `tb_arrows_7` | omni:csv/csv-to-json |
| 86 | JSON به CSV | جدول و داده | `baios.data-json-csv` | `tb_data_7` | omni:json/json-to-csv |
| 87 | مرتب‌سازی کلیدهای JSON | جدول و داده | `baios.data-json-sort` | `tb_sort_7` | omni:json/sort |
| 88 | بررسی کامل بودن CSV | جدول و داده | `baios.data-csv-check` | `tb_arrows_7` | omni:csv/find-incomplete-csv-records |
| 89 | مبدل حجم داده | تبدیل واحد | `baios.convert-data-size` | `tb_ruler_8` | devtoys:UnitConverterTool.kt |
| 90 | مبدل سرعت انتقال داده | تبدیل واحد | `baios.convert-data-rate` | `tb_data_8` | devtoys:UnitConverterTool.kt |
| 91 | مبدل زمان | تبدیل واحد | `baios.convert-time` | `tb_clock_8` | devtoys:UnitConverterTool.kt |
| 92 | مبدل دما | تبدیل واحد | `baios.convert-temperature` | `tb_temp_8` | devtoys:UnitConverterTool.kt |
| 93 | مبدل جرم | تبدیل واحد | `baios.convert-mass` | `tb_scale_8` | devtoys:UnitConverterTool.kt |
| 94 | مبدل سرعت | تبدیل واحد | `baios.convert-speed` | `tb_speed_8` | devtoys:UnitConverterTool.kt |
| 95 | مبدل حجم | تبدیل واحد | `baios.convert-volume` | `tb_cube_8` | devtoys:UnitConverterTool.kt |
| 96 | مبدل مساحت | تبدیل واحد | `baios.convert-area` | `tb_ruler_8` | devtoys:UnitConverterTool.kt |
| 97 | مبدل فشار | تبدیل واحد | `baios.convert-pressure` | `tb_scale_8` | devtoys:UnitConverterTool.kt |
| 98 | مبدل انرژی | تبدیل واحد | `baios.convert-energy` | `tb_bolt_8` | devtoys:UnitConverterTool.kt |
| 99 | ساخت کد QR | دیجیتال | `baios.qr-generator` | `tb_qr_5` | zxing:core-3.5.3 |
| 100 | کرنومتر | زمان و تاریخ | `baios.stopwatch` | `tb_timer_4` | baios:original |
| 101 | تغییر اندازه تصویر | عکس و تصویر | `baios.image-resize` | `tb_ruler_9` | omni:feature-reference; android-native |
| 102 | برش تصویر | عکس و تصویر | `baios.image-crop` | `tb_crop_9` | omni:feature-reference; android-native |
| 103 | چرخش تصویر | عکس و تصویر | `baios.image-rotate` | `tb_rotate_9` | omni:feature-reference; android-native |
| 104 | فشرده‌سازی عکس | عکس و تصویر | `baios.image-compress` | `tb_ruler_9` | omni:feature-reference; android-native |
| 105 | تبدیل فرمت عکس | عکس و تصویر | `baios.image-format` | `tb_photo_9` | omni:feature-reference; android-native |
| 106 | واترمارک تصویر | عکس و تصویر | `baios.image-watermark` | `tb_note_9` | omni:feature-reference; android-native |
| 107 | تغییر شفافیت عکس | عکس و تصویر | `baios.image-opacity` | `tb_contrast_9` | omni:feature-reference; android-native |
| 108 | سیاه‌وسفید کردن عکس | عکس و تصویر | `baios.image-gray` | `tb_contrast_9` | omni:feature-reference; android-native |
| 109 | قاب تصویر | عکس و تصویر | `baios.image-border` | `tb_frame_9` | omni:feature-reference; android-native |
| 110 | پوشاندن ناحیه تصویر | عکس و تصویر | `baios.image-cover` | `tb_frame_9` | omni:feature-reference; android-native |
| 111 | مشخصات عکس | عکس و تصویر | `baios.image-info` | `tb_photo_9` | omni:feature-reference; android-native |
| 112 | بازذخیره بدون EXIF | عکس و تصویر | `baios.image-strip-meta` | `tb_photo_9` | omni:feature-reference; android-native |
| 113 | برداشت رنگ از عکس | عکس و تصویر | `baios.image-color-pick` | `tb_color_9` | omni:feature-reference; android-native |
| 114 | خواندن بارکد از عکس | عکس و تصویر | `baios.image-scan-qr` | `tb_qr_9` | omni:feature-reference; android-native |
| 115 | تقسیم تصویر | عکس و تصویر | `baios.image-split` | `tb_grid_9` | omni:feature-reference; android-native |
| 116 | چیدمان چند عکس | عکس و تصویر | `baios.image-collage` | `tb_grid_9` | baios:android-native |
| 117 | مقایسه دو عکس | عکس و تصویر | `baios.image-compare` | `tb_eye_9` | baios:android-native |
| 118 | نمایش PDF | سند و PDF | `baios.pdf-reader` | `tb_eye_10` | omni:feature-reference; android-native |
| 119 | PDF به تصویر | سند و PDF | `baios.pdf-page-image` | `tb_document_10` | omni:feature-reference; android-native |
| 120 | استخراج تصویری صفحات PDF | سند و PDF | `baios.pdf-raster-range` | `tb_document_10` | omni:feature-reference; android-native |
| 121 | چند عکس به PDF | سند و PDF | `baios.pdf-images` | `tb_photo_10` | omni:feature-reference; android-native |
| 122 | شمارش معکوس | بهره‌وری | `baios.focus-timer` | `tb_timer_11` | baios:original; android-native |
| 123 | تمرکز پومودورو | بهره‌وری | `baios.focus-pomodoro` | `tb_timer_11` | baios:original; android-native |
| 124 | ساعت شهرهای جهان | زمان و تاریخ | `baios.clock-world` | `tb_globe_4` | baios:original; android-native |
| 125 | روز‌شمار رویداد | زمان و تاریخ | `baios.event-countdown` | `tb_calendar_4` | baios:original; android-native |
| 126 | یادداشت سریع | بهره‌وری | `baios.note-quick` | `tb_note_11` | baios:original; android-native |
| 127 | فهرست کارها | بهره‌وری | `baios.todo-checklist` | `tb_check_11` | baios:original; android-native |
| 128 | فهرست خرید | بهره‌وری | `baios.todo-shopping` | `tb_shopping_11` | baios:original; android-native |
| 129 | فهرست وسایل سفر | بهره‌وری | `baios.todo-packing` | `tb_bag_11` | baios:original; android-native |
| 130 | برنامه روزانه | بهره‌وری | `baios.todo-dayplan` | `tb_calendar_11` | baios:original; android-native |
| 131 | وضعیت باتری | ابزار گوشی | `baios.device-battery` | `tb_battery_12` | baios:original; android-native |
| 132 | ادغام جدول‌های CSV | جدول و داده | `baios.data-csv-merge` | `tb_table_7` | baios:original; roadmap |
| 133 | بخش‌بندی جدول CSV | جدول و داده | `baios.data-csv-chunks` | `tb_grid_7` | baios:original; roadmap |
| 134 | جابه‌جایی ستون جدول | جدول و داده | `baios.data-csv-move-column` | `tb_arrows_7` | baios:original; roadmap |
| 135 | افزودن ستون CSV | جدول و داده | `baios.data-csv-add-column` | `tb_table_7` | baios:original; roadmap |
| 136 | تغییر جداکننده جدول | جدول و داده | `baios.data-csv-delimiter` | `tb_arrows_7` | baios:original; roadmap |
| 137 | فیلتر سطرهای جدول | جدول و داده | `baios.data-csv-filter` | `tb_search_7` | baios:original; roadmap |
| 138 | ساخت جدول متنی Markdown | جدول و داده | `baios.data-markdown-table` | `tb_table_7` | baios:original; roadmap |
| 139 | مقایسه ساختار JSON | جدول و داده | `baios.data-json-compare` | `tb_code_7` | baios:original; roadmap |
| 140 | خواناسازی XML | جدول و داده | `baios.data-xml-format` | `tb_code_7` | baios:original; roadmap |
| 141 | بررسی ساختار XML | جدول و داده | `baios.data-xml-check` | `tb_check_7` | baios:original; roadmap |
| 142 | جست‌وجوی الگوی ساده | متن | `baios.text-glob-search` | `tb_search_0` | baios:original; roadmap |
| 143 | مقیاس نقشه | روزمره و مالی | `baios.life-map-scale` | `tb_ruler_3` | baios:original; roadmap |
| 144 | توان و انرژی الکتریکی | محاسبات | `baios.math-power-energy` | `tb_bolt_2` | baios:original; roadmap |
| 145 | برآورد کاشی | روزمره و مالی | `baios.life-tile-estimate` | `tb_grid_3` | baios:original; roadmap |
| 146 | مبدل زاویه | تبدیل واحد | `baios.convert-angle` | `tb_circle_8` | baios:original; roadmap |
| 147 | محاسبه گشتاور | محاسبات | `baios.math-torque` | `tb_scale_2` | baios:original; roadmap |
| 148 | برآورد کاغذدیواری | روزمره و مالی | `baios.life-wallpaper` | `tb_ruler_3` | baios:original; roadmap |
| 149 | ظرفیت جعبه | روزمره و مالی | `baios.life-box-packing` | `tb_cube_3` | baios:original; roadmap |
| 150 | برآورد زمان دانلود | دیجیتال | `baios.digital-download-time` | `tb_speed_5` | baios:original; roadmap |
| 151 | تقسیم تصادفی به تیم‌ها | فهرست | `baios.list-random-teams` | `tb_groups_1` | baios:original; roadmap |
| 152 | محاسبه پایان اعتبار | زمان و تاریخ | `baios.date-expiry-status` | `tb_calendar_4` | baios:original; roadmap |
| 153 | مبدل تاریخ شمسی و میلادی | زمان و تاریخ | `baios.date-persian` | `tb_calendar_4` | baios:original; android-native |
| 154 | زمان‌سنج چندمرحله‌ای | بهره‌وری | `baios.timer-stages` | `tb_timer_11` | baios:original; android-native |
| 155 | شمارنده چندگانه | بهره‌وری | `baios.counter-multi` | `tb_calculator_11` | baios:original; android-native |
| 156 | چراغ صفحه نمایش | ابزار گوشی | `baios.device-screen-light` | `tb_bolt_12` | baios:original; android-native |
| 157 | آزمون رنگ نمایشگر | ابزار گوشی | `baios.device-display-test` | `tb_color_12` | baios:original; android-native |
| 158 | نور محیط | ابزار گوشی | `baios.device-lux` | `tb_bolt_12` | baios:original; android-native |
| 159 | قطب‌نمای مغناطیسی | ابزار گوشی | `baios.device-compass` | `tb_globe_12` | baios:original; android-native |
| 160 | تراز حبابی تقریبی | ابزار گوشی | `baios.device-level` | `tb_rectangle_12` | baios:original; android-native |
| 161 | خط‌کش قابل کالیبراسیون | ابزار گوشی | `baios.device-ruler` | `tb_ruler_12` | baios:original; android-native |
| 162 | ارتفاع‌سنج فشارسنج | ابزار گوشی | `baios.device-altitude` | `tb_chart_12` | baios:original; android-native |
| 163 | اطلاعات عمومی گوشی | ابزار گوشی | `baios.device-info` | `tb_document_12` | baios:original; android-native |
| 164 | فضای ذخیره‌سازی | ابزار گوشی | `baios.device-storage` | `tb_data_12` | baios:original; android-native |
| 165 | اطلاعات نمایشگر | ابزار گوشی | `baios.device-display-info` | `tb_rectangle_12` | baios:original; android-native |
| 166 | آزمون لمس صفحه | ابزار گوشی | `baios.device-touch-test` | `tb_grid_12` | baios:original; android-native |
| 167 | حذف زمینه تک‌رنگ | عکس و تصویر | `baios.image-color-key` | `tb_color_9` | baios:android-native |
| 168 | روشنایی و کنتراست عکس | عکس و تصویر | `baios.image-brightness` | `tb_contrast_9` | baios:android-native |
| 169 | اصلاح پرسپکتیو سند | عکس و تصویر | `baios.image-perspective` | `tb_crop_9` | baios:android-native |
| 170 | ترکیب تصویری PDFها | سند و PDF | `baios.pdf-merge-raster` | `tb_document_10` | baios:android-native |
| 171 | تفکیک PDF به فایل‌های مستقل | سند و PDF | `baios.pdf-split-zip` | `tb_grid_10` | baios:android-native |
| 172 | تغییر ترتیب صفحات PDF | سند و PDF | `baios.pdf-reorder-raster` | `tb_arrows_10` | baios:android-native |
| 173 | چرخش صفحات PDF | سند و PDF | `baios.pdf-rotate-raster` | `tb_rotate_10` | baios:android-native |
| 174 | کاهش وضوح PDF | سند و PDF | `baios.pdf-lower-resolution` | `tb_ruler_10` | baios:android-native |
| 175 | برگه پیش‌نمایش PDF | سند و PDF | `baios.pdf-contact-sheet` | `tb_grid_10` | baios:android-native |
| 176 | مشخصات سند PDF | سند و PDF | `baios.pdf-info` | `tb_document_10` | baios:android-native |
| 177 | شماره‌گذاری PDF | سند و PDF | `baios.pdf-number-pages` | `tb_list_10` | baios:android-native |
| 178 | واترمارک PDF | سند و PDF | `baios.pdf-watermark-raster` | `tb_note_10` | baios:android-native |
| 179 | حاشیه سفید PDF | سند و PDF | `baios.pdf-white-margin` | `tb_frame_10` | baios:android-native |
| 180 | ساخت PDF از متن | سند و PDF | `baios.pdf-text-document` | `tb_text_10` | baios:android-native |
| 181 | برش صدای WAV | صدا و ویدیو | `baios.audio-wav-trim` | `tb_cut_13` | baios:original; WAV PCM |
| 182 | اتصال دو فایل WAV | صدا و ویدیو | `baios.audio-wav-join` | `tb_link_13` | baios:original; WAV PCM |
| 183 | تغییر سرعت WAV | صدا و ویدیو | `baios.audio-wav-speed` | `tb_speed_13` | baios:original; WAV PCM |
| 184 | تبدیل WAV به PCM هشت‌بیتی | صدا و ویدیو | `baios.audio-wav-pcm8` | `tb_data_13` | baios:original; WAV PCM |
| 185 | تنظیم بلندی WAV | صدا و ویدیو | `baios.audio-wav-gain` | `tb_volume_13` | baios:original; WAV PCM |
| 186 | تکرار فایل WAV | صدا و ویدیو | `baios.audio-wav-loop` | `tb_rotate_13` | baios:original; WAV PCM |
| 187 | نمودار موج صدای WAV | صدا و ویدیو | `baios.audio-wav-waveform` | `tb_audio_13` | baios:original; WAV PCM |
| 188 | تغییر نرخ نمونه‌برداری WAV | صدا و ویدیو | `baios.audio-wav-resample` | `tb_arrows_13` | baios:original; WAV PCM |
| 189 | تبدیل صدای استریو به مونو | صدا و ویدیو | `baios.audio-wav-mono` | `tb_volume_13` | baios:original; WAV PCM |
| 190 | شروع و پایان تدریجی صدا | صدا و ویدیو | `baios.audio-wav-fade` | `tb_audio_13` | baios:original; WAV PCM |
| 191 | استخراج صدای AAC از ویدیو | صدا و ویدیو | `baios.audio-extract` | `tb_music_13` | baios:android-native; Android MediaExtractor/MediaMuxer |
| 192 | مشخصات فایل صوتی | صدا و ویدیو | `baios.audio-info` | `tb_document_13` | baios:android-native; Android MediaExtractor/MediaMuxer |
| 193 | برش تقریبی ویدیو | صدا و ویدیو | `baios.video-trim` | `tb_cut_13` | baios:android-native; Android MediaExtractor/MediaMuxer |
| 194 | نوار تصاویر ویدیو | صدا و ویدیو | `baios.video-storyboard` | `tb_grid_13` | baios:android-native; Android MediaExtractor/MediaMuxer |
| 195 | استخراج فریم ویدیو | صدا و ویدیو | `baios.video-frame` | `tb_movie_13` | baios:android-native; Android MediaExtractor/MediaMuxer |
| 196 | چرخش نمایشی ویدیو | صدا و ویدیو | `baios.video-rotate` | `tb_movie_13` | baios:android-native; Android MediaExtractor/MediaMuxer |
| 197 | مشخصات فایل ویدیو | صدا و ویدیو | `baios.video-info` | `tb_movie_13` | baios:android-native; Android MediaExtractor/MediaMuxer |
| 198 | تغییر سرعت ویدیو بدون صدا | صدا و ویدیو | `baios.video-speed` | `tb_speed_13` | baios:android-native; Android MediaExtractor/MediaMuxer |
| 199 | جایگزینی صدای ویدیو | صدا و ویدیو | `baios.video-replace-audio` | `tb_music_13` | baios:android-native; Android MediaExtractor/MediaMuxer |
| 200 | بی‌صدا کردن ویدیو | صدا و ویدیو | `baios.video-mute` | `tb_mute_13` | baios:android-native; Android MediaExtractor/MediaMuxer |
