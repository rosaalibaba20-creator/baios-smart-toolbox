package ir.baios.toolbox.businesssearch

import android.content.Context

/**
 * Real named places imported from OpenStreetMap for BuAli and Mahdieh streets, Hamedan.
 * Source: © OpenStreetMap contributors, ODbL. Extracted 2026-12-29.
 * Every entry starts «تأییدنشده»: admin can approve or hide it on this phone.
 * No phone numbers, prices, offers, ratings or reviews are imported.
 */
data class OsmBusinessSeed(
    val osmType: String,
    val osmId: Long,
    val nameFa: String,
    val category: BusinessCategory,
    val neighborhoodId: String,
    val streetFa: String,
    val latitude: Double,
    val longitude: Double,
    val distanceToStreetMeters: Int,
    val openingHoursRaw: String
) {
    val id: String get() = "osm-$osmType-$osmId"
}

object OsmHamedanBusinesses {
    const val SOURCE_LABEL_FA = "منبع: OpenStreetMap — © مشارکت‌کنندگان OpenStreetMap، مجوز ODbL"
    const val EXTRACTED_FA = "استخراج ۸ دی ۱۴۰۵"
    val seeds: List<OsmBusinessSeed> = listOf(
        OsmBusinessSeed("node", 6090512685L, "صرافی دقوقی", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7874263, 48.5130804, 3, ""),
        OsmBusinessSeed("node", 6518264785L, "کلینیک اپل همدان", BusinessCategory.REPAIRS, "bouali", "خیابان بوعلی", 34.7864665, 48.5127760, 3, "Mo-Su 08:00-22:00"),
        OsmBusinessSeed("node", 14394766363L, "کفش نادر", BusinessCategory.CLOTHING, "bouali", "بوعلی سینا جنوبی", 34.7896547, 48.5133009, 5, ""),
        OsmBusinessSeed("node", 5089558781L, "پاساژ تماشا", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7921735, 48.5130575, 6, ""),
        OsmBusinessSeed("node", 5124506495L, "شوقیان", BusinessCategory.FOOD, "bouali", "خیابان بوعلی", 34.7894722, 48.5134673, 7, ""),
        OsmBusinessSeed("node", 12308947260L, "شرکت آسانسور و پله برقی ۲۰", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7920822, 48.5128198, 8, ""),
        OsmBusinessSeed("node", 12078429959L, "نمایندگی اسنوا رامین شریف زادگان", BusinessCategory.REPAIRS, "bouali", "صبا", 34.7885829, 48.5130830, 8, ""),
        OsmBusinessSeed("node", 9687232350L, "فروشگاه مداجین", BusinessCategory.CLOTHING, "bouali", "خیابان بوعلی", 34.7974222, 48.5145829, 9, ""),
        OsmBusinessSeed("node", 13569692361L, "مرکز سونوگرافی و‌رادیولوژی دکتر ایراندخت قربانی سپهر", BusinessCategory.HEALTH, "bouali", "خیابان بوعلی", 34.7939040, 48.5139934, 9, "09:00-20:00"),
        OsmBusinessSeed("node", 9687232337L, "کفش ملی", BusinessCategory.CLOTHING, "bouali", "خیابان بوعلی", 34.7973846, 48.5145799, 9, ""),
        OsmBusinessSeed("node", 9687232385L, "باقلوا استانبولی نفیس", BusinessCategory.FOOD, "bouali", "خیابان بوعلی", 34.7975995, 48.5146075, 10, ""),
        OsmBusinessSeed("node", 9687232352L, "بانک کشاورزی", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7975015, 48.5145903, 10, ""),
        OsmBusinessSeed("node", 9687232334L, "عینک تخت جمشید", BusinessCategory.HEALTH, "bouali", "خیابان بوعلی", 34.7975317, 48.5148159, 10, ""),
        OsmBusinessSeed("node", 9687232368L, "موبایل یکتا", BusinessCategory.REPAIRS, "bouali", "خیابان بوعلی", 34.7975574, 48.5145971, 10, ""),
        OsmBusinessSeed("node", 9687232345L, "پیراهن", BusinessCategory.CLOTHING, "bouali", "خیابان بوعلی", 34.7975696, 48.5148178, 10, ""),
        OsmBusinessSeed("node", 9687162912L, "عکاسی شیوا", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7974144, 48.5148070, 11, ""),
        OsmBusinessSeed("node", 9687162903L, "پارچه اطلس", BusinessCategory.CLOTHING, "bouali", "خیابان بوعلی", 34.7974668, 48.5148113, 11, ""),
        OsmBusinessSeed("node", 9687232373L, "سیسمونی و پوشاک بچه بی تا", BusinessCategory.CLOTHING, "bouali", "خیابان بوعلی", 34.7967713, 48.5147154, 12, ""),
        OsmBusinessSeed("node", 12617763500L, "مطب روانشناسی الهام آزاد نام", BusinessCategory.HEALTH, "bouali", "خیابان بوعلی", 34.7924320, 48.5137101, 12, ""),
        OsmBusinessSeed("node", 9687232323L, "کیف و کفش نایس", BusinessCategory.CLOTHING, "bouali", "خیابان بوعلی", 34.7973506, 48.5148062, 12, ""),
        OsmBusinessSeed("node", 11271524175L, "آتلیه سان اپتیک", BusinessCategory.OTHER, "bouali", "بوعلی سینا جنوبی", 34.7854985, 48.5128557, 13, "Mo-Su 09:00-21:00"),
        OsmBusinessSeed("node", 9687162908L, "فروشگاه فرهپور", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7965495, 48.5146870, 13, ""),
        OsmBusinessSeed("node", 9687232355L, "موبایل مروارید خلیج فارس", BusinessCategory.REPAIRS, "bouali", "خیابان بوعلی", 34.7967199, 48.5147105, 13, ""),
        OsmBusinessSeed("node", 9687232358L, "پوشاک طهران", BusinessCategory.CLOTHING, "bouali", "خیابان بوعلی", 34.7965148, 48.5146825, 13, ""),
        OsmBusinessSeed("node", 9687232379L, "اسپرت یاران", BusinessCategory.CLOTHING, "bouali", "خیابان بوعلی", 34.7963880, 48.5146636, 14, ""),
        OsmBusinessSeed("node", 10180626034L, "دکتر طاهره هاشم", BusinessCategory.HEALTH, "bouali", "خیابان بوعلی سینا", 34.7934329, 48.5141680, 14, "Su-Fr 14:00-20:00"),
        OsmBusinessSeed("node", 9687232333L, "مانتو جواهر", BusinessCategory.CLOTHING, "bouali", "خیابان بوعلی", 34.7962982, 48.5146549, 14, ""),
        OsmBusinessSeed("node", 9687232370L, "موبایل بوعلی", BusinessCategory.REPAIRS, "bouali", "خیابان بوعلی", 34.7962378, 48.5146479, 14, ""),
        OsmBusinessSeed("node", 6770718786L, "موبایل قاصدک نمایندگی سامسونگ", BusinessCategory.REPAIRS, "bouali", "خیابان بوعلی سینا", 34.7964667, 48.5146768, 14, "Mo-Su 09:00-21:30"),
        OsmBusinessSeed("node", 7485067335L, "پاساژ مفتون", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7963440, 48.5146613, 14, ""),
        OsmBusinessSeed("node", 9687232317L, "گالری عکس سورن", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7964315, 48.5146699, 14, ""),
        OsmBusinessSeed("node", 4370854616L, "بانک تجارت", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7935575, 48.5138714, 15, ""),
        OsmBusinessSeed("node", 4370834306L, "سینما قدس", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7932240, 48.5138140, 15, ""),
        OsmBusinessSeed("node", 10596410564L, "مانتوسرای نگین", BusinessCategory.CLOTHING, "bouali", "خیابان بوعلی", 34.7959761, 48.5146052, 15, ""),
        OsmBusinessSeed("node", 4370852103L, "آزمایشگاه فارابی", BusinessCategory.HEALTH, "bouali", "خیابان بوعلی", 34.7934152, 48.5138338, 16, ""),
        OsmBusinessSeed("node", 4582850689L, "رستوران کاکتوس", BusinessCategory.FOOD, "bouali", "خیابان بوعلی", 34.7922804, 48.5130781, 16, ""),
        OsmBusinessSeed("node", 12336511200L, "رادیولوژی و فتوگرافی فک و صورت دی | دکتر جعفری", BusinessCategory.HEALTH, "bouali", "خیابان بوعلی", 34.7921882, 48.5128404, 17, ""),
        OsmBusinessSeed("node", 14206210681L, "مطب دندانپزشکی دکتر محمد خیراندیش", BusinessCategory.HEALTH, "bouali", "پیاده راه بوعلی سینا", 34.7941444, 48.5143185, 17, ""),
        OsmBusinessSeed("node", 10596397449L, "آرایشی و تجهیزات پزشکی پاکیزه", BusinessCategory.BEAUTY, "bouali", "خیابان بوعلی", 34.7923823, 48.5136398, 18, ""),
        OsmBusinessSeed("node", 10596397448L, "آرایشی وبهداشتی رخ", BusinessCategory.BEAUTY, "bouali", "خیابان بوعلی", 34.7930989, 48.5141546, 18, ""),
        OsmBusinessSeed("node", 4650767932L, "بانک صادرات", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7908160, 48.5146175, 18, ""),
        OsmBusinessSeed("node", 11699901388L, "دکتر گیتا افروخته روان درمانگر و نوروتراپیست", BusinessCategory.HEALTH, "bouali", "خیابان بوعلی", 34.7862530, 48.5130438, 18, ""),
        OsmBusinessSeed("node", 10596397450L, "فروشگاه آرایشی بهداشتی نگاه اول", BusinessCategory.BEAUTY, "bouali", "خیابان بوعلی", 34.7924755, 48.5136581, 18, ""),
        OsmBusinessSeed("node", 7485896866L, "پاساژ ولیعصر", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7928625, 48.5137209, 18, ""),
        OsmBusinessSeed("node", 14364406760L, "Hegmataneparvaz tour & travel gency هگمتانه پرواز", BusinessCategory.OTHER, "bouali", "بین النهرین", 34.7909048, 48.5127495, 19, "sat/thu 10-12:30"),
        OsmBusinessSeed("node", 4650763250L, "بانک تجارت", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7919887, 48.5147152, 19, ""),
        OsmBusinessSeed("node", 10572190087L, "مطب پزشک گوش و حلق و بینی و جراح زیبایی", BusinessCategory.HEALTH, "bouali", "نیلی", 34.7929422, 48.5141451, 19, ""),
        OsmBusinessSeed("node", 9687232326L, "پوشاک حمید", BusinessCategory.CLOTHING, "bouali", "خیابان بوعلی", 34.7962046, 48.5142741, 19, ""),
        OsmBusinessSeed("node", 14426371745L, "انتشارات آفرین", BusinessCategory.OTHER, "bouali", "بین النهرین", 34.7909196, 48.5127165, 20, "sat-thu 10:00-12:30"),
        OsmBusinessSeed("node", 4655217726L, "بانک رفاه", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7927515, 48.5141191, 20, ""),
        OsmBusinessSeed("node", 9687162907L, "رخت ایرانی اکسون", BusinessCategory.CLOTHING, "bouali", "خیابان بوعلی", 34.7962540, 48.5142747, 20, ""),
        OsmBusinessSeed("node", 7485911933L, "پاساژ شهر شب", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7926554, 48.5136619, 20, ""),
        OsmBusinessSeed("node", 5089470499L, "پاساژ پایتخت", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7962796, 48.5142757, 20, ""),
        OsmBusinessSeed("node", 9687232336L, "کفش گیتا", BusinessCategory.CLOTHING, "bouali", "خیابان بوعلی", 34.7963236, 48.5142774, 20, ""),
        OsmBusinessSeed("node", 9687232339L, "کیش کالا نیک نام", BusinessCategory.REPAIRS, "bouali", "خیابان بوعلی", 34.7963027, 48.5142765, 20, ""),
        OsmBusinessSeed("node", 7777763139L, "آتلیه مداد رنگی", BusinessCategory.OTHER, "bouali", "خیابان بوعلی سینا جنوبی، پلاک برج آریان", 34.7871952, 48.5132393, 21, "Sa-Th 09:00-18:00"),
        OsmBusinessSeed("node", 4650773937L, "بانک آینده", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7909396, 48.5148042, 21, ""),
        OsmBusinessSeed("node", 13083961476L, "تجهیزات پزشکی پاکیزه", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7923378, 48.5136027, 21, "Mo-Su 09:00-21:00"),
        OsmBusinessSeed("node", 9687232369L, "داروخانه دکتر مرادی", BusinessCategory.HEALTH, "bouali", "خیابان بوعلی", 34.7963897, 48.5142773, 21, ""),
        OsmBusinessSeed("node", 14489497161L, "مطب دکتر حسن مرادیان لطفی", BusinessCategory.HEALTH, "bouali", "پیاده راه بوعلی سینا", 34.7938828, 48.5143243, 21, ""),
        OsmBusinessSeed("node", 6404974985L, "مطب دکتر کوروش قربان پناه", BusinessCategory.HEALTH, "bouali", "(سیزده خانه(بوعلی بالا", 34.7873143, 48.5132534, 21, ""),
        OsmBusinessSeed("node", 5089472913L, "پاساژ محمدی", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7949311, 48.5145005, 21, ""),
        OsmBusinessSeed("node", 14320427012L, "کافی نت امین", BusinessCategory.OTHER, "bouali", "سیزده خانه، پلاک 4", 34.7868578, 48.5131814, 21, ""),
        OsmBusinessSeed("node", 5089470019L, "پاساژ وحدت", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7964675, 48.5142836, 22, ""),
        OsmBusinessSeed("node", 12181802611L, "کافه دل", BusinessCategory.FOOD, "bouali", "خیابان بوعلی", 34.7923471, 48.5131695, 22, ""),
        OsmBusinessSeed("node", 4650752273L, "بانک کشاورزی", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7922975, 48.5141264, 24, "24/7"),
        OsmBusinessSeed("node", 12597660556L, "مزون گندم", BusinessCategory.CLOTHING, "bouali", "خیابان بوعلی", 34.7880937, 48.5134254, 24, ""),
        OsmBusinessSeed("node", 12880422088L, "مطب دکتر وحید فدایی", BusinessCategory.HEALTH, "bouali", "خیابان بوعلی", 34.7940037, 48.5143710, 24, ""),
        OsmBusinessSeed("node", 13042931892L, "مطب روانپزشکی دکتر فرحناز قیاسی", BusinessCategory.HEALTH, "bouali", "خیابان بوعلی", 34.7954747, 48.5146210, 24, "17:00-20:00"),
        OsmBusinessSeed("node", 7484971571L, "پاساژ ایران", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7966699, 48.5142928, 24, ""),
        OsmBusinessSeed("node", 5089525849L, "بانک مسکن", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7889063, 48.5135901, 27, ""),
        OsmBusinessSeed("node", 5089512379L, "مرکز خرید چهلستون", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7930931, 48.5142529, 27, ""),
        OsmBusinessSeed("node", 14432990240L, "مطب دکتر ساناز هوشیارمنش جراح و متخصص زنان", BusinessCategory.HEALTH, "bouali", "خیابان بوعلی", 34.7936934, 48.5143531, 27, ""),
        OsmBusinessSeed("node", 6403075587L, "نانوایی (سنگک)", BusinessCategory.FOOD, "bouali", "خیابان بوعلی", 34.7867232, 48.5125470, 28, ""),
        OsmBusinessSeed("node", 7485091815L, "پاساژ هما", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7947228, 48.5145369, 28, ""),
        OsmBusinessSeed("node", 5089473412L, "فروشگاه آی تی سیستم  لپ تاپ و سیستم های گیمینگ", BusinessCategory.REPAIRS, "bouali", "پیاده راه بوعلی سینا، پلاک 4", 34.7956974, 48.5147163, 29, ""),
        OsmBusinessSeed("node", 11515972701L, "آزمایشگاه بزرگمهر", BusinessCategory.HEALTH, "bouali", "بین النهرین", 34.7908735, 48.5126249, 30, ""),
        OsmBusinessSeed("node", 9687232342L, "پیتزا پیکو", BusinessCategory.FOOD, "bouali", "خیابان بوعلی", 34.7975841, 48.5143814, 30, ""),
        OsmBusinessSeed("node", 12306665968L, "آزمایشگاه پاتوبیولوژی نوین", BusinessCategory.HEALTH, "bouali", "خیابان بوعلی", 34.7864175, 48.5132074, 31, ""),
        OsmBusinessSeed("node", 8621585053L, "فروشگاه مرکزی مادیران همدان", BusinessCategory.REPAIRS, "bouali", "خیابان بوعلی", 34.7908056, 48.5127020, 31, "10:00-22:00"),
        OsmBusinessSeed("node", 13844247491L, "دکتر علی عباسی|متخصص بیماریهای داخلی", BusinessCategory.HEALTH, "bouali", "خیابان بوعلی", 34.7924115, 48.5142000, 32, "16:00-22:00"),
        OsmBusinessSeed("node", 7151900013L, "سینما فلسطین", BusinessCategory.OTHER, "bouali", "میدان امام خمینی", 34.7976152, 48.5143461, 34, ""),
        OsmBusinessSeed("node", 9687232372L, "مانتو شلوار آیلار", BusinessCategory.CLOTHING, "bouali", "خیابان بوعلی", 34.7976481, 48.5150853, 34, ""),
        OsmBusinessSeed("node", 6561626439L, "بلیط فروشی", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7911960, 48.5134586, 35, ""),
        OsmBusinessSeed("node", 9687162909L, "جوراب", BusinessCategory.CLOTHING, "bouali", "خیابان بوعلی", 34.7976578, 48.5151128, 36, ""),
        OsmBusinessSeed("node", 6585981995L, "داروخانه دکتر کاتبی", BusinessCategory.HEALTH, "bouali", "خیابان بوعلی", 34.7959379, 48.5148449, 37, ""),
        OsmBusinessSeed("node", 12336461579L, "دکتر صمدی | متخصص اعصاب و روان و علوم رفتاری", BusinessCategory.HEALTH, "bouali", "خیابان بوعلی", 34.7924774, 48.5142644, 37, ""),
        OsmBusinessSeed("node", 5089546321L, "مرکز خرید بوعلی", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7919404, 48.5123034, 37, ""),
        OsmBusinessSeed("node", 9687232384L, "شال و مقنعه", BusinessCategory.CLOTHING, "bouali", "خیابان بوعلی", 34.7976643, 48.5151401, 39, ""),
        OsmBusinessSeed("node", 12168164503L, "فتوگرافی پزشکی فدک", BusinessCategory.HEALTH, "bouali", "کولانج", 34.7923962, 48.5127878, 39, ""),
        OsmBusinessSeed("node", 5089475100L, "مرکز خرید شهر آرا", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7943712, 48.5146039, 39, ""),
        OsmBusinessSeed("node", 9687232332L, "ساعت فروشی و تعمیر", BusinessCategory.CLOTHING, "bouali", "خیابان بوعلی", 34.7976744, 48.5151679, 42, ""),
        OsmBusinessSeed("node", 13318702455L, "رستوران كسري 2", BusinessCategory.FOOD, "bouali", "خیابان بوعلی", 34.7915464, 48.5152361, 43, ""),
        OsmBusinessSeed("node", 6585981996L, "عینک خاتم الانبیا", BusinessCategory.HEALTH, "bouali", "سر پل یخچال", 34.7960392, 48.5149334, 43, ""),
        OsmBusinessSeed("node", 6585981997L, "بانک صادرات", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7960950, 48.5149743, 46, ""),
        OsmBusinessSeed("node", 5089327322L, "بانک ملی", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7888173, 48.5137976, 47, ""),
        OsmBusinessSeed("node", 6577468816L, "بانک گردشگری", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7836058, 48.5120564, 47, ""),
        OsmBusinessSeed("node", 9687232320L, "داروخانه دکتر سهاکی", BusinessCategory.HEALTH, "bouali", "خیابان بوعلی", 34.7976899, 48.5152279, 47, ""),
        OsmBusinessSeed("node", 14210100782L, "عطر رامیلا", BusinessCategory.BEAUTY, "bouali", "پاساژ خواجه رشید، پلاک 43", 34.7920101, 48.5121790, 50, "sa-fr 00:10-20:30"),
        OsmBusinessSeed("node", 6970146456L, "بانک توسعه صادرات", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7916112, 48.5120436, 51, ""),
        OsmBusinessSeed("node", 12149850580L, "دفتر وکالت ریحانه همدانی", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7865049, 48.5134431, 51, ""),
        OsmBusinessSeed("node", 9687162914L, "کفش امروز", BusinessCategory.CLOTHING, "bouali", "خیابان بوعلی", 34.7977155, 48.5152847, 53, ""),
        OsmBusinessSeed("way", 577407029L, "دفتر مرکزی پست همدان", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7893880, 48.5139797, 55, ""),
        OsmBusinessSeed("node", 6585972253L, "داروخانه دکتر شیخ بابایی", BusinessCategory.HEALTH, "bouali", "خیابان بوعلی", 34.7963362, 48.5151223, 56, ""),
        OsmBusinessSeed("node", 9172111276L, "فست فود بام سبز", BusinessCategory.FOOD, "bouali", "خیابان بوعلی", 34.7945588, 48.5148268, 56, "Mo-Su 09:00-21:00"),
        OsmBusinessSeed("node", 9687232349L, "خشکه پزی امید", BusinessCategory.FOOD, "bouali", "خیابان بوعلی", 34.7977487, 48.5153378, 58, ""),
        OsmBusinessSeed("node", 7485867577L, "پاساژ خواجه رشید", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7920494, 48.5120956, 59, ""),
        OsmBusinessSeed("node", 14481074821L, "دفتر شرکت انرژی سازان نوین پارک سینا", BusinessCategory.OTHER, "bouali", "میدان جهاد (دانشگاه) برج زاگرس واحد 1205، پلاک 1205", 34.7835568, 48.5119076, 60, ""),
        OsmBusinessSeed("way", 800427079L, "مرکز خرید قائم", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7977041, 48.5140680, 60, ""),
        OsmBusinessSeed("way", 577412194L, "برج زاگرس", BusinessCategory.OTHER, "bouali", "خیابان میرزاده عشقی", 34.7835896, 48.5118541, 61, ""),
        OsmBusinessSeed("node", 11043193781L, "مطب دکتر عليرضا جمشیدی (چشم پزشک)", BusinessCategory.HEALTH, "bouali", "خیابان بوعلی", 34.7909260, 48.5121389, 61, ""),
        OsmBusinessSeed("node", 14481016451L, "دفتر فروش شرکت لوله آنلاین", BusinessCategory.OTHER, "bouali", "میدان جهاد (دانشگاه) برج زاگرس واحد 1205، پلاک 1205", 34.7835533, 48.5118862, 62, ""),
        OsmBusinessSeed("way", 605660869L, "مهستان", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7954616, 48.5136757, 62, ""),
        OsmBusinessSeed("node", 4655193616L, "بانک ملی", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7834325, 48.5127343, 63, ""),
        OsmBusinessSeed("node", 6585959878L, "مخابرات شهرستان همدان", BusinessCategory.OTHER, "bouali", "یخچال", 34.7972271, 48.5153777, 65, ""),
        OsmBusinessSeed("node", 10063204009L, "شرکت آتیس پرداز", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7924043, 48.5123206, 66, ""),
        OsmBusinessSeed("way", 332445076L, "هتل پارسیان بوعلی", BusinessCategory.OTHER, "bouali", "خیابان بوعلی", 34.7849112, 48.5133463, 66, ""),
        OsmBusinessSeed("node", 11683960439L, "دکتر میثم طاهری", BusinessCategory.OTHER, "bouali", "میرزاده عشقی", 34.7835356, 48.5118180, 68, ""),
        OsmBusinessSeed("node", 9687232346L, "ساعت ریونز", BusinessCategory.CLOTHING, "bouali", "خیابان بوعلی", 34.7978725, 48.5140234, 70, ""),
        OsmBusinessSeed("node", 7096424674L, "پوشاک بهار", BusinessCategory.CLOTHING, "bouali", "خیابان بوعلی", 34.7975765, 48.5139191, 72, ""),
        OsmBusinessSeed("node", 12761638047L, "تعمیرات تخصصی آیفون موبایل آرش", BusinessCategory.REPAIRS, "bouali", "خیابان بوعلی", 34.7979217, 48.5140058, 74, "09:00-21:00"),
        OsmBusinessSeed("node", 4447101889L, "رستوران اسلامی", BusinessCategory.FOOD, "mahdieh", "خیابان مهدیه", 34.7898602, 48.4933735, 7, ""),
        OsmBusinessSeed("node", 13277608814L, "تک ساندویچ زحمتکش", BusinessCategory.FOOD, "mahdieh", "خیابان مهدیه", 34.7928847, 48.5005991, 8, "Mo-Su 09:00-21:00"),
        OsmBusinessSeed("node", 14470429937L, "فست فود بامبو", BusinessCategory.FOOD, "mahdieh", "خیابان مهدیه", 34.7912187, 48.4963011, 8, ""),
        OsmBusinessSeed("node", 4751350750L, "رستوران بهروز", BusinessCategory.FOOD, "mahdieh", "خیابان مهدیه", 34.7908726, 48.4960447, 9, ""),
        OsmBusinessSeed("node", 12086906684L, "تعمیرگاه اتومبیل پیمان", BusinessCategory.REPAIRS, "mahdieh", "خیابان مهدیه", 34.7921665, 48.4994386, 11, ""),
        OsmBusinessSeed("node", 5505576067L, "جانبو", BusinessCategory.FOOD, "mahdieh", "خیابان مهدیه", 34.7932880, 48.5015456, 11, ""),
        OsmBusinessSeed("node", 7008302085L, "داروخانه جهانشاهی", BusinessCategory.HEALTH, "mahdieh", "خیابان مهدیه", 34.7922072, 48.4995383, 11, ""),
        OsmBusinessSeed("node", 12532216237L, "فست فود و کبابی گرين لند", BusinessCategory.FOOD, "mahdieh", "همدان خيابان مهديه روبروي كوچه ي موسوي", 34.7924365, 48.4993205, 12, ""),
        OsmBusinessSeed("node", 5505138016L, "رستوران رز طلایی", BusinessCategory.FOOD, "mahdieh", "خیابان مهدیه", 34.7899440, 48.4937581, 13, ""),
        OsmBusinessSeed("node", 9691391049L, "كافه موكا", BusinessCategory.FOOD, "mahdieh", "خیابان مهدیه", 34.7917417, 48.4974530, 15, ""),
        OsmBusinessSeed("node", 5115286373L, "رستوران معلمان", BusinessCategory.FOOD, "mahdieh", "خیابان مهدیه", 34.7936407, 48.5034167, 16, ""),
        OsmBusinessSeed("node", 5505138019L, "افق کوروش", BusinessCategory.FOOD, "mahdieh", "خیابان مهدیه", 34.7918883, 48.4977609, 18, ""),
        OsmBusinessSeed("node", 6413653332L, "داروخانه مهدیه", BusinessCategory.HEALTH, "mahdieh", "خیابان مهدیه", 34.7898291, 48.4935894, 18, "Sa-Thu 08:30-13:30 , 15:00-22:00"),
        OsmBusinessSeed("node", 11180762509L, "OK", BusinessCategory.FOOD, "mahdieh", "خیابان مهدیه", 34.7899606, 48.4939611, 19, ""),
        OsmBusinessSeed("node", 4447101989L, "داروخانه شبانه روزی فجر", BusinessCategory.HEALTH, "mahdieh", "خیابان مهدیه", 34.7941172, 48.5033035, 20, "24/7"),
        OsmBusinessSeed("node", 5505138018L, "اسنوا", BusinessCategory.REPAIRS, "mahdieh", "خیابان مهدیه", 34.7915899, 48.4969242, 21, ""),
        OsmBusinessSeed("node", 10697091358L, "رستوران هگمتانه", BusinessCategory.FOOD, "mahdieh", "خیابان مهدیه", 34.7923430, 48.4987271, 26, ""),
        OsmBusinessSeed("way", 684541912L, "بانک ملی", BusinessCategory.OTHER, "mahdieh", "خیابان مهدیه", 34.7901593, 48.4953103, 52, ""),
        OsmBusinessSeed("node", 5115287728L, "بانک صادرات", BusinessCategory.OTHER, "mahdieh", "خیابان مهدیه", 34.7944984, 48.5031631, 63, ""),
    )

    fun toLocalBusiness(seed: OsmBusinessSeed, adminApproved: Boolean): LocalBusiness? {
        val neighborhood = HamedanDemoData.neighborhoodById(seed.neighborhoodId)
            ?: return null
        val verification = if (adminApproved) "تأییدشده توسط ادمین" else "تأییدنشده"
        return LocalBusiness(
            id = seed.id,
            nameFa = seed.nameFa,
            category = seed.category,
            neighborhoodId = neighborhood.id,
            neighborhoodNameFa = neighborhood.nameFa,
            x = ((seed.longitude - 48.46) / 0.11).toFloat().coerceIn(0.05f, 0.95f),
            y = ((34.83 - seed.latitude) / 0.08).toFloat().coerceIn(0.05f, 0.95f),
            rating = 0.0,
            reviewCount = 0,
            openHour = -1,
            closeHour = -1,
            hoursLabelFa = if (seed.openingHoursRaw.isBlank()) {
                "ساعت کاری در منبع ثبت نشده است"
            } else {
                "ساعت کاری منبع ($verification): ${seed.openingHoursRaw}"
            },
            descriptionFa = "$verification — از OpenStreetMap وارد شده است. نشانی منبع: ${seed.streetFa}، همدان. " +
                "پیشنهاد، تخفیف، قیمت و امتیازی برای آن ثبت نشده است؛ پیش از مراجعه، درستی اطلاعات را بررسی کنید.",
            isVip = false,
            offers = emptyList(),
            reviews = emptyList(),
            digitalCatalog = emptyList(),
            isDemo = false,
            latitude = seed.latitude,
            longitude = seed.longitude,
            sourceLabelFa = SOURCE_LABEL_FA,
            verificationLabelFa = verification,
            addressLabelFa = "${seed.streetFa}، همدان",
            sourceUrl = "https://www.openstreetmap.org/${seed.osmType}/${seed.osmId}",
            sourceDateLabelFa = "تاریخ استخراج از منبع: ۸ دی ۱۴۰۵",
            reviewDateLabelFa = if (adminApproved) {
                "بررسی ادمین روی همین گوشی انجام شده؛ تاریخ آن ثبت نشده است"
            } else {
                "بررسی ادمین هنوز انجام نشده است"
            }
        )
    }
}

/** Admin review state for imported OSM entries, kept only on this phone.
 * Default: visible in search as «تأییدنشده». Admin can approve (verified
 * label) or hide an entry; hidden entries leave customer search. */
object OsmReviewStore {
    private const val PREFS = "baios-osm-business-review"
    private const val KEY_APPROVED = "approved-ids"
    private const val KEY_HIDDEN = "hidden-ids"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun approvedIds(context: Context): Set<String> =
        LocalBusinessSearchOps.decodeList(prefs(context).getString(KEY_APPROVED, null)).toSet()

    fun hiddenIds(context: Context): Set<String> =
        LocalBusinessSearchOps.decodeList(prefs(context).getString(KEY_HIDDEN, null)).toSet()

    fun setApproved(context: Context, id: String, approved: Boolean): Set<String> {
        val next = if (approved) approvedIds(context) + id else approvedIds(context) - id
        prefs(context).edit()
            .putString(KEY_APPROVED, LocalBusinessSearchOps.encodeList(next.toList()))
            .apply()
        if (approved) setHidden(context, id, false)
        return next
    }

    fun setHidden(context: Context, id: String, hidden: Boolean): Set<String> {
        val next = if (hidden) hiddenIds(context) + id else hiddenIds(context) - id
        prefs(context).edit()
            .putString(KEY_HIDDEN, LocalBusinessSearchOps.encodeList(next.toList()))
            .apply()
        return next
    }
}
