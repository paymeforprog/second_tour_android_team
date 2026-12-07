package ru.nto.guestmanagement.mobile.ui.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.nto.guestmanagement.mobile.data.ApiResult
import ru.nto.guestmanagement.mobile.data.RequestsApi
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.TestIds
import ru.nto.guestmanagement.mobile.ui.common.containerViewModel

private val codePattern = Regex("^[A-Za-z0-9]{4}$")

internal fun isValidCode(value: String): Boolean = codePattern.matches(value)

/**
 * Экран входа: проверка формата кода, запрос `/auth`, сохранение кода и сообщение об истёкшей сессии.
 * Сохранённый код позволяет пропустить экран без повторного запроса `/auth`.
 */
@Composable
fun LoginScreen(container: AppContainer, sessionExpired: Boolean, onLoggedIn: () -> Unit) {
    val viewModel = containerViewModel { LoginViewModel(container) }
    LaunchedEffect(Unit) { viewModel.start(onLoggedIn) }

    if (viewModel.checkingSavedCode) return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Вход",
            style = MaterialTheme.typography.headlineMedium,
        )
        Spacer(Modifier.height(24.dp))

        if (sessionExpired) {
            Text(
                text = "Сессия завершена",
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(TestIds.AUTH_SESSION_EXPIRED),
            )
            Spacer(Modifier.height(12.dp))
        }

        OutlinedTextField(
            value = viewModel.code,
            onValueChange = viewModel::onCodeChanged,
            label = { Text("Код сотрудника") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(TestIds.AUTH_CODE),
        )
        Spacer(Modifier.height(16.dp))

        Button(
            onClick = { viewModel.submit(onLoggedIn) },
            enabled = isValidCode(viewModel.code) && !viewModel.loading,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(TestIds.AUTH_SUBMIT),
        ) {
            Text("Войти")
        }

        if (viewModel.loading) {
            Spacer(Modifier.height(16.dp))
            CircularProgressIndicator(
                modifier = Modifier.testTag(TestIds.AUTH_LOADING),
            )
        }

        viewModel.error?.let { message ->
            Spacer(Modifier.height(16.dp))
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(TestIds.AUTH_ERROR),
            )
        }
    }
}

internal class LoginViewModel(private val container: AppContainer) : ViewModel() {
    private val api = RequestsApi(container.httpClient)

    var code by mutableStateOf("")
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var checkingSavedCode by mutableStateOf(true)
        private set

    private var started = false

    fun start(onLoggedIn: () -> Unit) {
        if (started) return
        started = true
        viewModelScope.launch {
            if (container.session.current() != null) {
                onLoggedIn()
            } else {
                checkingSavedCode = false
            }
        }
    }

    fun onCodeChanged(value: String) {
        code = value
        error = null
    }

    fun submit(onLoggedIn: () -> Unit) {
        if (loading || !isValidCode(code)) return
        loading = true
        error = null
        viewModelScope.launch {
            when (val result = api.auth(code)) {
                is ApiResult.Success -> {
                    container.session.save(code)
                    onLoggedIn()
                }
                ApiResult.Unauthorized -> error = "Неверный код"
                ApiResult.Network -> error = "Нет связи с сервером. Попробуйте ещё раз"
                else -> error = "Не удалось войти. Попробуйте ещё раз"
            }
            loading = false
        }
    }
}
