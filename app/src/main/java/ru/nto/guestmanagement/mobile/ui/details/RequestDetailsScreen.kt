package ru.nto.guestmanagement.mobile.ui.details

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.nto.guestmanagement.mobile.data.ApiResult
import ru.nto.guestmanagement.mobile.data.RequestDetails
import ru.nto.guestmanagement.mobile.data.RequestStatus
import ru.nto.guestmanagement.mobile.data.RequestsApi
import ru.nto.guestmanagement.mobile.data.formatDateTime
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.TestIds
import ru.nto.guestmanagement.mobile.ui.common.StatusLabel
import ru.nto.guestmanagement.mobile.ui.common.containerViewModel
import ru.nto.guestmanagement.mobile.ui.refresh.RefreshGate
import ru.nto.guestmanagement.mobile.ui.refresh.ResumeEffect

/**
 * Детали заявки: все поля, комментарий охраны, отмена с подтверждением, обновление и возврат.
 */
@Composable
fun RequestDetailsScreen(
    container: AppContainer,
    requestId: Long,
    onBack: () -> Unit,
    onSessionExpired: () -> Unit,
) {
    val viewModel = containerViewModel { RequestDetailsViewModel(container, requestId) }
    ResumeEffect { viewModel.refresh(onSessionExpired) }

    val details = viewModel.details

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onBack,
                modifier = Modifier.testTag(TestIds.DETAILS_BACK),
            ) { Text("Назад") }
            Spacer(Modifier.weight(1f))
            TextButton(
                onClick = { viewModel.refresh(onSessionExpired) },
                modifier = Modifier.testTag(TestIds.DETAILS_REFRESH),
            ) { Text("Обновить") }
        }

        if (details?.status == RequestStatus.PENDING) {
            TextButton(
                onClick = viewModel::startCancelConfirmation,
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .testTag(TestIds.DETAILS_CANCEL),
            ) { Text("Отменить заявку") }
        }

        viewModel.cancelError?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag(TestIds.DETAILS_CANCEL_ERROR),
            )
        }

        if (viewModel.confirming && details?.status == RequestStatus.PENDING) {
            CancelConfirmation(
                onConfirm = { viewModel.confirmCancel(onSessionExpired) },
                onDismiss = viewModel::dismissCancelConfirmation,
            )
        }

        when {
            details != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    if (viewModel.offline) {
                        Text(
                            text = "Нет связи",
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(TestIds.DETAILS_OFFLINE),
                        )
                        Spacer(Modifier.height(8.dp))
                    }

                    Field("Номер", details.id.toString(), TestIds.DETAILS_ID)
                    Field("Гость", details.fullName, TestIds.DETAILS_NAME)
                    Field("Телефон", details.phone, TestIds.DETAILS_PHONE)
                    details.organization?.takeIf { it.isNotBlank() }?.let {
                        Field("Организация", it, TestIds.DETAILS_ORGANIZATION)
                    }
                    Field("Цель визита", details.purpose, TestIds.DETAILS_PURPOSE)
                    Field("Начало", formatDateTime(details.validFrom), TestIds.DETAILS_VALID_FROM)
                    Field("Окончание", formatDateTime(details.validTo), TestIds.DETAILS_VALID_TO)

                    Text(
                        text = "Статус",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    StatusLabel(status = details.status, tag = TestIds.DETAILS_STATUS)
                    Spacer(Modifier.height(12.dp))

                    Field("Создана", formatDateTime(details.createdAt), TestIds.DETAILS_CREATED_AT)
                    Field("Изменена", formatDateTime(details.updatedAt), TestIds.DETAILS_UPDATED_AT)

                    if (details.status == RequestStatus.REJECTED) {
                        details.comment?.let {
                            Field("Комментарий охраны", it, TestIds.DETAILS_COMMENT)
                        }
                    }
                }
            }

            viewModel.initialError -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Не удалось загрузить заявку",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag(TestIds.DETAILS_ERROR),
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.refresh(onSessionExpired) },
                        modifier = Modifier.testTag(TestIds.DETAILS_RETRY),
                    ) { Text("Повторить") }
                }
            }

            else -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}

@Composable
private fun Field(label: String, value: String, tag: String) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.testTag(tag),
        )
    }
}

@Composable
private fun CancelConfirmation(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Отменить заявку?",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "Отменённую заявку нельзя вернуть.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Row {
                TextButton(
                    onClick = onConfirm,
                    modifier = Modifier.testTag(TestIds.DETAILS_CANCEL_CONFIRM),
                ) { Text("Отменить заявку") }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag(TestIds.DETAILS_CANCEL_DISMISS),
                ) { Text("Назад") }
            }
        }
    }
}

internal class RequestDetailsViewModel(
    private val container: AppContainer,
    private val requestId: Long,
) : ViewModel() {
    private val api = RequestsApi(container.httpClient)
    private val gate = RefreshGate()

    var details by mutableStateOf<RequestDetails?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var initialError by mutableStateOf(false)
        private set
    var offline by mutableStateOf(false)
        private set
    var cancelError by mutableStateOf<String?>(null)
        private set
    var confirming by mutableStateOf(false)
        private set
    var cancelling by mutableStateOf(false)
        private set

    fun refresh(onSessionExpired: () -> Unit) {
        gate.launch(viewModelScope) {
            loading = true
            initialError = false
            offline = false

            val code = container.session.current()
            if (code == null) {
                loading = false
                onSessionExpired()
                return@launch
            }

            when (val result = api.get(code, requestId)) {
                is ApiResult.Success -> {
                    details = result.value
                    initialError = false
                    offline = false
                }
                ApiResult.Unauthorized -> {
                    loading = false
                    container.session.clear()
                    onSessionExpired()
                    return@launch
                }
                else -> {
                    if (details == null) initialError = true else offline = true
                }
            }
            loading = false
        }
    }

    fun startCancelConfirmation() {
        confirming = true
    }

    fun dismissCancelConfirmation() {
        confirming = false
    }

    fun confirmCancel(onSessionExpired: () -> Unit) {
        if (cancelling) return
        confirming = false
        cancelling = true
        cancelError = null
        viewModelScope.launch {
            val code = container.session.current()
            if (code == null) {
                cancelling = false
                onSessionExpired()
                return@launch
            }

            when (val result = api.cancel(code, requestId)) {
                is ApiResult.Success -> {
                    details = result.value
                    cancelError = null
                }
                is ApiResult.Conflict -> {
                    cancelError = "Заявка уже рассмотрена"
                    when (val refreshed = api.get(code, requestId)) {
                        is ApiResult.Success -> details = refreshed.value
                        ApiResult.Unauthorized -> {
                            cancelling = false
                            container.session.clear()
                            onSessionExpired()
                            return@launch
                        }
                        else -> Unit
                    }
                }
                ApiResult.Network -> cancelError = "Не удалось отменить заявку: нет связи"
                ApiResult.Unauthorized -> {
                    cancelling = false
                    container.session.clear()
                    onSessionExpired()
                    return@launch
                }
                else -> cancelError = "Не удалось отменить заявку. Попробуйте ещё раз"
            }
            cancelling = false
        }
    }
}
