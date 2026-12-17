package com.example.productcatalog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class Product(
    val id: Int,
    val name: String,
    val description: String,
    val price: Int,
    val emoji: String
)

private val sampleProducts = listOf(
    Product(1, "Смартфон", "Современный смартфон с ярким экраном, хорошей камерой и быстрой работой.", 25000, "📱"),
    Product(2, "Наушники", "Беспроводные наушники с чистым звуком и удобной посадкой.", 4500, "🎧"),
    Product(3, "Планшет", "Универсальный планшет для работы, обучения и развлечений.", 18000, "📟"),
    Product(4, "Ноутбук", "Ноутбук для учёбы, работы и повседневных задач.", 55000, "💻"),
    Product(5, "Умные часы", "Умные часы для контроля активности и уведомлений.", 7990, "⌚"),
    Product(6, "Фотоаппарат", "Компактный фотоаппарат для ярких снимков и путешествий.", 32900, "📷")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ProductCatalogApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductCatalogApp() {
    val favorites = remember { mutableStateListOf<Int>() }
    val cart = remember { mutableStateMapOf<Int, Int>() }
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var currentScreen by remember { mutableStateOf("catalog") }

    fun addToCart(product: Product) {
        cart[product.id] = (cart[product.id] ?: 0) + 1
    }
    fun goBack() {
        when {
            selectedProduct != null -> selectedProduct = null
            currentScreen != "catalog" -> currentScreen = "catalog"
        }
    }

    BackHandler(enabled = selectedProduct != null || currentScreen != "catalog") { goBack() }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF315CBA),
            secondary = Color(0xFF64748B),
            background = Color(0xFFF5F7FB),
            surface = Color.White
        )
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(selectedProduct?.name ?: when (currentScreen) {
                        "favorites" -> "Избранное"
                        "cart" -> "Корзина"
                        else -> "Каталог товаров"
                    }, fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        if (selectedProduct != null || currentScreen != "catalog") {
                            IconButton(onClick = { goBack() }) {
                                Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
                            }
                        }
                    },
                    actions = {
                        if (selectedProduct == null) {
                            IconButton(onClick = { currentScreen = "favorites" }) {
                                Icon(Icons.Default.Favorite, contentDescription = "Избранное")
                            }
                            IconButton(onClick = { currentScreen = "cart" }) {
                                BadgedBox(badge = {
                                    if (cart.values.sum() > 0) Badge { Text(cart.values.sum().toString()) }
                                }) {
                                    Icon(Icons.Default.ShoppingCart, contentDescription = "Корзина")
                                }
                            }
                        }
                    }
                )
            },
            containerColor = Color(0xFFF5F7FB)
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when {
                    selectedProduct != null -> ProductDetailScreen(
                        product = selectedProduct!!,
                        isFavorite = favorites.contains(selectedProduct!!.id),
                        onFavorite = {
                            val id = selectedProduct!!.id
                            if (favorites.contains(id)) favorites.remove(id) else favorites.add(id)
                        },
                        onAddToCart = { addToCart(selectedProduct!!) }
                    )
                    currentScreen == "favorites" -> ProductListScreen(
                        products = sampleProducts.filter { favorites.contains(it.id) },
                        favorites = favorites,
                        onProductClick = { selectedProduct = it },
                        onFavoriteClick = { id -> favorites.remove(id) },
                        onAddToCart = { addToCart(it) },
                        emptyText = "Пока нет избранных товаров"
                    )
                    currentScreen == "cart" -> CartScreen(
                        products = sampleProducts,
                        cart = cart,
                        onIncrease = { id -> cart[id] = (cart[id] ?: 0) + 1 },
                        onDecrease = { id ->
                            val count = cart[id] ?: 0
                            if (count <= 1) cart.remove(id) else cart[id] = count - 1
                        },
                        onRemove = { cart.remove(it) }
                    )
                    else -> CatalogScreen(
                        products = sampleProducts,
                        favorites = favorites,
                        onProductClick = { selectedProduct = it },
                        onFavoriteClick = { id ->
                            if (favorites.contains(id)) favorites.remove(id) else favorites.add(id)
                        },
                        onAddToCart = { addToCart(it) }
                    )
                }
            }
        }
    }
}

@Composable
fun CatalogScreen(
    products: List<Product>,
    favorites: List<Int>,
    onProductClick: (Product) -> Unit,
    onFavoriteClick: (Int) -> Unit,
    onAddToCart: (Product) -> Unit
) {
    var searchText by remember { mutableStateOf("") }
    var sortAscending by remember { mutableStateOf(true) }
    val filtered = products.filter { it.name.contains(searchText, ignoreCase = true) }
        .let { if (sortAscending) it.sortedBy(Product::price) else it.sortedByDescending(Product::price) }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp)
                .background(Color.White, RoundedCornerShape(14.dp)).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Search, contentDescription = null, tint = Color.Gray)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                if (searchText.isEmpty()) Text("Поиск товаров", color = Color.Gray)
                BasicTextField(value = searchText, onValueChange = { searchText = it }, singleLine = true)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { sortAscending = !sortAscending }) {
                Text(if (sortAscending) "Цена: сначала дешевле ↑" else "Цена: сначала дороже ↓")
            }
        }
        if (filtered.isEmpty()) {
            EmptyState("Ничего не найдено")
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { product ->
                    ProductCard(
                        product = product,
                        isFavorite = favorites.contains(product.id),
                        onClick = { onProductClick(product) },
                        onFavorite = { onFavoriteClick(product.id) },
                        onAdd = { onAddToCart(product) }
                    )
                }
            }
        }
    }
}

@Composable
fun ProductListScreen(
    products: List<Product>,
    favorites: List<Int>,
    onProductClick: (Product) -> Unit,
    onFavoriteClick: (Int) -> Unit,
    onAddToCart: (Product) -> Unit,
    emptyText: String
) {
    if (products.isEmpty()) {
        EmptyState(emptyText)
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(products, key = { it.id }) { product ->
                Row(
                    Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(18.dp))
                        .clickable { onProductClick(product) }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(product.emoji, fontSize = 38.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(product.name, fontWeight = FontWeight.SemiBold)
                        Text("${product.price} ₽", color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { onFavoriteClick(product.id) }) {
                        Icon(Icons.Default.Favorite, contentDescription = "Убрать из избранного", tint = Color(0xFFE34D68))
                    }
                    IconButton(onClick = { onAddToCart(product) }) {
                        Icon(Icons.Default.AddShoppingCart, contentDescription = "В корзину")
                    }
                }
            }
        }
    }
}

@Composable
fun ProductCard(
    product: Product,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onFavorite: () -> Unit,
    onAdd: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(12.dp)) {
            Box(
                Modifier.fillMaxWidth().height(112.dp)
                    .background(Color(0xFFF0F4FA), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) { Text(product.emoji, fontSize = 54.sp) }
            Spacer(Modifier.height(10.dp))
            Text(product.name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, maxLines = 1)
            Text("${product.price} ₽", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                IconButton(onClick = onFavorite) {
                    Icon(
                        if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Избранное",
                        tint = if (isFavorite) Color(0xFFE34D68) else Color.Gray
                    )
                }
                IconButton(onClick = onAdd) {
                    Icon(Icons.Default.AddShoppingCart, contentDescription = "Добавить в корзину")
                }
            }
        }
    }
}

@Composable
fun ProductDetailScreen(
    product: Product,
    isFavorite: Boolean,
    onFavorite: () -> Unit,
    onAddToCart: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.fillMaxWidth().height(240.dp)
                .background(Color.White, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) { Text(product.emoji, fontSize = 110.sp) }
        Spacer(Modifier.height(20.dp))
        Text(product.name, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text("${product.price} ₽", fontSize = 22.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        Text(product.description, fontSize = 16.sp, lineHeight = 24.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Button(onClick = onAddToCart, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.AddShoppingCart, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Добавить в корзину")
        }
        OutlinedButton(onClick = onFavorite, modifier = Modifier.fillMaxWidth()) {
            Icon(if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (isFavorite) "Убрать из избранного" else "В избранное")
        }
    }
}

@Composable
fun CartScreen(
    products: List<Product>,
    cart: SnapshotStateMap<Int, Int>,
    onIncrease: (Int) -> Unit,
    onDecrease: (Int) -> Unit,
    onRemove: (Int) -> Unit
) {
    val cartProducts = products.filter { cart.containsKey(it.id) }
    val total = cartProducts.sumOf { it.price * (cart[it.id] ?: 0) }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        if (cartProducts.isEmpty()) {
            EmptyState("Корзина пока пуста")
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(cartProducts, key = { it.id }) { product ->
                    Row(
                        Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(16.dp)).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(product.emoji, fontSize = 34.sp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(product.name, fontWeight = FontWeight.SemiBold)
                            Text("${product.price} ₽ за шт.")
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onDecrease(product.id) }) { Icon(Icons.Default.Remove, contentDescription = "Уменьшить") }
                                Text((cart[product.id] ?: 0).toString(), fontWeight = FontWeight.Bold)
                                IconButton(onClick = { onIncrease(product.id) }) { Icon(Icons.Default.Add, contentDescription = "Увеличить") }
                            }
                        }
                        TextButton(onClick = { onRemove(product.id) }) { Text("Удалить") }
                    }
                }
            }
            Divider(Modifier.padding(vertical = 12.dp))
            Text("Итого: $total ₽", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Button(onClick = { cart.clear() }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                Text("Оформить заказ")
            }
        }
    }
}

@Composable
fun EmptyState(message: String) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(message, color = Color.Gray, fontSize = 18.sp, textAlign = TextAlign.Center)
    }
}
