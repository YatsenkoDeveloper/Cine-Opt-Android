package com.cineopt.presentation.group

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupScreen(
    onSessionReady : (String) -> Unit,
    onBack         : () -> Unit,
    viewModel      : GroupViewModel = hiltViewModel()
) {
    val uiState       = viewModel.uiState.collectAsState().value
    val clipboardMgr  = LocalClipboardManager.current

    // Навігація коли сесія готова
    LaunchedEffect(uiState.readySessionCode) {
        uiState.readySessionCode?.let { code ->
            onSessionReady(code)
            viewModel.onNavigated()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title          = { Text("Вибір для компанії") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier            = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {

            // ── Блок 1: Показати свій share code ──────────────────
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text  = "Ваш код",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier          = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text     = uiState.myShareCode ?: "—",
                            style    = MaterialTheme.typography.displaySmall,
                            color    = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                uiState.myShareCode?.let { code ->
                                    clipboardMgr.setText(AnnotatedString(code))
                                }
                            }
                        ) {
                            Icon(
                                Icons.Default.ContentCopy,
                                contentDescription = "Копіювати код"
                            )
                        }
                    }
                    Text(
                        text  = "Поділіться цим кодом з другом",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider()

            // ── Блок 2: Створити нову сесію ───────────────────────
            Text(
                text  = "Створіть сесію та запросіть друга",
                style = MaterialTheme.typography.titleMedium
            )

            // Вибір методу агрегації
            Text(
                text  = "Метод підбору:",
                style = MaterialTheme.typography.bodyMedium
            )
            AggregationMethodSelector(
                selected = uiState.selectedMethod,
                onSelect = viewModel::selectMethod
            )

            Button(
                onClick  = viewModel::createSession,
                enabled  = !uiState.isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Group, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Створити сесію")
            }

            HorizontalDivider()

            // ── Блок 3: Приєднатись до існуючої сесії ─────────────
            Text(
                text  = "Або приєднайтесь до сесії друга",
                style = MaterialTheme.typography.titleMedium
            )

            OutlinedTextField(
                value         = uiState.joinCode,
                onValueChange = viewModel::updateJoinCode,
                label         = { Text("Код сесії") },
                placeholder   = { Text("Введіть код друга") },
                singleLine    = true,
                modifier      = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction      = ImeAction.Go
                ),
                keyboardActions = KeyboardActions(
                    onGo = { viewModel.joinSession() }
                )
            )

            OutlinedButton(
                onClick  = viewModel::joinSession,
                enabled  = uiState.joinCode.length >= 4 && !uiState.isLoading,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Приєднатись")
            }

            // Індикатор завантаження
            if (uiState.isLoading) {
                Box(
                    modifier         = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text  = uiState.loadingMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Помилка
            uiState.errorMessage?.let { error ->
                Text(
                    text  = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
fun AggregationMethodSelector(
    selected: String,
    onSelect: (String) -> Unit
) {
    val methods = listOf(
        "average"  to "Середнє — баланс між уподобаннями",
        "minimum"  to "Безпечний — не нав'яжемо небажане",
        "maximum"  to "Оптимістичний — максимум задоволення",
        "weighted" to "Зважений — хто більше оцінив, той вагоміший"
    )

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        methods.forEach { (key, label) ->
            Row(
                modifier          = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = selected == key,
                    onClick  = { onSelect(key) }
                )
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text  = when (key) {
                            "average"  -> "Середнє"
                            "minimum"  -> "Безпечний"
                            "maximum"  -> "Оптимістичний"
                            "weighted" -> "Зважений"
                            else       -> key
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text  = label.substringAfter("— "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
