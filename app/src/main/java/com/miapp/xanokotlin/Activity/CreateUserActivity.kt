package com.miapp.xanokotlin.Activity

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.miapp.xanokotlin.api.ApiService
import com.miapp.xanokotlin.databinding.ActivityCreateUserBinding
import com.miapp.xanokotlin.model.RegistroRequest
import kotlinx.coroutines.launch

class CreateUserActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCreateUserBinding
    private val apiService: ApiService by lazy {
        ApiService.createAuthService()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCreateUserBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.title = "Crear Nuevo Usuario"

        binding.btnCreateUser.setOnClickListener {
            createUser()
        }
    }

    private fun createUser() {
        val name = binding.etNewUserName.text.toString().trim()
        val email = binding.etNewUserEmail.text.toString().trim()
        val password = binding.etNewUserPassword.text.toString().trim()

        if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Por favor, complete todos los campos", Toast.LENGTH_SHORT).show()
            return
        }

        // CORRECCIÓN DEFINITIVA: Añadiendo el rol que faltaba
        val request = RegistroRequest(name, email, password, "cliente")

        lifecycleScope.launch {
            try {
                val response = apiService.registrarUsuario(request)
                if (response.isSuccessful) {
                    Toast.makeText(this@CreateUserActivity, "Usuario creado exitosamente", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    val errorBody = response.errorBody()?.string()
                    Toast.makeText(this@CreateUserActivity, "Error al crear usuario: ${response.code()} - $errorBody", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@CreateUserActivity, "Error de conexión: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}