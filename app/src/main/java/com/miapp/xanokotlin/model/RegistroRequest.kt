package com.miapp.xanokotlin.model

import com.google.gson.annotations.SerializedName

data class RegistroRequest(
    val name: String,
    val email: String,
    val password: String,
    val role: String // <-- CAMPO AÑADIDO PARA QUE COINCIDA CON LA API
)
