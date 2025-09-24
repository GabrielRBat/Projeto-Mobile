package com.example.projetomobile

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.projetomobile.controller.ClientController
import com.example.projetomobile.model.Client
import com.example.projetomobile.ui.theme.ProjetoMobileTheme
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path

// Modelo de resposta da API ViaCEP
data class ViaCepResponse(
    @SerializedName("logradouro") val logradouro: String = "",
    @SerializedName("bairro") val bairro: String = "",
    @SerializedName("erro") val erro: Boolean? = null
)

// Interface da API ViaCEP
interface ViaCepService {
    @GET("ws/{cep}/json/")
    suspend fun getAddress(@Path("cep") cep: String): ViaCepResponse
}

// Cliente Retrofit singleton
object ApiClient {
    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl("https://viacep.com.br/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val viaCepService: ViaCepService = retrofit.create(ViaCepService::class.java)
}

class MainActivity : ComponentActivity() {

    private lateinit var clientController: ClientController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        clientController = ClientController(this) // inicializa o controller com o contexto

        enableEdgeToEdge()
        setContent {
            ProjetoMobileTheme {
                var showList by remember { mutableStateOf(false) }

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    if (showList) {
                        ClientListScreen(
                            clientController = clientController,
                            onBack = { showList = false }
                        )
                    } else {
                        ClientForm(
                            modifier = Modifier
                                .padding(innerPadding)
                                .padding(16.dp),
                            onSave = {
                                showList = true // muda para a lista depois de salvar
                            },
                            clientController = clientController  // Passa o controller para salvar dentro do form
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ClientForm(
    modifier: Modifier = Modifier,
    onSave: () -> Unit,
    clientController: ClientController
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var cep by remember { mutableStateOf("") }
    var street by remember { mutableStateOf("") }
    var neighborhood by remember { mutableStateOf("") }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Column(modifier = modifier) {
        Text(
            text = "Salvar Cliente",
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            textAlign = TextAlign.Center,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        TextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Nome") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        TextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        TextField(
            value = cep,
            onValueChange = { newCep ->
                cep = newCep
                if (newCep.length == 8 && newCep.all { it.isDigit() }) { // Verifica se é um CEP válido (8 dígitos)
                    scope.launch {
                        try {
                            val response = ApiClient.viaCepService.getAddress(newCep)
                            if (response.erro != true) {
                                street = response.logradouro
                                neighborhood = response.bairro
                                Toast.makeText(context, "Endereço preenchido automaticamente!", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "CEP inválido!", Toast.LENGTH_SHORT).show()
                            }
                        } catch (e: Exception) {
                            Log.e("ClientForm", "Erro ao consultar ViaCEP: ${e.message}")
                            Toast.makeText(context, "Erro ao consultar CEP. Verifique a conexão.", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            },
            label = { Text("CEP") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        TextField(
            value = street,
            onValueChange = { street = it },
            label = { Text("Rua") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))

        TextField(
            value = neighborhood,
            onValueChange = { neighborhood = it },
            label = { Text("Bairro") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                val client = Client(
                    name = name,
                    email = email,
                    street = street,
                    neighborhood = neighborhood,
                    cep = cep
                )  // Usando named parameters, sem ID
                Log.d("ClientForm", "Salvando cliente: $client")
                scope.launch {
                    clientController.saveClient(client)
                    Toast.makeText(context, "Cliente salvo com sucesso!", Toast.LENGTH_SHORT).show()
                    onSave()  // Vai pra lista
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Salvar Cliente")
        }

        Button(
            onClick = { onSave() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Clientes Salvos")
        }
    }
}

@Composable
fun ClientListScreen(
    clientController: ClientController,
    onBack: () -> Unit
) {
    val clients by clientController.getClientsFlow().collectAsState(initial = emptyList())
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Clientes Salvos",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn {
            items(clients) { client ->
                Column {
                    Text("ID: ${client.id}")
                    Text("Nome: ${client.name}")
                    Text("Email: ${client.email}")
                    Text("CEP: ${client.cep}")
                    Text("Rua: ${client.street}")
                    Text("Bairro: ${client.neighborhood}")

                    Button(onClick = {
                        scope.launch {
                            clientController.deleteClient(client.id)
                            Toast.makeText(context, "Cliente deletado!", Toast.LENGTH_SHORT).show()
                        }
                    }) {
                        Text("Deletar")
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }

        Button(onClick = { onBack() }) {
            Text("Voltar")
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(onClick = {
            scope.launch {
                clientController.deleteAllClients()
                Toast.makeText(context, "Todos os clientes deletados!", Toast.LENGTH_SHORT).show()
            }
        }) {
            Text("Deletar Todos")
        }
    }
}