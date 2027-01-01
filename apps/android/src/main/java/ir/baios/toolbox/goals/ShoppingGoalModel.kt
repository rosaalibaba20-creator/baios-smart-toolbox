package ir.baios.toolbox.goals

import android.content.Context

const val GOAL_DEMO_LABEL = "نمایشی"

data class ShoppingGoal(
    val id: String,
    val title: String,
    val category: String,
    val maxBudgetToman: Int,
    val isLocalOnly: Boolean = true
)

data class GoalDemoOffer(
    val id: String,
    val shopName: String,
    val title: String,
    val category: String,
    val priceToman: Int,
    val distanceLabel: String,
    val isDemo: Boolean = true
)

data class MatchedGoalOffer(
    val offer: GoalDemoOffer,
    val goal: ShoppingGoal,
    val reason: String,
    val isDemo: Boolean = true
)

/**
 * 100% synthetic demo catalog for "هدف خرید".
 * User goals and budget ceilings stay strictly on device.
 * No network calls and no data sent to any shop.
 */
object ShoppingGoalsDemoCatalog {
    val categories: List<String> = listOf(
        "خواربار و نان",
        "میوه و سبزی",
        "کافه و نوشیدنی",
        "کتاب و نوشت‌افزار",
        "لوازم خانه"
    )

    val defaultGoals: List<ShoppingGoal> = listOf(
        ShoppingGoal(
            id = "goal-default-groceries",
            title = "سبد صبحانه و نان",
            category = "خواربار و نان",
            maxBudgetToman = 200_000,
            isLocalOnly = true
        ),
        ShoppingGoal(
            id = "goal-default-books",
            title = "یک کتاب منتخب",
            category = "کتاب و نوشت‌افزار",
            maxBudgetToman = 250_000,
            isLocalOnly = true
        )
    )

    val offers: List<GoalDemoOffer> = listOf(
        GoalDemoOffer(
            id = "go-bakery-breakfast",
            shopName = "نانوایی نمونه آفتاب",
            title = "سبد نمایشی نان و صبحانه",
            category = "خواربار و نان",
            priceToman = 145_000,
            distanceLabel = "۲۰۰ متر (نمایشی)"
        ),
        GoalDemoOffer(
            id = "go-market-pantry",
            shopName = "سوپرمارکت نمونه سبز",
            title = "بسته نمایشی برنج ۵ کیلویی",
            category = "خواربار و نان",
            priceToman = 450_000,
            distanceLabel = "۳۵۰ متر (نمایشی)"
        ),
        GoalDemoOffer(
            id = "go-fruit-box",
            shopName = "میوه‌فروشی نمونه باغ",
            title = "سبد نمایشی میوه فصل",
            category = "میوه و سبزی",
            priceToman = 190_000,
            distanceLabel = "۳۰۰ متر (نمایشی)"
        ),
        GoalDemoOffer(
            id = "go-cafe-drink",
            shopName = "کافه نمونه سرو",
            title = "بسته نمایشی عصرانه دو نفره",
            category = "کافه و نوشیدنی",
            priceToman = 160_000,
            distanceLabel = "۱۸۰ متر (نمایشی)"
        ),
        GoalDemoOffer(
            id = "go-books-selected",
            shopName = "کتاب‌فروشی نمونه برگ",
            title = "کتاب منتخب نمایشی با ۱۲٪ تخفیف",
            category = "کتاب و نوشت‌افزار",
            priceToman = 195_000,
            distanceLabel = "۴۲۰ متر (نمایشی)"
        ),
        GoalDemoOffer(
            id = "go-home-pack",
            shopName = "فروشگاه خانه نمونه نور",
            title = "مجموعه نمایشی شوینده خانگی",
            category = "لوازم خانه",
            priceToman = 280_000,
            distanceLabel = "۵۰۰ متر (نمایشی)"
        )
    )
}

/** Pure local logic for Shopping Goals and transparent budget-ceiling offer matching. */
object ShoppingGoalsOps {
    private const val FIELD_SEP = "\u001F"
    private const val RECORD_SEP = "\u001E"

    private fun sanitize(text: String): String =
        text.replace(FIELD_SEP, " ").replace(RECORD_SEP, " ").replace("\n", " ").trim()

    fun parseBudgetToman(raw: String): Int? {
        val ascii = raw.map { ch ->
            when (ch) {
                in '۰'..'۹' -> '0' + (ch - '۰')
                in '٠'..'٩' -> '0' + (ch - '٠')
                else -> ch
            }
        }.joinToString("")
            .replace(",", "")
            .replace("٬", "")
            .replace(" ", "")
            .trim()
        val value = ascii.toIntOrNull() ?: return null
        return value.takeIf { it > 0 }
    }

    fun formatToman(amount: Int): String =
        "%,d تومان ($GOAL_DEMO_LABEL)".format(amount)

    fun addGoal(
        existing: List<ShoppingGoal>,
        rawTitle: String,
        category: String,
        rawBudget: String
    ): Pair<List<ShoppingGoal>, Boolean> {
        val title = sanitize(rawTitle)
        val budget = parseBudgetToman(rawBudget) ?: return existing to false
        if (title.isEmpty()) return existing to false
        val cleanCategory = sanitize(category).ifEmpty { ShoppingGoalsDemoCatalog.categories.first() }
        val newGoal = ShoppingGoal(
            id = "goal-${title.hashCode()}-${existing.size + 1}",
            title = title,
            category = cleanCategory,
            maxBudgetToman = budget,
            isLocalOnly = true
        )
        return (listOf(newGoal) + existing) to true
    }

    fun removeGoal(existing: List<ShoppingGoal>, goalId: String): Pair<List<ShoppingGoal>, Boolean> {
        if (existing.none { it.id == goalId }) return existing to false
        return existing.filterNot { it.id == goalId } to true
    }

    fun matchOffers(
        goals: List<ShoppingGoal>,
        offers: List<GoalDemoOffer>
    ): List<MatchedGoalOffer> {
        val result = mutableListOf<MatchedGoalOffer>()
        val seenOfferIds = mutableSetOf<String>()
        goals.forEach { goal ->
            offers.forEach { offer ->
                if (offer.id !in seenOfferIds &&
                    offer.category == goal.category &&
                    offer.priceToman <= goal.maxBudgetToman
                ) {
                    val savings = goal.maxBudgetToman - offer.priceToman
                    val reason = if (savings > 0) {
                        "هم‌دسته با هدف «${goal.title}» و $savings تومان کمتر از سقف بودجه شماست (نمایشی)."
                    } else {
                        "هم‌دسته با هدف «${goal.title}» و دقیقاً داخل سقف بودجه شماست (نمایشی)."
                    }
                    result += MatchedGoalOffer(offer = offer, goal = goal, reason = reason, isDemo = true)
                    seenOfferIds += offer.id
                }
            }
        }
        return result
    }

    fun encodeGoals(goals: List<ShoppingGoal>): String =
        goals.joinToString(RECORD_SEP) { g ->
            listOf(sanitize(g.id), sanitize(g.title), sanitize(g.category), g.maxBudgetToman.toString())
                .joinToString(FIELD_SEP)
        }

    fun decodeGoals(raw: String?): List<ShoppingGoal> =
        raw.orEmpty()
            .split(RECORD_SEP)
            .mapNotNull { record ->
                if (record.isBlank()) return@mapNotNull null
                val parts = record.split(FIELD_SEP)
                if (parts.size < 4 || parts[0].isBlank() || parts[1].isBlank()) return@mapNotNull null
                val budget = parts[3].toIntOrNull()?.takeIf { it > 0 } ?: return@mapNotNull null
                ShoppingGoal(
                    id = parts[0],
                    title = parts[1],
                    category = parts[2].ifBlank { ShoppingGoalsDemoCatalog.categories.first() },
                    maxBudgetToman = budget,
                    isLocalOnly = true
                )
            }
}

/** Local-only SharedPreferences store. Never uploads goals or budgets to any shop. */
object LocalShoppingGoalsStore {
    private const val PREFS = "baios-shopping-goals"
    private const val KEY_INITIALIZED = "initialized"
    private const val KEY_GOALS = "goals"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun ensureInitialized(context: Context) {
        val p = prefs(context)
        if (!p.getBoolean(KEY_INITIALIZED, false)) {
            p.edit()
                .putBoolean(KEY_INITIALIZED, true)
                .putString(KEY_GOALS, ShoppingGoalsOps.encodeGoals(ShoppingGoalsDemoCatalog.defaultGoals))
                .apply()
        }
    }

    fun goals(context: Context): List<ShoppingGoal> {
        ensureInitialized(context)
        return ShoppingGoalsOps.decodeGoals(prefs(context).getString(KEY_GOALS, null))
    }

    fun addGoal(context: Context, title: String, category: String, rawBudget: String): Boolean {
        val (updated, added) = ShoppingGoalsOps.addGoal(goals(context), title, category, rawBudget)
        if (added) {
            prefs(context).edit().putString(KEY_GOALS, ShoppingGoalsOps.encodeGoals(updated)).apply()
        }
        return added
    }

    fun removeGoal(context: Context, goalId: String): Boolean {
        val (updated, removed) = ShoppingGoalsOps.removeGoal(goals(context), goalId)
        if (removed) {
            prefs(context).edit().putString(KEY_GOALS, ShoppingGoalsOps.encodeGoals(updated)).apply()
        }
        return removed
    }
}
