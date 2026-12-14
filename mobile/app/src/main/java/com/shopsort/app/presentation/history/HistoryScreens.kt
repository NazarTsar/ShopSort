package com.shopsort.app.presentation.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shopsort.app.domain.model.HistoryRecord
import com.shopsort.app.domain.model.ResultStatus
import com.shopsort.app.presentation.classify.ResultCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val dateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
fun formatDate(millis: Long): String = dateFormat.format(Date(millis))

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmClear by remember { mutableStateOf(false) }

    when (val s = state) {
        HistoryUiState.Loading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        HistoryUiState.Empty -> Box(
            modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "Історія порожня.\nУспішні результати класифікації з'являться тут.",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        is HistoryUiState.Items -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Записів: ${s.records.size}", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                    TextButton(onClick = { confirmClear = true }) { Text("Очистити історію") }
                }
            }
            items(s.records, key = { it.id }) { record -> HistoryItem(record, onClick = { onOpen(record.id) }) }
        }
    }

    if (confirmClear) {
        ConfirmDialog(
            title = "Очистити історію?",
            text = "Усі збережені результати буде видалено з пристрою. Дію не можна скасувати.",
            onConfirm = { viewModel.clearAll(); confirmClear = false },
            onDismiss = { confirmClear = false },
        )
    }
}

@Composable
private fun HistoryItem(record: HistoryRecord, onClick: () -> Unit) {
    Card(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val r = record.result
            val suffix = when {
                r.userChoice != null -> " (обрано вами)"
                r.status == ResultStatus.UNCERTAIN -> " (невпевнено)"
                r.isFallback -> " (резервний режим)"
                else -> ""
            }
            Text(r.displayLabel + suffix, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(record.inputSummary, style = MaterialTheme.typography.bodyMedium)
            Text(formatDate(record.createdAt), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun HistoryDetailScreen(
    viewModel: HistoryViewModel,
    id: Long,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(id) { viewModel.openDetail(id) }
    val state by viewModel.detail.collectAsStateWithLifecycle()
    var confirmDelete by remember { mutableStateOf(false) }

    when (val s = state) {
        DetailUiState.Loading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        DetailUiState.NotFound -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Запис не знайдено (можливо, його видалено).")
        }
        is DetailUiState.Loaded -> Column(
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Збережено ${formatDate(s.record.createdAt)}", style = MaterialTheme.typography.labelMedium)
            Text("Вхідний опис", style = MaterialTheme.typography.labelMedium)
            Text(s.record.inputText, style = MaterialTheme.typography.bodyLarge)
            ResultCard(s.record.result, showTiming = false)
            Text(
                "Це історичний результат: він не перераховується повторно.",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Видалити запис")
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Видалити запис?",
            text = "Запис буде видалено з пристрою без можливості відновлення.",
            onConfirm = {
                viewModel.delete(id)
                confirmDelete = false
                onDeleted()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun ConfirmDialog(title: String, text: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Видалити") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Скасувати") } },
    )
}
