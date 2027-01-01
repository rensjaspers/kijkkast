package nl.rensjaspers.kijkkast.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.job
import kotlinx.coroutines.launch

class SessionWork(applicationScope: CoroutineScope) {
    private val scope = CoroutineScope(applicationScope.coroutineContext + SupervisorJob(applicationScope.coroutineContext.job))

    fun launch(block: suspend () -> Unit): Job = scope.launch { block() }

    fun cancelAll() = scope.coroutineContext.job.cancelChildren()
}
