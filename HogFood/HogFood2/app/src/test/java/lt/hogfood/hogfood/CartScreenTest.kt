package lt.hogfood.hogfood

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.performSemanticsAction
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import lt.hogfood.hogfood.data.api.FoodApi
import lt.hogfood.hogfood.data.model.DishDetails
import lt.hogfood.hogfood.data.repository.FoodRepository
import lt.hogfood.hogfood.ui.cart.CartScreen
import lt.hogfood.hogfood.ui.cart.CartViewModel
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Response
import java.util.Locale

/**
 * HW2: CartScreen charakterizacijos (UI) testai, parašyti PRIEŠ ekrano skaidymą (R2).
 * Fiksuoja, ką vartotojas mato ir ką gali paspausti – po pertvarkymo turi likti identiška.
 * Vykdoma JVM aplinkoje per Robolectric: .\gradlew testDebugUnitTest
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp")
class CartScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var foodApi: FoodApi
    private lateinit var viewModel: CartViewModel
    private lateinit var originalLocale: Locale

    private val dish = DishDetails(
        id = 1,
        name = "Cepelinai",
        description = "Tradicinis patiekalas",
        price = 12.90,
        restaurantName = "Gurmanai",
        images = emptyList(),
        categories = listOf("Pagrindiniai"),
        dietaryTags = emptyList()
    )

    @Before
    fun setup() {
        // Kainos formatuojamos pagal sistemos lokalę ("%.2f"), todėl fiksuojame taško skyriklį
        originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.US)
        foodApi = mockk(relaxed = true)
        viewModel = CartViewModel(FoodRepository(foodApi, mockk(), mockk()))
    }

    @After
    fun tearDown() {
        Locale.setDefault(originalLocale)
    }

    // Semantinis paspaudimas kviečia onClick tiesiogiai – Robolectric'e lietimo koordinatės
    // mažiems mygtukams ir dialogo langui nepatikimos
    private fun SemanticsNodeInteraction.click() = performSemanticsAction(SemanticsActions.OnClick)

    private fun showCart() {
        composeRule.setContent { CartScreen(cartViewModel = viewModel) }
    }

    @Test
    fun `empty cart shows empty state and no order button`() {
        showCart()

        composeRule.onNodeWithText("Krepšelis").assertExists()
        composeRule.onNodeWithText("Krepšelis tuščias").assertExists()
        composeRule.onNodeWithText("Pridėk patiekalų iš meniu").assertExists()
        composeRule.onAllNodesWithText("Užsakyti", substring = true).assertCountEquals(0)
    }

    @Test
    fun `cart with items shows item row and item count in header`() {
        viewModel.addToCart(dish, 2)
        showCart()

        composeRule.onNodeWithText("Cepelinai").assertExists()
        composeRule.onNodeWithText("Gurmanai").assertExists()
        composeRule.onNodeWithText("2 prekės").assertExists()
        composeRule.onNodeWithText("2").assertExists()
    }

    @Test
    fun `summary shows subtotal fees and total`() {
        viewModel.addToCart(dish, 2)
        showCart()

        composeRule.onNodeWithText("Užsakymo suvestinė").assertExists()
        // €25.80 rodoma dukart: prekės eilutėje ir tarpinėje sumoje
        composeRule.onAllNodesWithText("€25.80").assertCountEquals(2)
        composeRule.onNodeWithText("€2.99").assertExists()
        composeRule.onNodeWithText("€0.99").assertExists()
        composeRule.onNodeWithText("€29.78").assertExists()
    }

    @Test
    fun `order button shows total with fees`() {
        viewModel.addToCart(dish, 2)
        showCart()

        composeRule.onNodeWithText("Užsakyti · €29.78").assertExists()
    }

    @Test
    fun `plus button increases quantity and totals`() {
        viewModel.addToCart(dish, 1)
        showCart()

        composeRule.onNodeWithContentDescription("Pridėti").click()

        composeRule.onNodeWithText("2 prekės").assertExists()
        composeRule.onNodeWithText("Užsakyti · €29.78").assertExists()
    }

    @Test
    fun `minus button decreases quantity when more than one`() {
        viewModel.addToCart(dish, 3)
        showCart()

        composeRule.onNodeWithText("-").click()

        composeRule.onNodeWithText("2 prekės").assertExists()
    }

    @Test
    fun `minus button does nothing when quantity is one`() {
        viewModel.addToCart(dish, 1)
        showCart()

        composeRule.onNodeWithText("-").click()

        composeRule.onNodeWithText("Cepelinai").assertExists()
        composeRule.onNodeWithText("1 prekės").assertExists()
    }

    @Test
    fun `delete button removes item and shows empty state`() {
        viewModel.addToCart(dish, 1)
        showCart()

        composeRule.onNodeWithContentDescription("Ištrinti").click()

        composeRule.onNodeWithText("Krepšelis tuščias").assertExists()
    }

    @Test
    fun `successful order shows dialog and confirm closes it`() {
        coEvery { foodApi.placeOrder(any(), any()) } returns Response.success(Unit)
        viewModel.addToCart(dish, 2)
        showCart()

        composeRule.onNodeWithText("Užsakyti · €29.78").click()
        composeRule.waitForIdle()

        coVerify(exactly = 1) { foodApi.placeOrder(any(), any()) }
        composeRule.onNodeWithText("Užsakymas pateiktas! 🎉").assertExists()

        composeRule.onNodeWithText("Gerai").click()

        composeRule.onAllNodesWithText("Užsakymas pateiktas! 🎉").assertCountEquals(0)
        composeRule.onNodeWithText("Krepšelis tuščias").assertExists()
    }

    @Test
    fun `rejected order shows error text`() {
        coEvery { foodApi.placeOrder(any(), any()) } returns Response.error(500, "".toResponseBody(null))
        viewModel.addToCart(dish, 1)
        showCart()

        composeRule.onNodeWithText("Užsakyti · €16.88").click()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Klaida: Nepavyko pateikti užsakymo").assertExists()
        composeRule.onNodeWithText("Cepelinai").assertExists()
    }

    @Test
    fun `network error shows error text with doubled prefix`() {
        // Charakterizacija: ViewModel jau prideda "Klaida: ", o ekranas prideda dar kartą.
        // Tai esamas defektas – fiksuojame, kad pertvarkymas jo nepakeistų netyčia.
        coEvery { foodApi.placeOrder(any(), any()) } throws Exception("Serverio klaida")
        viewModel.addToCart(dish, 1)
        showCart()

        composeRule.onNodeWithText("Užsakyti · €16.88").click()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Klaida: Klaida: Serverio klaida").assertExists()
    }
}
