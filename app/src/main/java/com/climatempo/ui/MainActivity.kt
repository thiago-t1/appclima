package com.climatempo.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.climatempo.databinding.ActivityMainBinding
import com.climatempo.model.ConsultaClimatica
import com.climatempo.network.RetrofitClient
import com.climatempo.repository.FirebaseRepository
import com.climatempo.util.WeatherUtil
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private val repository = FirebaseRepository()

    private var latitudeAtual: Double? = null
    private var longitudeAtual: Double? = null
    private var localAtual: String = ""
    private var dadosClimaCarregados = false
    private var temperaturaAtual = 0.0
    private var sensacaoTermicaAtual = 0.0
    private var codigoClimaAtual = 0
    private var velocidadeVentoAtual = 0.0

    private val solicitarPermissao = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissoes ->
        val concedida = permissoes[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissoes[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (concedida) {
            obterLocalizacao()
        } else {
            exibirDialogPermissaoNegada()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        configurarBotoes()
        binding.cardClima.visibility = View.GONE
        binding.btnSalvarConsulta.isEnabled = false
    }

    private fun configurarBotoes() {
        binding.btnObterLocalizacao.setOnClickListener {
            verificarPermissoes()
        }

        binding.btnSalvarConsulta.setOnClickListener {
            salvarConsulta()
        }

        binding.btnVerHistorico.setOnClickListener {
            startActivity(Intent(this, HistoricoActivity::class.java))
        }
    }

    private fun verificarPermissoes() {
        when {
            temPermissaoLocalizacao() -> {
                obterLocalizacao()
            }
            shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) -> {
                exibirDialogExplicacaoPermissao()
            }
            else -> {
                solicitarPermissao.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }
    }

    private fun temPermissaoLocalizacao(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun exibirDialogExplicacaoPermissao() {
        AlertDialog.Builder(this)
            .setTitle("Permissão de Localização Necessária")
            .setMessage(
                "Para consultar o clima da sua região, este aplicativo precisa acessar " +
                        "sua localização via GPS. Por favor, conceda a permissão quando solicitado."
            )
            .setPositiveButton("Conceder Permissão") { _, _ ->
                solicitarPermissao.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun exibirDialogPermissaoNegada() {
        AlertDialog.Builder(this)
            .setTitle("Permissão de Localização Negada")
            .setMessage(
                "Sem a permissão de localização, não é possível obter o clima da sua região.\n\n" +
                        "Deseja abrir as configurações do aplicativo para conceder a permissão manualmente?"
            )
            .setPositiveButton("Abrir Configurações") { _, _ ->
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            }
            .setNegativeButton("Cancelar", null)
            .setIcon(android.R.drawable.ic_dialog_alert)
            .show()
    }

    private fun obterLocalizacao() {
        if (!temPermissaoLocalizacao()) return

        mostrarCarregando(true)
        atualizarStatus("📡 Obtendo sua localização via GPS...")

        @Suppress("MissingPermission")
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { localizacao ->
                if (localizacao != null) {
                    latitudeAtual = localizacao.latitude
                    longitudeAtual = localizacao.longitude
                    exibirCoordenadas(localizacao.latitude, localizacao.longitude)
                    obterNomeLocal(localizacao.latitude, localizacao.longitude)
                    consultarAPI(localizacao.latitude, localizacao.longitude)
                } else {
                    mostrarCarregando(false)
                    atualizarStatus("⚠️ Localização não disponível. Verifique se o GPS está ativado.")
                    Toast.makeText(
                        this,
                        "Não foi possível obter a localização. Certifique-se de que o GPS está ativado.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            .addOnFailureListener { e ->
                mostrarCarregando(false)
                atualizarStatus("❌ Erro ao obter localização.")
                Toast.makeText(this, "Erro: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun exibirCoordenadas(lat: Double, lon: Double) {
        binding.tvCoordenadas.text = "Lat: %.6f | Lon: %.6f".format(lat, lon)
        binding.tvCoordenadas.visibility = View.VISIBLE
    }

    private fun obterNomeLocal(lat: Double, lon: Double) {
        lifecycleScope.launch(Dispatchers.IO) {
            val local = try {
                val geocoder = Geocoder(this@MainActivity, Locale("pt", "BR"))
                @Suppress("DEPRECATION")
                val enderecos = geocoder.getFromLocation(lat, lon, 1)
                if (!enderecos.isNullOrEmpty()) {
                    val e = enderecos[0]
                    when {
                        !e.locality.isNullOrEmpty() && !e.adminArea.isNullOrEmpty() ->
                            "${e.locality}, ${e.adminArea}"
                        !e.adminArea.isNullOrEmpty() -> e.adminArea
                        !e.countryName.isNullOrEmpty() -> e.countryName
                        else -> "%.4f, %.4f".format(lat, lon)
                    }
                } else {
                    "%.4f, %.4f".format(lat, lon)
                }
            } catch (e: Exception) {
                "%.4f, %.4f".format(lat, lon)
            }

            withContext(Dispatchers.Main) {
                localAtual = local
                binding.tvLocalAtual.text = "📍 $local"
                binding.tvLocalAtual.visibility = View.VISIBLE
            }
        }
    }

    private fun consultarAPI(lat: Double, lon: Double) {
        if (!verificarConectividade()) {
            mostrarCarregando(false)
            atualizarStatus("❌ Sem conexão com a internet.")
            exibirDialogSemInternet(lat, lon)
            return
        }

        atualizarStatus("🌐 Consultando dados climáticos...")

        lifecycleScope.launch {
            try {
                val resposta = RetrofitClient.apiService.getWeather(lat, lon)

                temperaturaAtual = resposta.current.temperature
                sensacaoTermicaAtual = resposta.current.apparentTemperature
                codigoClimaAtual = resposta.current.weatherCode
                velocidadeVentoAtual = resposta.current.windSpeed
                dadosClimaCarregados = true

                exibirDadosClima()
                mostrarCarregando(false)
                binding.cardClima.visibility = View.VISIBLE
                binding.btnSalvarConsulta.isEnabled = true
                atualizarStatus("✅ Dados climáticos obtidos com sucesso!")

            } catch (e: Exception) {
                mostrarCarregando(false)
                dadosClimaCarregados = false
                binding.btnSalvarConsulta.isEnabled = false

                val mensagem = when {
                    e.message?.contains("timeout", ignoreCase = true) == true ->
                        "Tempo esgotado. Verifique sua conexão e tente novamente."
                    e.message?.contains("Unable to resolve host") == true ->
                        "Sem conexão com a internet."
                    e.message?.contains("HTTP 4") == true ->
                        "Erro na requisição à API (${e.message})."
                    else -> "Falha ao consultar API: ${e.message}"
                }

                atualizarStatus("❌ $mensagem")
                Toast.makeText(this@MainActivity, mensagem, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun exibirDadosClima() {
        binding.tvTemperatura.text = "%.1f°C".format(temperaturaAtual)
        binding.tvSensacaoTermica.text = "Sensação térmica: %.1f°C".format(sensacaoTermicaAtual)
        binding.tvCondicaoTempo.text = WeatherUtil.obterDescricaoCompletaClima(codigoClimaAtual)
        binding.tvVelocidadeVento.text = "💨 Vento: %.1f km/h".format(velocidadeVentoAtual)
    }

    private fun exibirDialogSemInternet(lat: Double, lon: Double) {
        AlertDialog.Builder(this)
            .setTitle("Sem Conexão com a Internet")
            .setMessage(
                "Não foi possível conectar à API de clima.\n\n" +
                        "Verifique sua conexão de dados ou Wi-Fi e tente novamente."
            )
            .setPositiveButton("Tentar Novamente") { _, _ ->
                consultarAPI(lat, lon)
            }
            .setNegativeButton("Fechar", null)
            .setIcon(android.R.drawable.ic_dialog_alert)
            .show()
    }

    private fun verificarConectividade(): Boolean {
        val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun salvarConsulta() {
        if (!dadosClimaCarregados || latitudeAtual == null || longitudeAtual == null) {
            Toast.makeText(
                this,
                "Obtenha os dados de localização e clima antes de salvar.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val observacao = binding.etObservacao.text.toString().trim()
        val favorita = binding.switchFavorita.isChecked

        val consulta = ConsultaClimatica(
            timestamp = Timestamp.now(),
            latitude = latitudeAtual!!,
            longitude = longitudeAtual!!,
            localApproximado = localAtual,
            temperatura = temperaturaAtual,
            sensacaoTermica = sensacaoTermicaAtual,
            condicaoTempo = WeatherUtil.obterDescricaoClima(codigoClimaAtual),
            codigoClima = codigoClimaAtual,
            velocidadeVento = velocidadeVentoAtual,
            observacao = observacao,
            favorita = favorita
        )

        binding.btnSalvarConsulta.isEnabled = false
        atualizarStatus("💾 Salvando consulta no Firebase...")

        lifecycleScope.launch {
            val resultado = repository.salvar(consulta)
            resultado.fold(
                onSuccess = {
                    atualizarStatus("✅ Consulta salva com sucesso!")
                    binding.etObservacao.text?.clear()
                    binding.switchFavorita.isChecked = false
                    binding.btnSalvarConsulta.isEnabled = true
                    Toast.makeText(this@MainActivity, "Consulta salva com sucesso!", Toast.LENGTH_SHORT).show()
                },
                onFailure = { e ->
                    val msg = e.message ?: "Erro desconhecido ao salvar."
                    atualizarStatus("❌ $msg")
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_LONG).show()
                    binding.btnSalvarConsulta.isEnabled = true
                }
            )
        }
    }

    private fun atualizarStatus(mensagem: String) {
        binding.tvStatus.text = mensagem
        binding.tvStatus.visibility = View.VISIBLE
    }

    private fun mostrarCarregando(carregando: Boolean) {
        binding.progressBar.visibility = if (carregando) View.VISIBLE else View.GONE
        binding.btnObterLocalizacao.isEnabled = !carregando
    }
}
