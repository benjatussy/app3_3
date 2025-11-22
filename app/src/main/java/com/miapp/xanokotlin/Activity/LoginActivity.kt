package com.miapp.xanokotlin.Activity

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.miapp.xanokotlin.SessionManager
import com.miapp.xanokotlin.api.ApiService
import com.miapp.xanokotlin.databinding.ActivityLoginBinding
import com.miapp.xanokotlin.model.LoginRequest
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var sessionManager: SessionManager
    private val apiService: ApiService by lazy {
        ApiService.createAuthService()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)

        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            if (email.isNotEmpty() && password.isNotEmpty()) {
                login(email, password)
            } else {
                Toast.makeText(this, "Por favor, complete todos los campos", Toast.LENGTH_SHORT).show()
            }
        }

        binding.tvRegister.setOnClickListener {
            startActivity(Intent(this, CreateUserActivity::class.java))
        }
    }

    private fun login(email: String, password: String) {
        lifecycleScope.launch {
            try {
                val request = LoginRequest(email, password)
                val response = apiService.loginUsuario(request)

                if (response.isSuccessful && response.body() != null) {
                    val loginResponse = response.body()!!

                    // --- COMPROBACIÓN DE USUARIO BLOQUEADO ---
                    if (loginResponse.user.status.equals("bloqueado", ignoreCase = true)) {
                        Toast.makeText(this@LoginActivity, "Tu cuenta ha sido bloqueada.", Toast.LENGTH_LONG).show()
                        return@launch
                    }

                    sessionManager.saveToken(loginResponse.authToken)
                    sessionManager.saveUserId(loginResponse.user.id)
                    sessionManager.saveRole(loginResponse.user.rol ?: "cliente")

                    when (loginResponse.user.rol?.lowercase()) {
                        "admin" -> {
                            val intent = Intent(this@LoginActivity, AdminActivity::class.java)
                            startActivity(intent)
                            finish()
                        }
                        "cliente" -> {
                            val intent = Intent(this@LoginActivity, ProductListActivity::class.java)
                            startActivity(intent)
                            finish()
                        }
                        else -> {
                            Log.e("LoginActivity", "Rol desconocido: ${loginResponse.user.rol}")
                            Toast.makeText(this@LoginActivity, "Rol de usuario no reconocido", Toast.LENGTH_LONG).show()
                        }
                    }

                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e("LoginActivity", "Error en el login: ${response.code()} - $errorBody")
                    Toast.makeText(this@LoginActivity, "Error: Credenciales incorrectas", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e("LoginActivity", "Excepción en el login", e)
                Toast.makeText(this@LoginActivity, "Error de conexión: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}