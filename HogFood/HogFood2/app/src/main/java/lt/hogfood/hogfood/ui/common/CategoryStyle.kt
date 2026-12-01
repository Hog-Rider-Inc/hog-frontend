package lt.hogfood.hogfood.ui.common

import androidx.compose.ui.graphics.Color
import lt.hogfood.hogfood.ui.theme.CategoryBurger
import lt.hogfood.hogfood.ui.theme.CategoryDefault
import lt.hogfood.hogfood.ui.theme.CategoryDessert
import lt.hogfood.hogfood.ui.theme.CategoryPizza
import lt.hogfood.hogfood.ui.theme.CategorySnack
import lt.hogfood.hogfood.ui.theme.CategorySoup
import lt.hogfood.hogfood.ui.theme.CategorySushi

/** Viena taisyklė: jei kategorijos pavadinime yra bent vienas raktažodis – naudojama [color]. */
private data class CategoryColorRule(val keywords: List<String>, val color: Color)

/**
 * Taisyklės tikrinamos iš eilės, laimi pirmoji atitikusi (pvz. "sriub" anksčiau nei "pic").
 * Naujai kategorijai pakanka pridėti eilutę – pačios funkcijos keisti nereikia.
 */
private val categoryColorRules = listOf(
    CategoryColorRule(listOf("sriub"), CategorySoup),
    CategoryColorRule(listOf("pic"), CategoryPizza),
    CategoryColorRule(listOf("desert", "tort", "pyrag"), CategoryDessert),
    CategoryColorRule(listOf("burger", "mėsain"), CategoryBurger),
    CategoryColorRule(listOf("užkand", "salotos"), CategorySnack),
    CategoryColorRule(listOf("suši", "rolin", "nigiri"), CategorySushi),
)

fun getCategoryColor(category: String?): Color {
    val name = category?.lowercase() ?: return CategoryDefault
    return categoryColorRules
        .firstOrNull { rule -> rule.keywords.any { it in name } }
        ?.color
        ?: CategoryDefault
}
