package ru.nto.guestmanagement.mobile.ui.list

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import ru.nto.guestmanagement.mobile.data.ApiResult
import ru.nto.guestmanagement.mobile.data.RequestStatus
import ru.nto.guestmanagement.mobile.data.RequestSummary
import ru.nto.guestmanagement.mobile.data.RequestsApi
import ru.nto.guestmanagement.mobile.data.formatDate
import ru.nto.guestmanagement.mobile.data.formatInterval
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.TestIds
import ru.nto.guestmanagement.mobile.ui.common.StatusLabel
import ru.nto.guestmanagement.mobile.ui.common.containerViewModel
import ru.nto.guestmanagement.mobile.ui.refresh.RefreshGate
import ru.nto.guestmanagement.mobile.ui.refresh.ResumeEffect

internal enum class ListFilter(val label: String, val status: RequestStatus?) {
    ALL("Все", null),
    PENDING("На рассмотрении", RequestStatus.PENDING),
    APPROVED("Одобрены", RequestStatus.APPROVED),
    REJECTED("Отклонены", RequestStatus.REJECTED),
    CANCELLED("Отменены", RequestStatus.CANCELLED),
}

/**
 * Список заявок: фильтры, карточки, ручное обновление, перечитывание при возврате на экран и выход.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RequestListScreen(
    container: AppContainer,
    onOpenDetails: (Long) -> Unit,
    onAddRequest: () -> Unit,
    onLogout: () -> Unit,
    onSessionExpired: () -> Unit,
) {
    val viewModel = containerViewModel { RequestListViewModel(container) }
    ResumeEffect { viewModel.refresh(onSessionExpired) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(
                text = "Мои заявки",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = { viewModel.refresh(onSessionExpired) },
                    modifier = Modifier.testTag(TestIds.REQUESTS_REFRESH),
                ) { Text("Обновить") }
                TextButton(
                    onClick = onAddRequest,
                    modifier = Modifier.testTag(TestIds.REQUESTS_ADD),
                ) { Text("Новая заявка") }
                Spacer(Modifier.weight(1f))
                TextButton(
                    onClick = { viewModel.logout(onLogout) },
                    modifier = Modifier.testTag(TestIds.REQUESTS_LOGOUT),
                ) { Text("Выйти") }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ListFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = viewModel.filter == filter,
                        onClick = { viewModel.selectFilter(filter, onSessionExpired) },
                        label = { Text(filter.label) },
                        modifier = Modifier.testTag(filter.filterTag()),
                    )
                }
            }
            if (viewModel.offline && !viewModel.initialError) {
                Text(
                    text = "Нет связи",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .testTag(TestIds.REQUESTS_OFFLINE),
                )
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            val items = viewModel.items
            when {
                viewModel.initialError -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "Не удалось загрузить заявки",
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.testTag(TestIds.REQUESTS_ERROR),
                        )
                    }
                }

                items == null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                items.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Заявок нет",
                            modifier = Modifier.testTag(TestIds.REQUESTS_EMPTY),
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        itemsIndexed(items) { index, item ->
                            RequestCard(
                                index = index,
                                request = item,
                                onOpen = { onOpenDetails(item.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RequestCard(index: Int, request: RequestSummary, onOpen: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(TestIds.requestsPos(index))
            .pointerInput(request.id) { detectTapGestures(onTap = { onOpen() }) }
            .semantics { onClick(label = "Открыть заявку") { onOpen(); true } },
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = request.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(TestIds.REQUEST_NAME),
                )
                Spacer(Modifier.width(8.dp))
                StatusLabel(status = request.status, tag = TestIds.REQUEST_STATUS)
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formatDate(request.validFrom),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.testTag(TestIds.REQUEST_DATE),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = formatInterval(request.validFrom, request.validTo),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.testTag(TestIds.REQUEST_TIME),
                )
            }
        }
    }
}

private fun ListFilter.filterTag(): String = when (this) {
    ListFilter.ALL -> TestIds.REQUESTS_FILTER_ALL
    ListFilter.PENDING -> TestIds.REQUESTS_FILTER_PENDING
    ListFilter.APPROVED -> TestIds.REQUESTS_FILTER_APPROVED
    ListFilter.REJECTED -> TestIds.REQUESTS_FILTER_REJECTED
    ListFilter.CANCELLED -> TestIds.REQUESTS_FILTER_CANCELLED
}

internal class RequestListViewModel(private val container: AppContainer) : ViewModel() {
    private val api = RequestsApi(container.httpClient)
    private val gate = RefreshGate()

    var filter by mutableStateOf(ListFilter.ALL)
        private set
    var items by mutableStateOf<List<RequestSummary>?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var initialError by mutableStateOf(false)
        private set
    var offline by mutableStateOf(false)
        private set

    fun refresh(onSessionExpired: () -> Unit) = load(onSessionExpired)

    fun selectFilter(filter: ListFilter, onSessionExpired: () -> Unit) {
        if (this.filter == filter) return
        this.filter = filter
        gate.cancel()
        load(onSessionExpired)
    }

    fun logout(onLogout: () -> Unit) {
        gate.cancel()
        viewModelScope.launch {
            container.session.clear()
            onLogout()
        }
    }

    private fun load(onSessionExpired: () -> Unit) {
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

            when (val result = api.list(code, filter.status)) {
                is ApiResult.Success -> {
                    items = result.value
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
                    if (items == null) initialError = true else offline = true
                }
            }
            loading = false
        }
    }
}
