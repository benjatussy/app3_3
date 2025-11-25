package com.miapp.xanokotlin.Activity

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.miapp.xanokotlin.Adaptador.ProductAdapter
import com.miapp.xanokotlin.SessionManager
import com.miapp.xanokotlin.api.ApiService
import com.miapp.xanokotlin.databinding.ActivityCartBinding
import com.miapp.xanokotlin.model.*
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch

class CartActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCartBinding
    private lateinit var adapter: ProductAdapter
    private lateinit var sessionManager: SessionManager
    private val productService: ApiService by lazy { ApiService.createProductService() }
    private val authService: ApiService by lazy { ApiService.createAuthService() }

    private var cartItems: List<CartItem> = emptyList()
    private var finalCartProducts: List<Product> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCartBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)
        supportActionBar?.title = "Mi Carrito"

        setupRecyclerView()
        loadCartItems()
        setupListeners()
    }

    private fun setupRecyclerView() {
        adapter = ProductAdapter(emptyList())
        binding.rvCartItems.layoutManager = LinearLayoutManager(this)
        binding.rvCartItems.adapter = adapter
    }

    private fun setupListeners() {
        binding.btnFinalPay.setOnClickListener {
            createOrder()
        }
    }

    private fun createOrder() {
        val token = sessionManager.getToken()
        if (token == null) {
            Toast.makeText(this, "Error de autenticación", Toast.LENGTH_SHORT).show()
            return
        }

        if (cartItems.isEmpty()) {
            Toast.makeText(this, "Tu carrito está vacío", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            try {
                val profileResponse = authService.getProfile("Bearer $token")
                if (!profileResponse.isSuccessful || profileResponse.body() == null) {
                    Toast.makeText(this@CartActivity, "No se pudo obtener el perfil del usuario", Toast.LENGTH_LONG).show()
                    return@launch
                }
                val userId = profileResponse.body()!!.id

                // Calculate total price
                val productMap = finalCartProducts.associateBy { it.id }
                val total = cartItems.sumOf { cartItem ->
                    val product = productMap[cartItem.shirtId]
                    (product?.price ?: 0.0) * cartItem.quantity
                }

                val orderRequest = CreateOrderRequest(
                    userId = userId,
                    total = total,
                    status = "pendiente"
                )

                val orderResponse = productService.createOrder("Bearer $token", orderRequest)

                if (orderResponse.isSuccessful) {
                    Toast.makeText(this@CartActivity, "¡Pedido realizado con éxito!", Toast.LENGTH_LONG).show()
                    cartItems = emptyList()
                    finalCartProducts = emptyList()
                    adapter.updateProducts(emptyList())
                    updateTotal()
                } else {
                    val errorBody = orderResponse.errorBody()?.string()
                    Log.e("CartActivity", "Error al crear el pedido: ${orderResponse.code()} - $errorBody")
                    Toast.makeText(this@CartActivity, "Error al crear el pedido", Toast.LENGTH_SHORT).show()
                }

            } catch (e: Exception) {
                Log.e("CartActivity", "Excepción al crear el pedido", e)
                Toast.makeText(this@CartActivity, "Error de conexión: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadCartItems() {
        val token = sessionManager.getToken()
        if (token == null) {
            Toast.makeText(this, "Error: Sesión no válida", Toast.LENGTH_LONG).show()
            return
        }

        lifecycleScope.launch {
            try {
                val cartItemsResponse = productService.getCartItems("Bearer $token")
                if (cartItemsResponse.isSuccessful && cartItemsResponse.body() != null) {
                    cartItems = cartItemsResponse.body()!!

                    if (cartItems.isEmpty()) {
                        Toast.makeText(this@CartActivity, "Tu carrito está vacío", Toast.LENGTH_SHORT).show()
                        finalCartProducts = emptyList()
                        adapter.updateProducts(emptyList())
                        updateTotal()
                        return@launch
                    }

                    val productDetailsJobs = cartItems.map { cartItem ->
                        async { productService.getProduct(cartItem.shirtId) }
                    }

                    val productDetailResponses = productDetailsJobs.awaitAll()

                    finalCartProducts = productDetailResponses.mapNotNull { response ->
                        if (response.isSuccessful) response.body() else null
                    }

                    adapter.updateProducts(finalCartProducts)
                    updateTotal()

                } else {
                    val errorBody = cartItemsResponse.errorBody()?.string()
                    Log.e("CartActivity", "Error al cargar el carrito: ${cartItemsResponse.code()} - $errorBody")
                    Toast.makeText(this@CartActivity, "Error al cargar el carrito", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e("CartActivity", "Excepción al cargar el carrito", e)
                Toast.makeText(this@CartActivity, "Error de conexión: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateTotal() {
        var total = 0.0
        if (cartItems.isNotEmpty() && finalCartProducts.isNotEmpty()) {
            val productMap = finalCartProducts.associateBy { it.id }
            total = cartItems.sumOf { cartItem ->
                val product = productMap[cartItem.shirtId]
                (product?.price ?: 0.0) * cartItem.quantity
            }
        }
        binding.tvTotalPrice.text = "$${String.format("%.2f", total)}"
    }
}