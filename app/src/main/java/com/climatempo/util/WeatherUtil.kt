package com.climatempo.util

object WeatherUtil {

    fun obterDescricaoClima(codigo: Int): String = when (codigo) {
        0           -> "Céu limpo"
        1           -> "Principalmente limpo"
        2           -> "Parcialmente nublado"
        3           -> "Nublado"
        45, 48      -> "Névoa"
        51          -> "Garoa leve"
        53          -> "Garoa moderada"
        55          -> "Garoa intensa"
        56, 57      -> "Garoa gelada"
        61          -> "Chuva fraca"
        63          -> "Chuva moderada"
        65          -> "Chuva forte"
        66, 67      -> "Chuva com gelo"
        71          -> "Neve fraca"
        73          -> "Neve moderada"
        75          -> "Neve forte"
        77          -> "Granizo"
        80          -> "Pancadas de chuva fracas"
        81          -> "Pancadas de chuva moderadas"
        82          -> "Pancadas de chuva fortes"
        85, 86      -> "Pancadas de neve"
        95          -> "Trovoada"
        96, 99      -> "Trovoada com granizo"
        else        -> "Condição desconhecida"
    }

    fun obterEmojiClima(codigo: Int): String = when (codigo) {
        0           -> "☀️"
        1, 2        -> "🌤️"
        3           -> "☁️"
        45, 48      -> "🌫️"
        in 51..57   -> "🌦️"
        in 61..67   -> "🌧️"
        in 71..77   -> "❄️"
        80, 81      -> "🌦️"
        82          -> "⛈️"
        85, 86      -> "🌨️"
        in 95..99   -> "⛈️"
        else        -> "🌡️"
    }

    fun obterDescricaoCompletaClima(codigo: Int): String {
        val emoji = obterEmojiClima(codigo)
        val descricao = obterDescricaoClima(codigo)
        return "$emoji $descricao"
    }
}
