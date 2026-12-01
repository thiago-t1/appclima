package com.climatempo.ui

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.climatempo.adapter.ConsultaAdapter
import com.climatempo.databinding.ActivityHistoricoBinding
import com.climatempo.databinding.DialogEditarBinding
import com.climatempo.model.ConsultaClimatica
import com.climatempo.repository.FirebaseRepository
import com.climatempo.util.WeatherUtil
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

class HistoricoActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoricoBinding
    private val repository = FirebaseRepository()
    private val formatoData = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR"))

    private val adapter by lazy {
        ConsultaAdapter(
            mutableListOf(),
            onClique = { consulta -> abrirDialogEdicao(consulta) },
            onCliqueLongo = { consulta -> confirmarExclusao(consulta) }
        )
    }

    private var mostrandoFavoritas = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoricoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        supportActionBar?.title = "Histórico de Consultas"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        configurarRecyclerView()
        configurarFiltros()
        carregarConsultas()
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }

    override fun onResume() {
        super.onResume()
        // Recarrega ao voltar para esta tela
        if (mostrandoFavoritas) carregarFavoritas() else carregarConsultas()
    }

    private fun configurarRecyclerView() {
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter
    }

    private fun configurarFiltros() {
        binding.chipTodas.isChecked = true

        binding.chipTodas.setOnClickListener {
            if (!binding.chipTodas.isChecked) {
                binding.chipTodas.isChecked = true
                return@setOnClickListener
            }
            mostrandoFavoritas = false
            binding.chipFavoritas.isChecked = false
            carregarConsultas()
        }

        binding.chipFavoritas.setOnClickListener {
            if (!binding.chipFavoritas.isChecked) {
                binding.chipFavoritas.isChecked = true
                return@setOnClickListener
            }
            mostrandoFavoritas = true
            binding.chipTodas.isChecked = false
            carregarFavoritas()
        }
    }

    private fun carregarConsultas() {
        mostrarCarregando(true)
        lifecycleScope.launch {
            val resultado = repository.listarTodas()
            mostrarCarregando(false)
            resultado.fold(
                onSuccess = { lista ->
                    adapter.atualizarLista(lista)
                    exibirEstadoVazio(lista.isEmpty(), "Nenhuma consulta salva ainda.\nUse o botão de GPS na tela principal!")
                },
                onFailure = { e ->
                    Toast.makeText(this@HistoricoActivity, e.message, Toast.LENGTH_LONG).show()
                    exibirEstadoVazio(true, "Erro ao carregar consultas.\nVerifique sua conexão.")
                }
            )
        }
    }

    private fun carregarFavoritas() {
        mostrarCarregando(true)
        lifecycleScope.launch {
            val resultado = repository.listarFavoritas()
            mostrarCarregando(false)
            resultado.fold(
                onSuccess = { lista ->
                    adapter.atualizarLista(lista)
                    exibirEstadoVazio(lista.isEmpty(), "Nenhuma consulta marcada como favorita.\nMarque uma consulta como favorita ao salvar!")
                },
                onFailure = { e ->
                    Toast.makeText(this@HistoricoActivity, e.message, Toast.LENGTH_LONG).show()
                    exibirEstadoVazio(true, "Erro ao carregar favoritas.\nVerifique sua conexão.")
                }
            )
        }
    }

    // Clique curto: abre dialog de visualização e edição
    private fun abrirDialogEdicao(consulta: ConsultaClimatica) {
        val dialogBinding = DialogEditarBinding.inflate(layoutInflater)

        dialogBinding.tvDialogDataHora.text = "📅 ${formatoData.format(consulta.timestamp.toDate())}"
        dialogBinding.tvDialogTemperatura.text = "🌡️ Temperatura: %.1f°C | Sensação: %.1f°C"
            .format(consulta.temperatura, consulta.sensacaoTermica)
        dialogBinding.tvDialogCondicao.text = WeatherUtil.obterDescricaoCompletaClima(consulta.codigoClima)
        dialogBinding.tvDialogVento.text = "💨 Vento: %.1f km/h".format(consulta.velocidadeVento)
        dialogBinding.tvDialogCoordenadas.text = "📌 Lat: %.6f | Lon: %.6f"
            .format(consulta.latitude, consulta.longitude)
        dialogBinding.tvDialogLocal.text = "📍 ${consulta.localApproximado.ifEmpty { "Local não disponível" }}"
        dialogBinding.etDialogObservacao.setText(consulta.observacao)
        dialogBinding.switchDialogFavorita.isChecked = consulta.favorita

        AlertDialog.Builder(this)
            .setTitle("Detalhes da Consulta")
            .setView(dialogBinding.root)
            .setPositiveButton("💾 Salvar Alterações") { _, _ ->
                val novaObservacao = dialogBinding.etDialogObservacao.text.toString().trim()
                val novaFavorita = dialogBinding.switchDialogFavorita.isChecked
                atualizarConsulta(consulta.id, novaObservacao, novaFavorita)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun atualizarConsulta(id: String, observacao: String, favorita: Boolean) {
        lifecycleScope.launch {
            val resultado = repository.atualizar(id, observacao, favorita)
            resultado.fold(
                onSuccess = {
                    Toast.makeText(this@HistoricoActivity, "Consulta atualizada com sucesso!", Toast.LENGTH_SHORT).show()
                    if (mostrandoFavoritas) carregarFavoritas() else carregarConsultas()
                },
                onFailure = { e ->
                    Toast.makeText(this@HistoricoActivity, e.message, Toast.LENGTH_LONG).show()
                }
            )
        }
    }

    // Clique longo: confirma e exclui
    private fun confirmarExclusao(consulta: ConsultaClimatica) {
        AlertDialog.Builder(this)
            .setTitle("Excluir Consulta")
            .setMessage(
                "Deseja excluir esta consulta climática?\n\n" +
                        "📅 ${formatoData.format(consulta.timestamp.toDate())}\n" +
                        "🌡️ ${consulta.temperatura}°C — ${WeatherUtil.obterDescricaoClima(consulta.codigoClima)}\n\n" +
                        "Esta ação não pode ser desfeita."
            )
            .setPositiveButton("Excluir") { _, _ ->
                excluirConsulta(consulta.id)
            }
            .setNegativeButton("Cancelar", null)
            .setIcon(android.R.drawable.ic_dialog_alert)
            .show()
    }

    private fun excluirConsulta(id: String) {
        lifecycleScope.launch {
            val resultado = repository.excluir(id)
            resultado.fold(
                onSuccess = {
                    Toast.makeText(this@HistoricoActivity, "Consulta excluída com sucesso!", Toast.LENGTH_SHORT).show()
                    if (mostrandoFavoritas) carregarFavoritas() else carregarConsultas()
                },
                onFailure = { e ->
                    Toast.makeText(this@HistoricoActivity, e.message, Toast.LENGTH_LONG).show()
                }
            )
        }
    }

    private fun mostrarCarregando(carregando: Boolean) {
        binding.progressBar.visibility = if (carregando) View.VISIBLE else View.GONE
    }

    private fun exibirEstadoVazio(vazio: Boolean, mensagem: String = "") {
        if (vazio) {
            binding.tvListaVazia.text = mensagem
            binding.tvListaVazia.visibility = View.VISIBLE
            binding.recyclerView.visibility = View.GONE
        } else {
            binding.tvListaVazia.visibility = View.GONE
            binding.recyclerView.visibility = View.VISIBLE
        }
    }
}
