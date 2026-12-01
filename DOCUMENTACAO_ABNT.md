# DOCUMENTAÇÃO ACADÊMICA — ABNT NBR 14724

---

## CAPA

**INSTITUIÇÃO:** [Nome da Instituição de Ensino]

**CURSO:** [Nome do Curso]

**DISCIPLINA:** Desenvolvimento Mobile

**PROFESSOR:** Fabrício Tonetto Londero

**INTEGRANTE 1:** Thiago (RA 240108)

**INTEGRANTE 2:** Gabriel (RA 240241)

**TÍTULO:**
# Aplicativo Mobile Android de Monitoramento Climático com Geolocalização e Persistência em Nuvem

**LOCAL:** [Cidade]

**ANO:** 2025

---

## FOLHA DE ROSTO

**Integrante 1:** Thiago — RA 240108
**Integrante 2:** Gabriel — RA 240241

---

**Aplicativo Mobile Android de Monitoramento Climático com Geolocalização e Persistência em Nuvem**

---

Trabalho apresentado à disciplina de Desenvolvimento Mobile, ministrada pelo Prof. Fabrício Tonetto Londero, como requisito parcial de avaliação da Avaliação Final (AF) — Aplicativo de Clima com GPS e API Pública.

**2025**

---

## SUMÁRIO

1. INTRODUÇÃO
2. FUNDAMENTAÇÃO TEÓRICA E TECNOLOGIAS UTILIZADAS
   - 2.1 Arquitetura Android
   - 2.2 Serviços de Localização (GPS / FusedLocationProvider)
   - 2.3 Consumo de APIs REST e formato JSON (Open-Meteo)
   - 2.4 Persistência em Nuvem NoSQL (Firebase Firestore)
3. ARQUITETURA E DESENVOLVIMENTO DO APLICATIVO
   - 3.1 Estrutura de Pacotes e Classes Principais
   - 3.2 Fluxo de Execução
   - 3.3 Interface do Usuário
   - 3.4 Tratamento de Exceções e Validações
4. ROTEIRO DE TESTES E VALIDAÇÃO (BASEADO NA RUBRICA)
5. CONSIDERAÇÕES FINAIS
REFERÊNCIAS

---

## 1. INTRODUÇÃO

O crescente uso de dispositivos móveis como principal meio de acesso a informações em tempo real criou oportunidades para o desenvolvimento de aplicativos que integram recursos de hardware do dispositivo — como o GPS — com serviços externos na nuvem. Nesse contexto, aplicativos de monitoramento climático tornam-se instrumentos práticos e de alta relevância cotidiana, fornecendo dados meteorológicos precisos com base na localização atual do usuário.

Este trabalho apresenta o desenvolvimento de um aplicativo mobile nativo para a plataforma Android, denominado **Clima GPS**, cujo objetivo é demonstrar, em caráter acadêmico e prático, a integração entre recursos de geolocalização do aparelho Android, consumo de uma API pública de clima e persistência de dados em nuvem via Firebase Firestore. O aplicativo permite que o usuário consulte em tempo real as condições meteorológicas de sua localização atual, salve essas consultas com observações personalizadas, e as gerencie por meio de operações de criação, leitura, edição e exclusão (CRUD completo).

**Objetivo Geral:** Desenvolver um aplicativo Android funcional que utilize o GPS do dispositivo para identificar a localização atual do usuário, consumir uma API pública de previsão do tempo e persistir os dados obtidos no Firebase Firestore, contemplando todas as funcionalidades exigidas na especificação da avaliação.

**Objetivos Específicos:**
- Implementar a solicitação de permissão de localização em tempo de execução (runtime permission) conforme as diretrizes do Android moderno;
- Capturar latitude e longitude reais do dispositivo utilizando o `FusedLocationProviderClient`;
- Consumir a Open-Meteo Forecast API, interpretando a resposta JSON para exibir temperatura, sensação térmica, condição do tempo e velocidade do vento;
- Persistir as consultas realizadas no Firebase Firestore com suporte a CRUD completo;
- Implementar listagem com filtros (Todas / Favoritas), edição via clique curto e exclusão via clique longo;
- Tratar todos os cenários de erro: permissão negada, ausência de internet, falha na API e falhas de persistência.

---

## 2. FUNDAMENTAÇÃO TEÓRICA E TECNOLOGIAS UTILIZADAS

### 2.1 Arquitetura Android

O aplicativo foi desenvolvido para a plataforma Android utilizando a linguagem **Kotlin**, com suporte ao Android SDK compilado para API nível 34 (Android 14), mantendo compatibilidade mínima com API 24 (Android 7.0 Nougat). A arquitetura segue uma separação clara de responsabilidades em pacotes:

| Pacote | Responsabilidade |
|--------|-----------------|
| `model` | Classes de dados (entidades) |
| `network` | Interface Retrofit e modelos de resposta da API |
| `repository` | Camada de acesso ao Firebase Firestore |
| `ui` | Activities (telas) |
| `adapter` | RecyclerView Adapter |
| `util` | Utilitários (mapeamento de códigos WMO) |

A ligação entre a camada de UI e os dados é realizada com **ViewBinding**, eliminando referências diretas a `findViewById` e reduzindo erros em tempo de compilação. As operações assíncronas utilizam **Kotlin Coroutines** com `lifecycleScope`, garantindo cancelamento automático quando a Activity é destruída.

### 2.2 Serviços de Localização (GPS / FusedLocationProvider)

A localização do dispositivo é obtida por meio do **FusedLocationProviderClient**, componente da biblioteca `play-services-location` do Google Play Services. Essa API combina de forma inteligente GPS, Wi-Fi e rede celular para fornecer a localização mais precisa disponível com menor consumo de bateria.

A solicitação de permissão em tempo de execução utiliza o moderno `ActivityResultContracts.RequestMultiplePermissions()`, registrado via `registerForActivityResult`, em conformidade com as recomendações do Android 10+ (API 29+). São solicitadas as permissões `ACCESS_FINE_LOCATION` e `ACCESS_COARSE_LOCATION`.

O componente `Geocoder` do Android é utilizado para converter as coordenadas geográficas (latitude e longitude) em um nome de local legível, como cidade e estado, executado em thread de I/O (`Dispatchers.IO`) para não bloquear a thread principal.

### 2.3 Consumo de APIs REST e Formato JSON (Open-Meteo)

A **Open-Meteo Forecast API** (https://api.open-meteo.com) é uma API pública e gratuita de previsão do tempo, sem necessidade de chave de autenticação, que retorna dados meteorológicos em formato JSON a partir de coordenadas geográficas.

O endpoint utilizado é:
```
GET https://api.open-meteo.com/v1/forecast
  ?latitude={lat}
  &longitude={lon}
  &current=temperature_2m,apparent_temperature,weather_code,wind_speed_10m
  &wind_speed_unit=kmh
  &timezone=auto
```

A resposta JSON possui a seguinte estrutura:
```json
{
  "current": {
    "temperature_2m": 23.5,
    "apparent_temperature": 22.1,
    "weather_code": 0,
    "wind_speed_10m": 12.3
  }
}
```

O consumo da API é realizado com a biblioteca **Retrofit 2.9.0** em conjunto com o conversor **Gson**, que deserializa automaticamente o JSON para classes Kotlin anotadas com `@SerializedName`. Os códigos WMO (World Meteorological Organization) de condição do tempo são mapeados para descrições em português brasileiro por meio da classe utilitária `WeatherUtil`.

### 2.4 Persistência em Nuvem NoSQL (Firebase Firestore)

O **Firebase Cloud Firestore** é um banco de dados NoSQL orientado a documentos, hospedado na infraestrutura do Google Cloud. Os dados são organizados em **coleções** e **documentos**, sendo que cada documento é um conjunto de pares chave-valor sem esquema fixo.

No aplicativo, a coleção `consultas_climaticas` armazena documentos com os seguintes campos:

| Campo | Tipo | Descrição |
|-------|------|-----------|
| `timestamp` | Timestamp | Data e hora da consulta |
| `latitude` | Double | Latitude capturada |
| `longitude` | Double | Longitude capturada |
| `localApproximado` | String | Nome do local (Geocoder) |
| `temperatura` | Double | Temperatura atual (°C) |
| `sensacaoTermica` | Double | Sensação térmica (°C) |
| `condicaoTempo` | String | Descrição textual da condição |
| `codigoClima` | Int | Código WMO do tempo |
| `velocidadeVento` | Double | Velocidade do vento (km/h) |
| `observacao` | String | Observação pessoal do usuário |
| `favorita` | Boolean | Indicador de consulta favorita |

As operações CRUD são executadas de forma assíncrona com **Kotlin Coroutines** via extensão `await()` da biblioteca `kotlinx-coroutines-play-services`, que converte `Task<T>` do Firebase em coroutine suspensa.

---

## 3. ARQUITETURA E DESENVOLVIMENTO DO APLICATIVO

### 3.1 Estrutura de Pacotes e Classes Principais

```
app/src/main/java/com/climatempo/
├── model/
│   └── ConsultaClimatica.kt      (Entidade de dados)
├── network/
│   ├── ApiService.kt             (Interface Retrofit)
│   ├── RetrofitClient.kt         (Singleton de configuração)
│   └── WeatherResponse.kt        (Modelos de resposta JSON)
├── repository/
│   └── FirebaseRepository.kt     (Acesso ao Firestore)
├── ui/
│   ├── MainActivity.kt           (Tela principal: GPS + API + cadastro)
│   └── HistoricoActivity.kt      (Tela de histórico: listagem + filtros + CRUD)
├── adapter/
│   └── ConsultaAdapter.kt        (Adapter RecyclerView)
└── util/
    └── WeatherUtil.kt            (Mapeamento de códigos WMO)
```

### 3.2 Fluxo de Execução

O fluxo completo do aplicativo segue a seguinte sequência:

```
1. PERMISSÃO
   ├── Verificar se já tem permissão ACCESS_FINE_LOCATION
   ├── [Não tem] → Solicitar via registerForActivityResult
   │   ├── [Concedida] → Obter localização
   │   └── [Negada]   → Exibir diálogo com opção de abrir Configurações
   └── [Tem] → Obter localização

2. GPS (FusedLocationProviderClient)
   ├── getCurrentLocation(PRIORITY_HIGH_ACCURACY)
   ├── Exibir latitude e longitude na tela
   ├── Geocoder → Obter nome do local (cidade, estado)
   └── Prosseguir para consulta da API

3. API OPEN-METEO
   ├── Verificar conectividade (ConnectivityManager)
   ├── [Sem internet] → Exibir diálogo com opção de retry
   ├── Retrofit GET /v1/forecast?latitude=...&longitude=...
   ├── [Erro de rede/timeout/HTTP] → Exibir mensagem de erro
   └── [Sucesso] → Exibir dados climáticos na tela

4. CADASTRO
   ├── Validar se localização e dados climáticos foram obtidos
   ├── [Inválido] → Toast com mensagem de erro
   ├── Coletar observação e estado de favorita
   ├── Criar ConsultaClimatica e salvar no Firestore
   └── Feedback de sucesso ou erro ao usuário

5. HISTÓRICO (HistoricoActivity)
   ├── Listar consultas do Firestore (ordem decrescente por timestamp)
   ├── Filtros: Todas / Favoritas (ChipGroup)
   ├── Clique curto → Diálogo de visualização e edição
   │   ├── Editar observação e toggle favorita
   │   └── Atualizar no Firestore
   └── Clique longo → AlertDialog de confirmação
       └── Excluir do Firestore e atualizar RecyclerView
```

### 3.3 Interface do Usuário

**MainActivity:** Exibe um layout com tema azul escuro (gradiente), centralizando o botão de obter localização, um card com os dados climáticos (temperatura em destaque, sensação térmica, condição do tempo e velocidade do vento), um campo de texto para observação e um switch para marcar como favorita. Um botão de acesso ao histórico está sempre disponível.

**HistoricoActivity:** Exibe a lista de consultas salvas em um `RecyclerView` com `LinearLayoutManager`. Cada item da lista é um `MaterialCardView` contendo todos os campos exigidos. Um `ChipGroup` com dois chips ("Todas" e "Favoritas") permite filtrar a lista.

### 3.4 Tratamento de Exceções e Validações

| Cenário | Tratamento Implementado |
|---------|------------------------|
| Permissão negada | AlertDialog com opção de abrir Configurações do app |
| GPS desativado / sem localização | Toast informativo e mensagem de status |
| Sem internet | Verificação prévia + AlertDialog com retry |
| Timeout da API | Mensagem específica "Tempo esgotado" |
| Erro HTTP da API | Mensagem com código do erro |
| Firebase não configurado | `Result.failure()` com mensagem em PT-BR |
| Salvar sem dados | Toast: "Obtenha localização e clima antes de salvar" |
| Excluir / Editar | Confirmação com AlertDialog antes de executar |

---

## 4. ROTEIRO DE TESTES E VALIDAÇÃO (BASEADO NA RUBRICA)

### Tabela de Cenários de Teste

| # | Cenário | Passos | Comportamento Esperado | Critério da Rubrica |
|---|---------|--------|----------------------|---------------------|
| 1 | Permissão concedida | Abrir app → Tocar "Obter Localização" → Conceder permissão | GPS ativa, coordenadas exibidas, dados climáticos carregados | GPS/Localização |
| 2 | Permissão negada | Abrir app → Tocar "Obter Localização" → Negar permissão | Diálogo informativo com botão "Abrir Configurações" | Validações e erros |
| 3 | Permissão permanentemente negada | Negar 2x → Tocar novamente | Diálogo direciona para Configurações do sistema | Validações e erros |
| 4 | Sem internet (API) | Desativar dados/Wi-Fi → Tocar "Obter Localização" | Alerta "Sem conexão" com opção de tentar novamente | Validações e erros |
| 5 | API indisponível | Simular erro de timeout | Mensagem "Tempo esgotado. Verifique sua conexão." | Validações e erros |
| 6 | Dados climáticos exibidos | Seguir cenário 1 | Temperatura, sensação, condição e vento visíveis no card | Uso real da API |
| 7 | Salvar sem dados de GPS/API | Tocar "Salvar" antes de obter localização | Toast: "Obtenha localização e clima antes de salvar" | Validações e erros |
| 8 | Cadastro bem-sucedido | Obter clima → Preencher observação → Salvar | "Consulta salva com sucesso!" e dados no Firestore | Persistência dos dados |
| 9 | Listagem "Todas" | Ir para Histórico → Chip "Todas" | RecyclerView exibe todas as consultas salvas | Funcionalidades obrigatórias |
| 10 | Filtro "Favoritas" | Histórico → Chip "Favoritas" | RecyclerView exibe apenas consultas marcadas como favoritas | Funcionalidades obrigatórias |
| 11 | Edição (clique curto) | Histórico → Tocar em um item | Diálogo com todos os dados + campo editável + switch favorita | Funcionalidades obrigatórias |
| 12 | Salvar edição | Clique curto → Alterar observação → "Salvar Alterações" | Dados atualizados no Firestore e lista recarregada | Persistência dos dados |
| 13 | Exclusão (clique longo) | Histórico → Pressionar longamente um item | AlertDialog de confirmação com detalhes do registro | Funcionalidades obrigatórias |
| 14 | Confirmar exclusão | Clique longo → "Excluir" | Item removido do Firestore e da lista imediatamente | Persistência dos dados |
| 15 | Cancelar exclusão | Clique longo → "Cancelar" | Nenhuma alteração realizada | Funcionalidades obrigatórias |

---

## 5. CONSIDERAÇÕES FINAIS

O desenvolvimento do aplicativo **Clima GPS** permitiu aplicar na prática os principais conceitos abordados na disciplina de Desenvolvimento Mobile: permissões em tempo de execução, uso do GPS via FusedLocationProviderClient, consumo assíncrono de API REST com Retrofit e Kotlin Coroutines, e persistência de dados em nuvem com Firebase Firestore.

O aplicativo atende integralmente a todos os requisitos funcionais especificados na avaliação: localização em tempo real, exibição dos dados climáticos (temperatura, sensação térmica, condição e vento), cadastro de consultas com observação e favorita, listagem com filtros, edição via clique curto e exclusão via clique longo — todos com tratamento adequado de erros e validações em português brasileiro.

Do ponto de vista técnico, o uso de Kotlin Coroutines com `lifecycleScope` garantiu operações assíncronas seguras e automaticamente canceladas ao encerrar a Activity. A arquitetura em camadas (network, repository, ui, adapter, util) facilitou a manutenção e a compreensão do código.

Como evoluções futuras, o aplicativo poderia incorporar: previsão do tempo para os próximos dias, notificações push de alertas climáticos, modo offline com cache local (Room Database), gráficos históricos de temperatura, e compartilhamento de consultas via redes sociais.

---

## REFERÊNCIAS

ANDROID DEVELOPERS. **FusedLocationProviderClient**. Disponível em: https://developer.android.com/reference/com/google/android/gms/location/FusedLocationProviderClient. Acesso em: dez. 2024.

ANDROID DEVELOPERS. **Request location permissions**. Disponível em: https://developer.android.com/training/location/permissions. Acesso em: dez. 2024.

ANDROID DEVELOPERS. **Kotlin Coroutines on Android**. Disponível em: https://developer.android.com/kotlin/coroutines. Acesso em: dez. 2024.

ANDROID DEVELOPERS. **RecyclerView**. Disponível em: https://developer.android.com/reference/androidx/recyclerview/widget/RecyclerView. Acesso em: dez. 2024.

FIREBASE. **Cloud Firestore**. Disponível em: https://firebase.google.com/docs/firestore. Acesso em: dez. 2024.

FIREBASE. **Get started with Cloud Firestore**. Disponível em: https://firebase.google.com/docs/firestore/quickstart. Acesso em: dez. 2024.

GOOGLE. **Retrofit**. SQUARE, Inc. Disponível em: https://square.github.io/retrofit/. Acesso em: dez. 2024.

OPEN-METEO. **Open-Meteo Forecast API Documentation**. Disponível em: https://open-meteo.com/en/docs. Acesso em: dez. 2024.

WORLD METEOROLOGICAL ORGANIZATION. **WMO No. 306: Manual on Codes**. Genebra: WMO, 2019. Disponível em: https://www.wmo.int/pages/prog/www/WMOCodes.html. Acesso em: dez. 2024.

KOTLIN. **Kotlin Documentation**. JetBrains. Disponível em: https://kotlinlang.org/docs/home.html. Acesso em: dez. 2024.

---

*Documento elaborado conforme ABNT NBR 14724:2011, NBR 10520:2002 e NBR 6023:2018.*
