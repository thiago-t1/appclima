# Clima GPS

Aplicativo Android para consulta climática com GPS em tempo real, desenvolvido como Avaliação Final da disciplina de **Desenvolvimento Mobile**.

**Integrantes:** Thiago (RA 240108) · Gabriel (RA 240241)  
**Professor:** Fabrício Tonetto Londero

---

## O que o app faz

O Clima GPS pega a localização atual do celular via GPS, consulta a [Open-Meteo API](https://open-meteo.com/) para obter os dados meteorológicos do momento e salva as consultas no Firebase Firestore. Tudo isso sem precisar criar conta ou fazer login — só abre e usa.

**Na tela principal:**
- Toca no botão → pede permissão de localização → obtém as coordenadas
- Exibe temperatura, sensação térmica, condição do tempo e velocidade do vento
- Mostra o nome do local via geocodificação reversa
- Permite adicionar uma observação pessoal e marcar como favorita antes de salvar

**No histórico:**
- Lista todas as consultas salvas, da mais recente para a mais antiga
- Filtro por **Todas** ou só **Favoritas**
- Toque curto → abre diálogo para editar observação e favorita
- Toque longo → confirmação de exclusão

---

## Tecnologias

| Camada | Tecnologia |
|---|---|
| Linguagem | Kotlin |
| UI | ViewBinding · Material Design 3 |
| Localização | FusedLocationProviderClient |
| API de clima | Open-Meteo (sem chave) |
| HTTP | Retrofit 2 + OkHttp |
| Banco de dados | Firebase Firestore |
| Async | Kotlin Coroutines |
| SDK mínimo | Android 7.0 (API 24) |

---

## Arquitetura

```
com.climatempo/
├── model/        ConsultaClimatica.kt
├── network/      ApiService · RetrofitClient · WeatherResponse
├── repository/   FirebaseRepository (CRUD)
├── ui/           MainActivity · HistoricoActivity
├── adapter/      ConsultaAdapter (RecyclerView)
└── util/         WeatherUtil (códigos WMO → PT-BR)
```

---

## Como rodar

### Pré-requisitos
- Android Studio Hedgehog ou superior
- Dispositivo físico Android com GPS (ou emulador com localização mockada)
- Conexão com a internet (para a API de clima e o Firebase)

### Passos

```bash
# 1. Clone o repositório
git clone https://github.com/seu-usuario/appclima.git

# 2. Abra no Android Studio
# File → Open → selecione a pasta appclima

# 3. Sincronize o Gradle (acontece automaticamente ao abrir)

# 4. Conecte o celular via USB com depuração USB ativada

# 5. Pressione Shift+F10 ou clique em Run ▶
```

> O `google-services.json` já está no repositório configurado para o projeto Firebase `clima-gps-af`. Não é necessário nenhuma configuração adicional.

---

## API utilizada

**Open-Meteo Forecast API** — gratuita, sem necessidade de cadastro ou chave.

Endpoint:
```
GET https://api.open-meteo.com/v1/forecast
  ?latitude={lat}
  &longitude={lon}
  &current=temperature_2m,apparent_temperature,weather_code,wind_speed_10m
  &wind_speed_unit=kmh
  &timezone=auto
```

Campos retornados:

| Campo | Descrição |
|---|---|
| `temperature_2m` | Temperatura a 2 metros do solo (°C) |
| `apparent_temperature` | Sensação térmica (°C) |
| `weather_code` | Código WMO da condição do tempo |
| `wind_speed_10m` | Velocidade do vento a 10m (km/h) |

---

## Firebase

- **Projeto:** `clima-gps-af`
- **Região:** `southamerica-east1` (São Paulo)
- **Coleção:** `consultas_climaticas`
- **Regras:** modo de teste (leitura e escrita abertas por 30 dias para desenvolvimento)

Estrutura de um documento salvo:

```json
{
  "timestamp": "...",
  "latitude": -23.5505,
  "longitude": -46.6333,
  "localApproximado": "São Paulo, SP",
  "temperatura": 24.5,
  "sensacaoTermica": 25.1,
  "condicaoTempo": "Céu limpo",
  "codigoClima": 0,
  "velocidadeVento": 12.3,
  "observacao": "Dia ensolarado no centro",
  "favorita": true
}
```

---

## Roteiro de apresentação

Sequência sugerida para a demo ao professor:

1. **Abrir o app** no celular físico
2. **Tocar em "Obter Localização e Clima"** — mostrar a solicitação de permissão
3. Aguardar as coordenadas e o nome do local aparecerem
4. Mostrar temperatura, sensação, condição e vento carregados da API
5. Preencher uma observação, marcar como favorita e **salvar no Firebase**
6. Ir para **"Histórico de Consultas"** e mostrar o item salvo
7. Demonstrar o **filtro Favoritas**
8. **Clique curto** no item → editar a observação → salvar
9. **Clique longo** em outro item → confirmar exclusão
10. Mostrar o código-fonte das classes principais no Android Studio

---

*Avaliação Final — Desenvolvimento Mobile*
