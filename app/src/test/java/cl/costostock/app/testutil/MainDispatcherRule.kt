package cl.costostock.app.testutil

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Los ViewModel lanzan corrutinas en Dispatchers.Main, que no existe en la JVM de las pruebas.
 * Esta regla lo reemplaza por un dispatcher de pruebas antes de cada test y lo restaura después.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    private val dispatcher: TestDispatcher = UnconfinedTestDispatcher()
) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}

/**
 * Los uiState usan stateIn(WhileSubscribed): solo se calculan si alguien los observa.
 * Esta función los observa en segundo plano durante la prueba, como lo haría la pantalla.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun <T> TestScope.observar(flujo: StateFlow<T>) {
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flujo.collect {} }
}
