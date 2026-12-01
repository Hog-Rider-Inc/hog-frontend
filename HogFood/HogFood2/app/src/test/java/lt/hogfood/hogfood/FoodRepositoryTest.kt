package lt.hogfood.hogfood

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.test.runTest
import lt.hogfood.hogfood.data.api.FoodApi
import lt.hogfood.hogfood.data.api.InteractionApi
import lt.hogfood.hogfood.data.api.RecommendApi
import lt.hogfood.hogfood.data.api.RetrofitClient
import lt.hogfood.hogfood.data.mock.mockCategories
import lt.hogfood.hogfood.data.mock.mockDietaryTags
import lt.hogfood.hogfood.data.mock.mockFoodItems
import lt.hogfood.hogfood.data.mock.mockOrders
import lt.hogfood.hogfood.data.mock.mockRecommendations
import lt.hogfood.hogfood.data.model.CartItem
import lt.hogfood.hogfood.data.model.Category
import lt.hogfood.hogfood.data.model.DietaryTag
import lt.hogfood.hogfood.data.model.DishDetails
import lt.hogfood.hogfood.data.model.FoodItem
import lt.hogfood.hogfood.data.model.Order
import lt.hogfood.hogfood.data.model.RecommendationItem
import lt.hogfood.hogfood.data.repository.FoodRepository
import lt.hogfood.hogfood.data.repository.OrderRejectedException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import io.mockk.coVerify
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

/**
 * HW2: charakterizacijos testai FoodRepository klasei (prieš pertvarkymą jos padengimas buvo 0 %).
 * Kiekvienam metodui tikrinami trys keliai: API grąžina duomenis, API grąžina tuščią atsakymą,
 * API išmeta klaidą (tada naudojami mock duomenys).
 * RetrofitClient pakeičiamas mockkObject, kad FoodRepository nesikreiptų į tinklą.
 */
class FoodRepositoryTest {

    private lateinit var foodApi: FoodApi
    private lateinit var recommendApi: RecommendApi
    private lateinit var interactionApi: InteractionApi
    private lateinit var repository: FoodRepository

    private val apiDish = FoodItem(id = 100, name = "API patiekalas", restaurantName = "API restoranas")
    private val apiRecommendation = RecommendationItem(menu_item_id = 100, title = "API rekomendacija")

    @Before
    fun setup() {
        foodApi = mockk()
        recommendApi = mockk()
        interactionApi = mockk()
        mockkObject(RetrofitClient)
        every { RetrofitClient.foodApi } returns foodApi
        every { RetrofitClient.recommendApi } returns recommendApi
        every { RetrofitClient.interactionApi } returns interactionApi
        repository = FoodRepository()
    }

    @After
    fun tearDown() {
        unmockkObject(RetrofitClient)
    }

    // ---------- getAllDishes ----------

    @Test
    fun `getAllDishes returns API data when API responds with dishes`() = runTest {
        coEvery { foodApi.searchDishes(any(), any(), any()) } returns Response.success(listOf(apiDish))

        assertEquals(listOf(apiDish), repository.getAllDishes().getOrThrow())
    }

    @Test
    fun `getAllDishes falls back to mock data when API returns empty list`() = runTest {
        coEvery { foodApi.searchDishes(any(), any(), any()) } returns Response.success(emptyList())

        assertEquals(mockFoodItems, repository.getAllDishes().getOrThrow())
    }

    @Test
    fun `getAllDishes falls back to mock data when API fails`() = runTest {
        coEvery { foodApi.searchDishes(any(), any(), any()) } throws IOException("offline")

        assertEquals(mockFoodItems, repository.getAllDishes().getOrThrow())
    }

    // ---------- searchDishes ----------

    @Test
    fun `searchDishes returns API data when API responds with dishes`() = runTest {
        coEvery { foodApi.searchDishes("cep", null, null) } returns Response.success(listOf(apiDish))

        assertEquals(listOf(apiDish), repository.searchDishes(query = "cep").getOrThrow())
    }

    @Test
    fun `searchDishes filters mock data by name or restaurant when API fails`() = runTest {
        coEvery { foodApi.searchDishes(any(), any(), any()) } throws IOException("offline")

        val result = repository.searchDishes(query = "gurmanai").getOrThrow()

        assertTrue(result.isNotEmpty())
        assertTrue(result.all {
            it.name.contains("gurmanai", ignoreCase = true) ||
                it.restaurantName.contains("gurmanai", ignoreCase = true)
        })
    }

    @Test
    fun `searchDishes filters mock data by category when API returns empty list`() = runTest {
        coEvery { foodApi.searchDishes(any(), any(), any()) } returns Response.success(emptyList())

        val result = repository.searchDishes(category = "sriubos").getOrThrow()

        assertTrue(result.isNotEmpty())
        assertTrue(result.all { item -> item.categories.any { it.title.equals("Sriubos", ignoreCase = true) } })
    }

    @Test
    fun `searchDishes filters mock data by dietary tag when API fails`() = runTest {
        coEvery { foodApi.searchDishes(any(), any(), any()) } throws IOException("offline")

        val result = repository.searchDishes(dietary = "veganiška").getOrThrow()

        assertTrue(result.isNotEmpty())
        assertTrue(result.all { item -> item.dietaryTags.any { it.title.equals("Veganiška", ignoreCase = true) } })
    }

    @Test
    fun `searchDishes with blank query and no filters returns all mock dishes`() = runTest {
        coEvery { foodApi.searchDishes(any(), any(), any()) } throws IOException("offline")

        assertEquals(mockFoodItems, repository.searchDishes().getOrThrow())
    }

    @Test
    fun `searchDishes with no matches returns empty list`() = runTest {
        coEvery { foodApi.searchDishes(any(), any(), any()) } throws IOException("offline")

        assertTrue(repository.searchDishes(query = "neegzistuojantis patiekalas").getOrThrow().isEmpty())
    }

    // ---------- getCategories / getDietaryTags ----------

    @Test
    fun `getCategories returns API data when available`() = runTest {
        val categories = listOf(Category(99, "API kategorija"))
        coEvery { foodApi.getCategories() } returns Response.success(categories)

        assertEquals(categories, repository.getCategories().getOrThrow())
    }

    @Test
    fun `getCategories falls back to mock data when API returns empty list`() = runTest {
        coEvery { foodApi.getCategories() } returns Response.success(emptyList())

        assertEquals(mockCategories, repository.getCategories().getOrThrow())
    }

    @Test
    fun `getCategories falls back to mock data when API fails`() = runTest {
        coEvery { foodApi.getCategories() } throws IOException("offline")

        assertEquals(mockCategories, repository.getCategories().getOrThrow())
    }

    @Test
    fun `getDietaryTags returns API data when available`() = runTest {
        val tags = listOf(DietaryTag(99, "API žyma"))
        coEvery { foodApi.getDietaryTags() } returns Response.success(tags)

        assertEquals(tags, repository.getDietaryTags().getOrThrow())
    }

    @Test
    fun `getDietaryTags falls back to mock data when API returns empty list`() = runTest {
        coEvery { foodApi.getDietaryTags() } returns Response.success(emptyList())

        assertEquals(mockDietaryTags, repository.getDietaryTags().getOrThrow())
    }

    @Test
    fun `getDietaryTags falls back to mock data when API fails`() = runTest {
        coEvery { foodApi.getDietaryTags() } throws IOException("offline")

        assertEquals(mockDietaryTags, repository.getDietaryTags().getOrThrow())
    }

    // ---------- getDishById ----------

    @Test
    fun `getDishById returns API dish when available`() = runTest {
        val dish = DishDetails(id = 5, name = "API patiekalas")
        coEvery { foodApi.getDishById(5) } returns Response.success(dish)

        assertEquals(dish, repository.getDishById(5).getOrThrow())
    }

    @Test
    fun `getDishById builds dish from mock data when API body is empty`() = runTest {
        coEvery { foodApi.getDishById(2) } returns Response.success(null)

        val result = repository.getDishById(2).getOrThrow()

        assertEquals(2, result.id)
        assertEquals(mockFoodItems.first { it.id == 2 }.name, result.name)
    }

    @Test
    fun `getDishById builds dish from mock data when API fails`() = runTest {
        coEvery { foodApi.getDishById(3) } throws IOException("offline")

        val result = repository.getDishById(3).getOrThrow()

        assertEquals(3, result.id)
        assertEquals(mockFoodItems.first { it.id == 3 }.restaurantName, result.restaurantName)
    }

    @Test
    fun `getDishById falls back to first mock dish for unknown id`() = runTest {
        coEvery { foodApi.getDishById(any()) } returns Response.success(null)

        assertEquals(mockFoodItems.first().id, repository.getDishById(9999).getOrThrow().id)
    }

    @Test
    fun `mock dish details contain categories dietary tags and images`() = runTest {
        coEvery { foodApi.getDishById(any()) } throws IOException("offline")
        val source = mockFoodItems.first { it.id == 2 }

        val result = repository.getDishById(2).getOrThrow()

        assertEquals(source.categories.map { it.title }, result.categories)
        assertEquals(source.dietaryTags.map { it.title }, result.dietaryTags)
        assertEquals(source.price, result.price, 0.001)
        assertEquals(source.imageUrl?.let { listOf(it) } ?: emptyList<String>(), result.images)
    }

    // ---------- getRecommendations ----------

    @Test
    fun `getRecommendations returns API data when available`() = runTest {
        coEvery { recommendApi.getRecommendations(any(), any()) } returns Response.success(listOf(apiRecommendation))

        assertEquals(listOf(apiRecommendation), repository.getRecommendations().getOrThrow())
    }

    @Test
    fun `getRecommendations falls back to mock data when API returns empty list`() = runTest {
        coEvery { recommendApi.getRecommendations(any(), any()) } returns Response.success(emptyList())

        assertEquals(mockRecommendations, repository.getRecommendations().getOrThrow())
    }

    @Test
    fun `getRecommendations falls back to mock data when API fails`() = runTest {
        coEvery { recommendApi.getRecommendations(any(), any()) } throws IOException("offline")

        assertEquals(mockRecommendations, repository.getRecommendations().getOrThrow())
    }

    // ---------- swipe: getInteractionItem / likeItem / dislikeItem ----------

    @Test
    fun `getInteractionItem returns API item when available`() = runTest {
        coEvery { interactionApi.getInteractionItem(any(), any()) } returns Response.success(apiRecommendation)

        assertEquals(apiRecommendation, repository.getInteractionItem().getOrThrow())
    }

    @Test
    fun `getInteractionItem returns first mock item when API fails`() = runTest {
        coEvery { interactionApi.getInteractionItem(any(), any()) } throws IOException("offline")

        assertEquals(mockRecommendations[0], repository.getInteractionItem().getOrThrow())
    }

    @Test
    fun `getInteractionItem returns mock item when API body is empty`() = runTest {
        coEvery { interactionApi.getInteractionItem(any(), any()) } returns Response.success(null)

        assertEquals(mockRecommendations[0], repository.getInteractionItem().getOrThrow())
    }

    @Test
    fun `like and dislike move to next mock item even when API fails`() = runTest {
        coEvery { interactionApi.getInteractionItem(any(), any()) } throws IOException("offline")
        coEvery { interactionApi.likeItem(any(), any(), any()) } throws IOException("offline")
        coEvery { interactionApi.dislikeItem(any(), any(), any()) } throws IOException("offline")

        assertTrue(repository.likeItem(1).isSuccess)
        assertEquals(mockRecommendations[1], repository.getInteractionItem().getOrThrow())

        assertTrue(repository.dislikeItem(2).isSuccess)
        assertEquals(mockRecommendations[2], repository.getInteractionItem().getOrThrow())
    }

    @Test
    fun `like and dislike succeed when API succeeds`() = runTest {
        coEvery { interactionApi.likeItem(any(), any(), any()) } returns Response.success(Unit)
        coEvery { interactionApi.dislikeItem(any(), any(), any()) } returns Response.success(Unit)
        coEvery { interactionApi.getInteractionItem(any(), any()) } throws IOException("offline")

        assertTrue(repository.likeItem(1).isSuccess)
        assertTrue(repository.dislikeItem(2).isSuccess)
        assertEquals(mockRecommendations[2], repository.getInteractionItem().getOrThrow())
    }

    @Test
    fun `getInteractionItem returns null when all mock items are used`() = runTest {
        coEvery { interactionApi.getInteractionItem(any(), any()) } throws IOException("offline")
        coEvery { interactionApi.likeItem(any(), any(), any()) } throws IOException("offline")

        repeat(mockRecommendations.size) { repository.likeItem(it) }

        assertNull(repository.getInteractionItem().getOrThrow())
    }

    // ---------- getOrders ----------

    @Test
    fun `getOrders returns API orders when available`() = runTest {
        val orders = listOf(Order(id = 42, status = "Pristatyta"))
        coEvery { foodApi.getOrders(7) } returns Response.success(orders)

        assertEquals(orders, repository.getOrders(7).getOrThrow())
    }

    @Test
    fun `getOrders falls back to mock orders when API returns empty list`() = runTest {
        coEvery { foodApi.getOrders(any()) } returns Response.success(emptyList())

        assertEquals(mockOrders, repository.getOrders(1).getOrThrow())
    }

    @Test
    fun `getOrders falls back to mock orders when API fails`() = runTest {
        coEvery { foodApi.getOrders(any()) } throws IOException("offline")

        assertEquals(mockOrders, repository.getOrders(1).getOrThrow())
    }

    // ---------- placeOrder (HW2 R4: perkelta iš CartViewModel) ----------

    private val cartItems = listOf(
        CartItem(dishId = 1, name = "Cepelinai", restaurantName = "Gurmanai", price = 12.90, imageUrl = null, quantity = 2)
    )

    @Test
    fun `placeOrder sends dish ids and quantities and succeeds on 2xx`() = runTest {
        coEvery { foodApi.placeOrder(any(), any()) } returns Response.success(Unit)

        assertTrue(repository.placeOrder(userId = 1, items = cartItems).isSuccess)
        coVerify {
            foodApi.placeOrder(
                userId = 1,
                request = match { it.orderedMenuItems.single().let { m -> m.id == 1 && m.quantity == 2 } }
            )
        }
    }

    @Test
    fun `placeOrder fails with OrderRejectedException on non-2xx response`() = runTest {
        coEvery { foodApi.placeOrder(any(), any()) } returns Response.error(500, "".toResponseBody(null))

        val error = repository.placeOrder(userId = 1, items = cartItems).exceptionOrNull()

        assertTrue(error is OrderRejectedException)
        assertEquals(500, (error as OrderRejectedException).httpCode)
    }

    @Test
    fun `placeOrder fails with original exception when API throws`() = runTest {
        coEvery { foodApi.placeOrder(any(), any()) } throws IOException("offline")

        val error = repository.placeOrder(userId = 1, items = cartItems).exceptionOrNull()

        assertTrue(error is IOException)
    }
}
