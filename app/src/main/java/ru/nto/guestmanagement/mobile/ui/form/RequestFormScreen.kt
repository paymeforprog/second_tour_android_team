package ru.nto.guestmanagement.mobile.ui.form

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale
import kotlinx.coroutines.launch
import ru.nto.guestmanagement.mobile.data.ApiResult
import ru.nto.guestmanagement.mobile.data.CreateRequestBody
import ru.nto.guestmanagement.mobile.data.RequestsApi
import ru.nto.guestmanagement.mobile.data.toApi
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.TestIds
import ru.nto.guestmanagement.mobile.ui.common.containerViewModel

private val datePattern = Regex("^\\d{2}\\.\\d{2}\\.\\d{4}$")
private val timePattern = Regex("^\\d{2}:\\d{2}$")
private val phonePattern = Regex("^\\+7\\d{10}$")
private val dateFormatter = DateTimeFormatter.ofPattern("dd.MM.uuuu", Locale.ROOT)
    .withResolverStyle(ResolverStyle.STRICT)
private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
    .withResolverStyle(ResolverStyle.STRICT)

internal enum class FormField {
    FULL_NAME, PHONE, ORGANIZATION, PURPOSE, DATE, TIME_FROM, TIME_TO,
}

/**
 * Форма новой заявки: поля, клиентская валидация, ошибки сервера и защита от повторной отправки.
 */
@Composable
fun RequestFormScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onCreated: () -> Unit,
    onSessionExpired: () -> Unit,
) {
    val viewModel = containerViewModel { RequestFormViewModel(container) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onBack,
                modifier = Modifier.testTag(TestIds.FORM_BACK),
            ) { Text("Назад") }
            Text(
                text = "Новая заявка",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 8.dp),
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            FormTextField(
                value = viewModel.fullName,
                label = "ФИО гостя",
                tag = TestIds.FORM_FULL_NAME,
                error = viewModel.errorFor(TestIds.FORM_ERROR_FULL_NAME),
                onValueChange = { viewModel.update(FormField.FULL_NAME, it) },
            )
            FormTextField(
                value = viewModel.phone,
                label = "Телефон (+7XXXXXXXXXX)",
                tag = TestIds.FORM_PHONE,
                error = viewModel.errorFor(TestIds.FORM_ERROR_PHONE),
                onValueChange = { viewModel.update(FormField.PHONE, it) },
            )
            FormTextField(
                value = viewModel.organization,
                label = "Организация (необязательно)",
                tag = TestIds.FORM_ORGANIZATION,
                error = viewModel.errorFor(TestIds.FORM_ERROR_ORGANIZATION),
                onValueChange = { viewModel.update(FormField.ORGANIZATION, it) },
            )
            FormTextField(
                value = viewModel.purpose,
                label = "Цель посещения",
                tag = TestIds.FORM_PURPOSE,
                error = viewModel.errorFor(TestIds.FORM_ERROR_PURPOSE),
                onValueChange = { viewModel.update(FormField.PURPOSE, it) },
            )
            FormTextField(
                value = viewModel.date,
                label = "Дата (ДД.ММ.ГГГГ)",
                tag = TestIds.FORM_DATE,
                error = viewModel.errorFor(TestIds.FORM_ERROR_DATE),
                onValueChange = { viewModel.update(FormField.DATE, it) },
            )
            FormTextField(
                value = viewModel.timeFrom,
                label = "Начало (ЧЧ:ММ)",
                tag = TestIds.FORM_TIME_FROM,
                error = viewModel.errorFor(TestIds.FORM_ERROR_VALID_FROM),
                onValueChange = { viewModel.update(FormField.TIME_FROM, it) },
            )
            FormTextField(
                value = viewModel.timeTo,
                label = "Окончание (ЧЧ:ММ)",
                tag = TestIds.FORM_TIME_TO,
                error = viewModel.errorFor(TestIds.FORM_ERROR_VALID_TO),
                onValueChange = { viewModel.update(FormField.TIME_TO, it) },
            )

            if (viewModel.loading) {
                Spacer(Modifier.height(8.dp))
                CircularProgressIndicator(
                    modifier = Modifier.testTag(TestIds.FORM_LOADING),
                )
            }

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { viewModel.submit(onCreated, onSessionExpired) },
                enabled = !viewModel.loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(TestIds.FORM_SUBMIT),
            ) { Text("Отправить") }

            viewModel.commonError?.let { message ->
                Spacer(Modifier.height(12.dp))
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(TestIds.FORM_ERROR_COMMON),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun FormTextField(
    value: String,
    label: String,
    tag: String,
    error: String?,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        isError = error != null,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
    )
    if (error != null) {
        Text(
            text = error,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
                .testTag(errorTagFor(tag)),
        )
    }
    Spacer(Modifier.height(8.dp))
}

private fun errorTagFor(fieldTag: String): String = when (fieldTag) {
    TestIds.FORM_FULL_NAME -> TestIds.FORM_ERROR_FULL_NAME
    TestIds.FORM_PHONE -> TestIds.FORM_ERROR_PHONE
    TestIds.FORM_ORGANIZATION -> TestIds.FORM_ERROR_ORGANIZATION
    TestIds.FORM_PURPOSE -> TestIds.FORM_ERROR_PURPOSE
    TestIds.FORM_DATE -> TestIds.FORM_ERROR_DATE
    TestIds.FORM_TIME_FROM -> TestIds.FORM_ERROR_VALID_FROM
    TestIds.FORM_TIME_TO -> TestIds.FORM_ERROR_VALID_TO
    else -> fieldTag
}

internal class RequestFormViewModel(private val container: AppContainer) : ViewModel() {
    private val api = RequestsApi(container.httpClient)

    var fullName by mutableStateOf("")
        private set
    var phone by mutableStateOf("")
        private set
    var organization by mutableStateOf("")
        private set
    var purpose by mutableStateOf("")
        private set
    var date by mutableStateOf("")
        private set
    var timeFrom by mutableStateOf("")
        private set
    var timeTo by mutableStateOf("")
        private set

    var loading by mutableStateOf(false)
        private set
    var commonError by mutableStateOf<String?>(null)
        private set

    private var attempted by mutableStateOf(false)
    private var clientErrors by mutableStateOf<Map<String, String>>(emptyMap())
    private var serverErrors by mutableStateOf<Map<String, String>>(emptyMap())

    fun errorFor(tag: String): String? = clientErrors[tag] ?: serverErrors[tag]

    fun update(field: FormField, value: String) {
        when (field) {
            FormField.FULL_NAME -> fullName = value
            FormField.PHONE -> phone = value
            FormField.ORGANIZATION -> organization = value
            FormField.PURPOSE -> purpose = value
            FormField.DATE -> date = value
            FormField.TIME_FROM -> timeFrom = value
            FormField.TIME_TO -> timeTo = value
        }

        val serverKey = when (field) {
            FormField.FULL_NAME -> TestIds.FORM_ERROR_FULL_NAME
            FormField.PHONE -> TestIds.FORM_ERROR_PHONE
            FormField.ORGANIZATION -> TestIds.FORM_ERROR_ORGANIZATION
            FormField.PURPOSE -> TestIds.FORM_ERROR_PURPOSE
            FormField.DATE -> TestIds.FORM_ERROR_DATE
            FormField.TIME_FROM -> TestIds.FORM_ERROR_VALID_FROM
            FormField.TIME_TO -> TestIds.FORM_ERROR_VALID_TO
        }
        if (serverErrors.containsKey(serverKey)) {
            serverErrors = serverErrors - serverKey
        }

        if (attempted) {
            clientErrors = validate(container.timeProvider.now())
        }
    }

    fun submit(onCreated: () -> Unit, onSessionExpired: () -> Unit) {
        if (loading) return
        commonError = null
        attempted = true
        val errors = validate(container.timeProvider.now())
        clientErrors = errors
        if (errors.isNotEmpty()) return

        val body = buildBody() ?: return
        loading = true
        viewModelScope.launch {
            val code = container.session.current()
            if (code == null) {
                loading = false
                onSessionExpired()
                return@launch
            }

            when (val result = api.create(code, body)) {
                is ApiResult.Success -> {
                    loading = false
                    onCreated()
                    return@launch
                }
                ApiResult.Unauthorized -> {
                    loading = false
                    container.session.clear()
                    onSessionExpired()
                    return@launch
                }
                is ApiResult.FieldErrors -> {
                    serverErrors = result.errors.mapNotNull { (key, message) ->
                        serverKeyFor(key)?.let { it to message }
                    }.toMap()
                }
                is ApiResult.Conflict -> {
                    commonError = "На это время уже есть заявка для указанного телефона"
                }
                ApiResult.Network -> {
                    commonError = "Не удалось отправить заявку. Проверьте соединение и повторите попытку"
                }
                else -> {
                    commonError = "Не удалось отправить заявку. Попробуйте ещё раз"
                }
            }
            loading = false
        }
    }

    private fun validate(now: LocalDateTime): Map<String, String> {
        val errors = LinkedHashMap<String, String>()

        val name = fullName.trim()
        if (name.length !in 5..150) {
            errors[TestIds.FORM_ERROR_FULL_NAME] = "ФИО должно содержать от 5 до 150 символов"
        }

        val phoneValue = phone.trim()
        if (!phonePattern.matches(phoneValue)) {
            errors[TestIds.FORM_ERROR_PHONE] = "Укажите телефон в формате +7XXXXXXXXXX"
        }

        val organizationValue = organization.trim()
        if (organizationValue.length > 150) {
            errors[TestIds.FORM_ERROR_ORGANIZATION] = "Организация — не более 150 символов"
        }

        val purposeValue = purpose.trim()
        if (purposeValue.length !in 5..200) {
            errors[TestIds.FORM_ERROR_PURPOSE] = "Цель должна содержать от 5 до 200 символов"
        }

        val parsedDate = parseDate(date.trim())
        if (parsedDate == null) {
            errors[TestIds.FORM_ERROR_DATE] = "Введите существующую дату в формате ДД.ММ.ГГГГ"
        }

        val parsedFromTime = parseTime(timeFrom.trim())
        val parsedToTime = parseTime(timeTo.trim())

        var parsedFrom: LocalDateTime? = null
        if (parsedFromTime == null) {
            errors[TestIds.FORM_ERROR_VALID_FROM] = "Введите время начала в формате ЧЧ:ММ"
        } else if (parsedDate != null) {
            val candidate = LocalDateTime.of(parsedDate, parsedFromTime)
            parsedFrom = candidate
            if (candidate.isBefore(now)) {
                errors[TestIds.FORM_ERROR_VALID_FROM] = "Начало не может быть раньше текущего времени"
            }
        }

        if (parsedToTime == null) {
            errors[TestIds.FORM_ERROR_VALID_TO] = "Введите время окончания в формате ЧЧ:ММ"
        } else if (parsedDate != null && parsedFrom != null) {
            val candidate = LocalDateTime.of(parsedDate, parsedToTime)
            if (!candidate.isAfter(parsedFrom) || candidate.toLocalDate() != parsedDate) {
                errors[TestIds.FORM_ERROR_VALID_TO] = "Окончание должно быть позже начала"
            }
        }

        return errors
    }

    private fun buildBody(): CreateRequestBody? {
        val parsedDate = parseDate(date.trim()) ?: return null
        val parsedFrom = parseTime(timeFrom.trim()) ?: return null
        val parsedTo = parseTime(timeTo.trim()) ?: return null
        return CreateRequestBody(
            fullName = fullName.trim(),
            phone = phone.trim(),
            organization = organization.trim().ifEmpty { null },
            purpose = purpose.trim(),
            validFrom = LocalDateTime.of(parsedDate, parsedFrom).toApi(),
            validTo = LocalDateTime.of(parsedDate, parsedTo).toApi(),
        )
    }

    private fun serverKeyFor(key: String): String? = when (key) {
        "fullName" -> TestIds.FORM_ERROR_FULL_NAME
        "phone" -> TestIds.FORM_ERROR_PHONE
        "organization" -> TestIds.FORM_ERROR_ORGANIZATION
        "purpose" -> TestIds.FORM_ERROR_PURPOSE
        "validFrom" -> TestIds.FORM_ERROR_VALID_FROM
        "validTo" -> TestIds.FORM_ERROR_VALID_TO
        else -> null
    }
}

private fun parseDate(value: String): LocalDate? {
    if (!datePattern.matches(value)) return null
    return try {
        LocalDate.parse(value, dateFormatter)
    } catch (e: Exception) {
        null
    }
}

private fun parseTime(value: String): LocalTime? {
    if (!timePattern.matches(value)) return null
    return try {
        LocalTime.parse(value, timeFormatter)
    } catch (e: Exception) {
        null
    }
}
