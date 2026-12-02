package app.sotaque.core

/** Estado de uma tela que carrega dados do core-api. */
sealed interface Loadable<out T> {
    data object Loading : Loadable<Nothing>

    data class Loaded<T>(val value: T) : Loadable<T>

    data class Failed(val message: String, val sessionExpired: Boolean = false) : Loadable<Nothing>
}

/** Roda [block] e transforma qualquer falha numa mensagem para o aluno. */
suspend fun <T> load(block: suspend () -> T): Loadable<T> =
    try {
        Loadable.Loaded(block())
    } catch (error: ApiError.Unauthorized) {
        Loadable.Failed(error.message.orEmpty(), sessionExpired = true)
    } catch (error: ApiError) {
        Loadable.Failed(error.message.orEmpty())
    } catch (error: kotlinx.coroutines.CancellationException) {
        throw error
    } catch (error: Exception) {
        // Rede fora, servidor desligado, JSON inesperado: o aluno só precisa saber que falhou.
        Loadable.Failed("Não consegui falar com o servidor. Confira a conexão.")
    }
