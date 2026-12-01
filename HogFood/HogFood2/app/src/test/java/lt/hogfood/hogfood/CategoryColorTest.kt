package lt.hogfood.hogfood

import androidx.compose.ui.graphics.Color
import lt.hogfood.hogfood.ui.common.getCategoryColor
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * HW2: charakterizacijos testai getCategoryColor() funkcijai.
 * CC = 14 (McCabe), todėl kiekvienam keliui – po testą (14),
 * plius 2 testai elgsenai, kurią pertvarkymas galėtų sugadinti (raidžių dydis ir tikrinimo eilė).
 */
class CategoryColorTest {

    private val defaultColor = Color(0xFF7F77DD)
    private val soupColor = Color(0xFF1D9E75)
    private val pizzaColor = Color(0xFF185FA5)
    private val dessertColor = Color(0xFFD4537E)
    private val burgerColor = Color(0xFFD85A30)
    private val snackColor = Color(0xFFBA7517)
    private val sushiColor = Color(0xFF2196A6)

    @Test
    fun `null category returns default color`() {
        assertEquals(defaultColor, getCategoryColor(null))
    }

    @Test
    fun `soup category returns soup color`() {
        assertEquals(soupColor, getCategoryColor("Sriubos"))
    }

    @Test
    fun `pizza category returns pizza color`() {
        assertEquals(pizzaColor, getCategoryColor("Picos"))
    }

    @Test
    fun `dessert category returns dessert color`() {
        assertEquals(dessertColor, getCategoryColor("Desertai"))
    }

    @Test
    fun `cake category returns dessert color`() {
        assertEquals(dessertColor, getCategoryColor("Tortai"))
    }

    @Test
    fun `pie category returns dessert color`() {
        assertEquals(dessertColor, getCategoryColor("Pyragai"))
    }

    @Test
    fun `burger category returns burger color`() {
        assertEquals(burgerColor, getCategoryColor("Burgeriai"))
    }

    @Test
    fun `mesainis category returns burger color`() {
        assertEquals(burgerColor, getCategoryColor("Mėsainiai"))
    }

    @Test
    fun `snack category returns snack color`() {
        assertEquals(snackColor, getCategoryColor("Užkandžiai"))
    }

    @Test
    fun `salad category returns snack color`() {
        assertEquals(snackColor, getCategoryColor("Salotos"))
    }

    @Test
    fun `sushi category returns sushi color`() {
        assertEquals(sushiColor, getCategoryColor("Suši"))
    }

    @Test
    fun `roll category returns sushi color`() {
        assertEquals(sushiColor, getCategoryColor("Rolinai"))
    }

    @Test
    fun `nigiri category returns sushi color`() {
        assertEquals(sushiColor, getCategoryColor("Nigiri"))
    }

    @Test
    fun `unknown category returns default color`() {
        assertEquals(defaultColor, getCategoryColor("Gėrimai"))
    }

    @Test
    fun `matching ignores letter case`() {
        assertEquals(soupColor, getCategoryColor("SRIUBOS"))
    }

    @Test
    fun `first matching rule wins when several keywords match`() {
        // "sriub" tikrinama anksčiau nei "pic" – pertvarkius tvarka turi išlikti
        assertEquals(soupColor, getCategoryColor("Sriuba su picos padažu"))
    }
}
