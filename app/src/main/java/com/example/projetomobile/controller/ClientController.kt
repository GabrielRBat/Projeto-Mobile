package com.example.projetomobile.controller

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.projetomobile.model.Client
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private const val CLIENT_DATASTORE = "client_datastore"

// Extension property para acessar o DataStore
val Context.clientDataStore by preferencesDataStore(name = CLIENT_DATASTORE)

class ClientController(private val context: Context) {

    private val gson = Gson()

    // Salva um novo client (auto-incrementa ID e adiciona na lista)
    suspend fun saveClient(client: Client) {
        context.clientDataStore.edit { preferences ->
            // Pega a lista atual ou inicia vazia
            val json = preferences[PreferencesKeys.CLIENTS_LIST_KEY] ?: "[]"
            val listType = object : TypeToken<List<Client>>() {}.type
            val clients: MutableList<Client> = gson.fromJson(json, listType) ?: mutableListOf()

            // Pega ou inicia o next_id
            var nextId = preferences[PreferencesKeys.NEXT_ID_KEY] ?: 1

            // Atribui ID e adiciona
            client.id = nextId
            clients.add(client)

            // Incrementa next_id
            nextId++

            // Salva de volta
            preferences[PreferencesKeys.CLIENTS_LIST_KEY] = gson.toJson(clients)
            preferences[PreferencesKeys.NEXT_ID_KEY] = nextId
        }
    }

    // Recupera a lista de clients do DataStore
    fun getClientsFlow(): Flow<List<Client>> = context.clientDataStore.data.map { preferences ->
        val json = preferences[PreferencesKeys.CLIENTS_LIST_KEY] ?: "[]"
        val listType = object : TypeToken<List<Client>>() {}.type
        gson.fromJson(json, listType) ?: emptyList()
    }

    // Deleta um client específico pelo ID
    suspend fun deleteClient(clientId: Int) {
        context.clientDataStore.edit { preferences ->
            val json = preferences[PreferencesKeys.CLIENTS_LIST_KEY] ?: "[]"
            val listType = object : TypeToken<List<Client>>() {}.type
            val clients: MutableList<Client> = gson.fromJson(json, listType) ?: mutableListOf()

            clients.removeIf { it.id == clientId }

            preferences[PreferencesKeys.CLIENTS_LIST_KEY] = gson.toJson(clients)
        }
    }

    // Deleta todos os clients e reseta o next_id
    suspend fun deleteAllClients() {
        context.clientDataStore.edit { preferences ->
            preferences.remove(PreferencesKeys.CLIENTS_LIST_KEY)
            preferences[PreferencesKeys.NEXT_ID_KEY] = 1
        }
    }

    private object PreferencesKeys {
        val CLIENTS_LIST_KEY = stringPreferencesKey("clients_list")
        val NEXT_ID_KEY = intPreferencesKey("next_id")
    }
}