package com.shopsort.app.presentation.classify

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shopsort.app.domain.model.Alternative
import com.shopsort.app.domain.model.Classification
import com.shopsort.app.domain.model.ResultStatus
import com.shopsort.app.domain.usecase.ClassifyProductUseCase
import java.util.Locale

@Composable
fun ClassifyScreen(viewModel: ClassifyViewModel, modifier: Modifier = Modifier) {
    val text by viewModel.text.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val loading = state is ClassifyUiState.Loading

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Опишіть товар, і AI визначить його категорію", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = text,
            onValueChange = viewModel::onTextChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Опис товару") },
            placeholder = { Text("Напр.: Кросівки Nike для бігу, розмір 42, 3499 грн") },
            minLines = 3,
            enabled = !loading,
            supportingText = { Text("${text.trim().length}/${ClassifyProductUseCase.MAX_LENGTH}") },
        )
        Button(
            onClick = viewModel::classify,
            enabled = !loading && text.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Визначити категорію") }

        when (val s = state) {
            ClassifyUiState.Idle -> HintCard()
            ClassifyUiState.Loading -> LoadingCard()
            is ClassifyUiState.Success -> ResultCard(
                s.result,
                onNew = viewModel::reset,
                onChoose = viewModel::choose,
                saved = s.historyId != null,
            )
            is ClassifyUiState.NoResult -> NoResultCard(s.explanation, onEdit = viewModel::editInput, onNew = viewModel::reset)
            is ClassifyUiState.Error -> ErrorCard(s, onRetry = viewModel::retry)
        }
    }
}

@Composable
private fun HintCard() {
    Card(Modifier.fillMaxWidth()) {
        Text(
            "Підтримуються 10 категорій: електроніка, одяг, взуття, продукти, побутова хімія, " +
                "краса, дім і сад, спорт, дитячі товари, книги. Не вводьте персональні дані.",
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun LoadingCard() {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CircularProgressIndicator(Modifier.size(24.dp))
        Text("AI аналізує опис…")
    }
}

@Composable
fun ResultCard(
    result: Classification,
    onNew: (() -> Unit)? = null,
    showTiming: Boolean = true,
    onChoose: ((Alternative) -> Unit)? = null,
    saved: Boolean = true,
) {
    val uncertain = result.status == ResultStatus.UNCERTAIN
    val awaitingChoice = uncertain && result.userChoice == null
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (awaitingChoice) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            when {
                awaitingChoice -> {
                    Text("Модель не впевнена", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(result.explanation, style = MaterialTheme.typography.bodyMedium)
                    result.alternatives.forEach { alt ->
                        OutlinedButton(
                            onClick = { onChoose?.invoke(alt) },
                            enabled = onChoose != null,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("${alt.categoryLabel} · ${(alt.confidence * 100).toInt()}%") }
                    }
                }
                else -> {
                    Text(
                        if (result.userChoice != null) "Категорія (обрано вами)" else "Категорія",
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Text(result.displayLabel, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    ConfidenceLine(result)
                    if (result.userChoice == null) Text(result.explanation, style = MaterialTheme.typography.bodyMedium)
                }
            }
            val fields = buildList {
                result.extracted.brand?.let { add("Бренд: $it") }
                result.extracted.price?.let {
                    add("Ціна: ${String.format(Locale.US, "%.2f", it)} ${result.extracted.currency ?: ""}".trim())
                }
                result.extracted.amount?.let { add("Обсяг/кількість: $it") }
            }
            if (fields.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text("Виділені поля", style = MaterialTheme.typography.labelMedium)
                fields.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
            }
            if (showTiming) {
                Text("Час обробки на сервері: ${result.processingMs} мс", style = MaterialTheme.typography.bodySmall)
                if (saved) Text("Результат збережено в історії", style = MaterialTheme.typography.bodySmall)
            }
            if (onNew != null) {
                OutlinedButton(onClick = onNew, modifier = Modifier.fillMaxWidth()) { Text("Нова перевірка") }
            }
        }
    }
}

@Composable
private fun ConfidenceLine(result: Classification) {
    val text = when {
        result.isFallback -> "Резервний режим: відповідь правил за ключовими словами, оцінка впевненості недоступна."
        result.userChoice != null ->
            "Модель вагалася: ${result.categoryLabel} ${(result.confidence * 100).toInt()}%. Остаточний вибір за вами."
        else -> "Впевненість моделі: ${(result.confidence * 100).toInt()}% (оцінка LogisticRegression, не гарантія)"
    }
    Text(text, style = MaterialTheme.typography.bodySmall)
}

/** Лаба 6: обробку виконано, але придатного результату немає. Це не технічна помилка. */
@Composable
private fun NoResultCard(explanation: String, onEdit: () -> Unit, onNew: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Категорію не визначено", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(explanation, style = MaterialTheme.typography.bodyMedium)
            Text("Результат не зберігається в історії.", style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onEdit) { Text("Уточнити опис") }
                OutlinedButton(onClick = onNew) { Text("Почати заново") }
            }
        }
    }
}

@Composable
private fun ErrorCard(state: ClassifyUiState.Error, onRetry: () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(state.message, style = MaterialTheme.typography.bodyMedium)
            if (state.retryable) {
                Button(onClick = onRetry) { Text("Повторити") }
            } else {
                Text("Виправте опис і спробуйте знову.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
