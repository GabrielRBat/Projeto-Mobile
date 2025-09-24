package com.example.projetomobile.model

data class Client(
    var name: String = "",
    var email: String = "",
    var street: String = "",
    var neighborhood: String = "",
    var cep: String = ""
) {
    var id: Int = 0  // Movido para fora do construtor primário; agora não é obrigatório passar no construtor
}