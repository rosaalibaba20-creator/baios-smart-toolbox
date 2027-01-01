package ir.baios.toolbox.businesssearch

/**
 * شروع مستند «محله هوشمند من»؛ محدوده فقط شهر همدان است.
 * تلفن، ساعت کاری، عکس و لوگوی نامطمئن ساخته نمی‌شود.
 * تصویر هر کارت عمومیِ صنف است و عکس خود کسب‌وکار وانمود نمی‌شود.
 */
object HamedanSourcedBusinesses {
    private const val CHECKED_FA = "بررسی منبع: ۱۱ دی ۱۴۰۵"
    private const val MEDICAL_SOURCE_FA =
        "منبع: دفترچه رسمی دانشگاه علوم پزشکی همدان"

    private fun sourced(
        id: String,
        nameFa: String,
        category: BusinessCategory,
        neighborhoodId: String,
        neighborhoodNameFa: String,
        x: Float,
        y: Float,
        descriptionFa: String,
        addressFa: String,
        sourceFa: String,
        verificationFa: String,
        imageLabelFa: String
    ): LocalBusiness = LocalBusiness(
        id = id,
        nameFa = nameFa,
        category = category,
        neighborhoodId = neighborhoodId,
        neighborhoodNameFa = neighborhoodNameFa,
        x = x,
        y = y,
        rating = 0.0,
        reviewCount = 0,
        openHour = -1,
        closeHour = -1,
        hoursLabelFa = "ساعت کاری مستند ثبت نشده است",
        descriptionFa = descriptionFa,
        isVip = false,
        offers = emptyList(),
        reviews = emptyList(),
        digitalCatalog = emptyList(),
        isDemo = false,
        sourceLabelFa = sourceFa,
        verificationLabelFa = verificationFa,
        addressLabelFa = addressFa,
        phoneLabelFa = null,
        checkedLabelFa = CHECKED_FA,
        imageLabelFa = imageLabelFa,
        sourceDateLabelFa = "تاریخ انتشار منبع ثبت نشده است",
        reviewDateLabelFa = "تاریخ بررسی بایوس: ۱۱ دی ۱۴۰۵"
    )

    val businesses: List<LocalBusiness> = listOf(
        sourced(
            id = "sourced-farsh-melli-hamedan",
            nameFa = "فرش ملی همدان",
            category = BusinessCategory.OTHER,
            neighborhoodId = "ekbatan",
            neighborhoodNameFa = "بازار اکباتان",
            x = 0.46f, y = 0.34f,
            descriptionFa = "فرش‌فروشی در بازار اکباتان همدان. اطلاعات در انتظار تکمیل و تأیید نهایی است؛ تلفن، ساعت کاری و عکس اختصاصی هنوز سند عمومی ندارد.",
            addressFa = "بازار اکباتان، همدان",
            sourceFa = "منبع: گفته رزا در ۳ دی ۱۴۰۵؛ مغازه آشنای تمرین بایوس",
            verificationFa = "در انتظار تکمیل و تأیید اطلاعات",
            imageLabelFa = "🧶 تصویر عمومی فرش"
        ),
        sourced(
            id = "sourced-farshchian-heart-hospital",
            nameFa = "بیمارستان قلب فرشچیان",
            category = BusinessCategory.HEALTH,
            neighborhoodId = "qhaem",
            neighborhoodNameFa = "میدان قائم",
            x = 0.38f, y = 0.52f,
            descriptionFa = "مرکز آموزش، درمان، توانبخشی و پیشگیری بیماری‌های قلب و عروق و جراحی قلب و عروق در شهر همدان.",
            addressFa = "چهارراه پژوهش، بلوار شهید فهمیده، نرسیده به میدان قائم، همدان",
            sourceFa = MEDICAL_SOURCE_FA,
            verificationFa = "منبع رسمی؛ تلفن نیازمند راستی‌آزمایی",
            imageLabelFa = "🏥 تصویر عمومی مرکز پزشکی"
        ),
        sourced(
            id = "sourced-besat-hospital",
            nameFa = "بیمارستان بعثت",
            category = BusinessCategory.HEALTH,
            neighborhoodId = "resalat",
            neighborhoodNameFa = "میدان رسالت",
            x = 0.70f, y = 0.30f,
            descriptionFa = "مرکز درمانی شهر همدان با بخش‌هایی از جمله جراحی، اطفال و نوزادان، طب اورژانس، سوختگی، گوش و حلق و بینی، جراحی مغز و اعصاب، ارتوپدی، مراقبت ویژه، دیالیز و درمانگاه‌ها.",
            addressFa = "میدان رسالت، بلوار شهید مطهری، همدان",
            sourceFa = MEDICAL_SOURCE_FA,
            verificationFa = "منبع رسمی؛ تلفن نیازمند راستی‌آزمایی",
            imageLabelFa = "🏥 تصویر عمومی مرکز پزشکی"
        ),
        sourced(
            id = "sourced-shahid-beheshti-hospital",
            nameFa = "بیمارستان شهید بهشتی",
            category = BusinessCategory.HEALTH,
            neighborhoodId = "qhaem",
            neighborhoodNameFa = "میدان قائم",
            x = 0.40f, y = 0.50f,
            descriptionFa = "مرکز درمانی شهر همدان با بخش‌هایی از جمله گوارش، نفرولوژی، هماتولوژی، روماتولوژی، ریه، غدد، ارولوژی، داخلی عمومی، پیوند کلیه، مراقبت ویژه و درمانگاه‌ها.",
            addressFa = "میدان قائم، ابتدای بلوار ارم، همدان",
            sourceFa = MEDICAL_SOURCE_FA,
            verificationFa = "منبع رسمی؛ تلفن نیازمند راستی‌آزمایی",
            imageLabelFa = "🏥 تصویر عمومی مرکز پزشکی"
        ),
        sourced(
            id = "sourced-fatemieh-hospital",
            nameFa = "بیمارستان فاطمیه",
            category = BusinessCategory.HEALTH,
            neighborhoodId = "pasdaran",
            neighborhoodNameFa = "خیابان پاسداران",
            x = 0.62f, y = 0.48f,
            descriptionFa = "مرکز تخصصی و فوق‌تخصصی زنان و ناباروری، زایمان، نوزادان و مراقبت‌های ویژه بالغین و نوزادان در شهر همدان.",
            addressFa = "خیابان پاسداران، همدان",
            sourceFa = MEDICAL_SOURCE_FA,
            verificationFa = "منبع رسمی؛ تلفن نیازمند راستی‌آزمایی",
            imageLabelFa = "🏥 تصویر عمومی مرکز پزشکی"
        ),
        sourced(
            id = "sourced-sina-hospital",
            nameFa = "بیمارستان سینا",
            category = BusinessCategory.HEALTH,
            neighborhoodId = "honarestan",
            neighborhoodNameFa = "خیابان هنرستان",
            x = 0.55f, y = 0.40f,
            descriptionFa = "مرکز درمانی شهر همدان با بخش‌هایی از جمله روان‌پزشکی، عفونی، پوست، نرولوژی، چشم، مراقبت ویژه و درمانگاه‌ها.",
            addressFa = "خیابان میرزاده عشقی، ابتدای خیابان هنرستان، همدان",
            sourceFa = MEDICAL_SOURCE_FA,
            verificationFa = "منبع رسمی؛ تلفن نیازمند راستی‌آزمایی",
            imageLabelFa = "🏥 تصویر عمومی مرکز پزشکی"
        )
    )
}
