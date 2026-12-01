package lt.hogfood.hogfood.data.repository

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
import lt.hogfood.hogfood.data.model.OrderRequest
import lt.hogfood.hogfood.data.model.OrderedMenuItem
import lt.hogfood.hogfood.data.model.RecommendationItem

/**
 * API klientai perduodami per konstruktorių (priklausomybių injekcija), todėl testuose
 * galima paduoti netikrus klientus. Numatytosios reikšmės palieka esamus kvietimus nepakeistus.
 */
class FoodRepository(
    private val foodApi: FoodApi = RetrofitClient.foodApi,
    private val recommendApi: RecommendApi = RetrofitClient.recommendApi,
    private val interactionApi: InteractionApi = RetrofitClient.interactionApi
) {

    private var mockSwipeIndex = 0

    suspend fun getAllDishes(): Result<List<FoodItem>> =
        fetchListOrFallback({ foodApi.searchDishes().body() }) { mockFoodItems }

    suspend fun searchDishes(
        query: String = "",
        category: String? = null,
        dietary: String? = null
    ): Result<List<FoodItem>> =
        fetchListOrFallback({ foodApi.searchDishes(query = query, category = category, dietary = dietary).body() }) {
            filterMock(query, category, dietary)
        }

    suspend fun getCategories(): Result<List<Category>> =
        fetchListOrFallback({ foodApi.getCategories().body() }) { mockCategories }

    suspend fun getDietaryTags(): Result<List<DietaryTag>> =
        fetchListOrFallback({ foodApi.getDietaryTags().body() }) { mockDietaryTags }

    suspend fun getDishById(id: Int): Result<DishDetails> =
        fetchOrFallback({ foodApi.getDishById(id).body() }) { mockDishDetails(id) }

    suspend fun getRecommendations(): Result<List<RecommendationItem>> =
        fetchListOrFallback({ recommendApi.getRecommendations().body() }) { mockRecommendations }

    suspend fun getInteractionItem(): Result<RecommendationItem?> =
        fetchOrFallback({ interactionApi.getInteractionItem().body() }) { mockSwipeItem() }

    suspend fun likeItem(itemId: Int): Result<Unit> =
        sendSwipe { interactionApi.likeItem(itemId = itemId) }

    suspend fun dislikeItem(itemId: Int): Result<Unit> =
        sendSwipe { interactionApi.dislikeItem(itemId = itemId) }

    suspend fun getOrders(clientId: Int): Result<List<Order>> =
        fetchListOrFallback({ foodApi.getOrders(clientId).body() }) { mockOrders }

    /**
     * Pateikia užsakymą. Sėkmė – Result.success; serverio atmetimas – [OrderRejectedException];
     * tinklo klaida – ta pati išimtis, kurią išmetė API klientas.
     */
    suspend fun placeOrder(userId: Int, items: List<CartItem>): Result<Unit> = runCatching {
        val request = OrderRequest(
            orderedMenuItems = items.map { OrderedMenuItem(id = it.dishId, quantity = it.quantity) }
        )
        val response = foodApi.placeOrder(userId = userId, request = request)
        if (!response.isSuccessful) throw OrderRejectedException(response.code())
    }

    // ----- Bendra atsarginių duomenų logika (anksčiau kartota kiekviename metode) -----

    /** API atsakymas; jei jo nėra (null) arba įvyko klaida – atsarginiai (mock) duomenys. */
    private suspend fun <T> fetchOrFallback(call: suspend () -> T?, fallback: () -> T): Result<T> =
        runCatching { call() ?: fallback() }.recoverCatching { fallback() }

    /** Tas pats sąrašams: tuščias sąrašas taip pat reiškia „duomenų nėra“. */
    private suspend fun <T> fetchListOrFallback(
        call: suspend () -> List<T>?,
        fallback: () -> List<T>
    ): Result<List<T>> = fetchOrFallback({ call()?.takeIf { it.isNotEmpty() } }, fallback)

    /** Swipe siunčiamas į API, bet nepriklausomai nuo atsakymo pereinama prie kito mock elemento. */
    private suspend fun sendSwipe(call: suspend () -> Unit): Result<Unit> {
        runCatching { call() }
        mockSwipeIndex++
        return Result.success(Unit)
    }

    private fun filterMock(query: String, category: String?, dietary: String?): List<FoodItem> {
        return mockFoodItems.filter { item ->
            val matchesQuery = query.isBlank() ||
                    item.name.contains(query, ignoreCase = true) ||
                    item.restaurantName.contains(query, ignoreCase = true)
            val matchesCategory = category == null ||
                    item.categories.any { it.title.equals(category, ignoreCase = true) }
            val matchesDiet = dietary == null ||
                    item.dietaryTags.any { it.title.equals(dietary, ignoreCase = true) }
            matchesQuery && matchesCategory && matchesDiet
        }
    }

    /** Nežinomam id grąžinamas pirmas mock patiekalas (kaip ir anksčiau). */
    private fun mockDishDetails(id: Int): DishDetails =
        (mockFoodItems.find { it.id == id } ?: mockFoodItems.first()).toDetails()

    private fun mockSwipeItem(): RecommendationItem? =
        mockRecommendations.getOrNull(mockSwipeIndex)
}

/** Serveris atsakė, bet užsakymo nepriėmė (ne 2xx HTTP kodas). */
class OrderRejectedException(val httpCode: Int) : Exception("Užsakymas atmestas, HTTP $httpCode")

private fun FoodItem.toDetails() = DishDetails(
    id = id,
    name = name,
    description = "Puikus patiekalas iš ${restaurantName}. Paruoštas iš šviežių ingredientų.",
    price = price,
    restaurantName = restaurantName,
    images = if (imageUrl != null) listOf(imageUrl) else emptyList(),
    categories = categories.map { it.title },
    dietaryTags = dietaryTags.map { it.title }
)
