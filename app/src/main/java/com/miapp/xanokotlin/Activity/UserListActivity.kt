package com.miapp.xanokotlin.Activity

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.miapp.xanokotlin.Adaptador.UserAdapter
import com.miapp.xanokotlin.SessionManager
import com.miapp.xanokotlin.api.ApiService
import com.miapp.xanokotlin.databinding.ActivityUserListBinding
import com.miapp.xanokotlin.model.User
import kotlinx.coroutines.launch

class UserListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityUserListBinding
    private lateinit var userAdapter: UserAdapter
    private lateinit var sessionManager: SessionManager

    // Usamos el product service porque el endpoint /user está ahí
    private val apiService by lazy { ApiService.createProductService() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityUserListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.title = "Gestionar Usuarios"

        sessionManager = SessionManager(this)
        setupRecyclerView()
        loadUsers()

        binding.fabAddUser.setOnClickListener {
            startActivity(Intent(this, CreateUserActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        loadUsers()
    }

    private fun setupRecyclerView() {
        userAdapter = UserAdapter(
            emptyList(),
            onEditClick = { user ->
                val intent = Intent(this, UserEditActivity::class.java).apply {
                    putExtra("USER_TO_EDIT", user)
                }
                startActivity(intent)
            },
            onToggleBlockClick = { user ->
                toggleUserBlockStatus(user)
            } // <-- Restaurado
        )

        binding.rvUsers.apply {
            layoutManager = LinearLayoutManager(this@UserListActivity)
            adapter = userAdapter
        }
    }

    private fun toggleUserBlockStatus(user: User) {
        val token = sessionManager.getToken()
        if (token == null) {
            Toast.makeText(this, "Sesión expirada.", Toast.LENGTH_LONG).show()
            return
        }

        val newStatus = if (user.status.equals("bloqueado", ignoreCase = true)) "activo" else "bloqueado"
        val statusMap = mapOf("status" to newStatus)

        lifecycleScope.launch {
            try {
                val response = apiService.updateUserStatus("Bearer $token", user.id, statusMap)
                if (response.isSuccessful) {
                    Toast.makeText(this@UserListActivity, "Usuario ${user.name} $newStatus", Toast.LENGTH_SHORT).show()
                    loadUsers() // Recargar la lista para ver el cambio
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e("UserListActivity", "Error al actualizar estado: ${response.code()} - $errorBody")
                    Toast.makeText(this@UserListActivity, "Error al actualizar el estado", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e("UserListActivity", "Excepción al actualizar estado", e)
                Toast.makeText(this@UserListActivity, "Error de conexión", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadUsers() {
        val token = sessionManager.getToken()
        if (token == null) {
            Toast.makeText(this, "Sesión expirada.", Toast.LENGTH_LONG).show()
            return
        }

        lifecycleScope.launch {
            try {
                val response = apiService.getUsers("Bearer $token")
                if (response.isSuccessful) {
                    val userList = response.body() ?: emptyList()
                    userAdapter.updateUsers(userList)
                } else {
                    val errorBody = response.errorBody()?.string()
                    Log.e("UserListActivity", "Error al cargar usuarios: ${response.code()} - $errorBody")
                    Toast.makeText(this@UserListActivity, "Error al cargar la lista de usuarios", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Log.e("UserListActivity", "Excepción al cargar usuarios", e)
                Toast.makeText(this@UserListActivity, "Error de conexión", Toast.LENGTH_SHORT).show()
            }
        }
    }
}