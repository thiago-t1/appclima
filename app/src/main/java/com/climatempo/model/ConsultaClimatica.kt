package com.climatempo.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId

data class ConsultaClimatica(
    @DocumentId
    var id: String = "",
    var timestamp: Timestamp = Timestamp.now(),
    var latitude: Double = 0.0,
    var longitude: Double = 0.0,
    var localApproximado: String = "",
    var temperatura: Double = 0.0,
    var sensacaoTermica: Double = 0.0,
    var condicaoTempo: String = "",
    var codigoClima: Int = 0,
    var velocidadeVento: Double = 0.0,
    var observacao: String = "",
    var favorita: Boolean = false
)
