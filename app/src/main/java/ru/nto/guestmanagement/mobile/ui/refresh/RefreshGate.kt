package ru.nto.guestmanagement.mobile.ui.refresh

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Защита от повторных обновлений: пока запущенное через [launch] обновление выполняется, новый запуск игнорируется
 * (возвращает `null`), второй запрос не создаётся. [cancel] прерывает текущее обновление.
 */
class RefreshGate {
    private var job: Job? = null

    @Synchronized
    fun launch(scope: CoroutineScope, block: suspend () -> Unit): Job? {
        val current = job
        if (current != null && current.isActive) return null

        val started = scope.launch { block() }
        job = started
        started.invokeOnCompletion {
            synchronized(this@RefreshGate) {
                if (job === started) job = null
            }
        }
        return started
    }

    @Synchronized
    fun cancel() {
        job?.cancel()
        job = null
    }
}
