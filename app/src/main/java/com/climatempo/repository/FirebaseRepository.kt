package com.climatempo.repository

import com.climatempo.model.ConsultaClimatica
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

class FirebaseRepository {

    companion object {
        private const val COLECAO = "consultas_climaticas"
    }

    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
    private val colecao get() = db.collection(COLECAO)

    suspend fun salvar(consulta: ConsultaClimatica): Result<String> {
        return try {
            val doc = colecao.add(consulta).await()
            Result.success(doc.id)
        } catch (e: Exception) {
            Result.failure(Exception("Erro ao salvar no Firebase: ${e.message}", e))
        }
    }

    suspend fun listarTodas(): Result<List<ConsultaClimatica>> {
        return try {
            val snapshot = colecao
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .await()
            Result.success(snapshot.toObjects(ConsultaClimatica::class.java))
        } catch (e: Exception) {
            Result.failure(Exception("Erro ao buscar consultas: ${e.message}", e))
        }
    }

    suspend fun listarFavoritas(): Result<List<ConsultaClimatica>> {
        return try {
            val snapshot = colecao
                .whereEqualTo("favorita", true)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .await()
            Result.success(snapshot.toObjects(ConsultaClimatica::class.java))
        } catch (e: Exception) {
            Result.failure(Exception("Erro ao buscar favoritas: ${e.message}", e))
        }
    }

    suspend fun atualizar(id: String, observacao: String, favorita: Boolean): Result<Unit> {
        return try {
            colecao.document(id)
                .update(mapOf("observacao" to observacao, "favorita" to favorita))
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("Erro ao atualizar consulta: ${e.message}", e))
        }
    }

    suspend fun excluir(id: String): Result<Unit> {
        return try {
            colecao.document(id).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("Erro ao excluir consulta: ${e.message}", e))
        }
    }
}
