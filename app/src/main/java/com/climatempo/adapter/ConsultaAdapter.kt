package com.climatempo.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.climatempo.databinding.ItemConsultaBinding
import com.climatempo.model.ConsultaClimatica
import com.climatempo.util.WeatherUtil
import java.text.SimpleDateFormat
import java.util.Locale

class ConsultaAdapter(
    private val lista: MutableList<ConsultaClimatica>,
    private val onClique: (ConsultaClimatica) -> Unit,
    private val onCliqueLongo: (ConsultaClimatica) -> Unit
) : RecyclerView.Adapter<ConsultaAdapter.ViewHolder>() {

    private val formatoData = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR"))

    inner class ViewHolder(val binding: ItemConsultaBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemConsultaBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val consulta = lista[position]
        with(holder.binding) {
            tvDataHora.text = formatoData.format(consulta.timestamp.toDate())
            tvTemperatura.text = "%.1f°C".format(consulta.temperatura)
            tvSensacao.text = "Sensação: %.1f°C".format(consulta.sensacaoTermica)
            tvCondicao.text = WeatherUtil.obterDescricaoCompletaClima(consulta.codigoClima)
            tvVento.text = "💨 %.1f km/h".format(consulta.velocidadeVento)
            tvCoordenadas.text = "Lat: %.4f | Lon: %.4f".format(consulta.latitude, consulta.longitude)
            tvLocal.text = "📍 ${consulta.localApproximado.ifEmpty { "Local não disponível" }}"
            tvObservacao.text = if (consulta.observacao.isNotEmpty()) {
                "📝 ${consulta.observacao}"
            } else {
                "Sem observação"
            }

            tvFavorita.text = if (consulta.favorita) "⭐ Favorita" else ""
            tvFavorita.visibility = if (consulta.favorita) ViewGroup.VISIBLE else ViewGroup.GONE

            root.setOnClickListener { onClique(consulta) }
            root.setOnLongClickListener {
                onCliqueLongo(consulta)
                true
            }
        }
    }

    override fun getItemCount() = lista.size

    fun atualizarLista(novaLista: List<ConsultaClimatica>) {
        lista.clear()
        lista.addAll(novaLista)
        notifyDataSetChanged()
    }
}
