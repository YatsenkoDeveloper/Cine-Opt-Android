package com.cineopt.presentation.group

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.cineopt.data.remote.dto.RecommendationDto
import com.cineopt.data.remote.dto.SessionMemberDto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupResultScreen(
    sessionCode : String,
    onBack      : () -> Unit,
    viewModel   : GroupResultViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(sessionCode) {
        viewModel.loadSession(sessionCode)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Фільми для компанії") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refresh(sessionCode) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Оновити")
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                uiState.isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                uiState.isWaiting -> {
                    // Сесія ще не готова — чекаємо другого учасника
                    Column(
                        modifier            = Modifier
                            .align(Alignment.Center)
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text      = "Очікуємо приєднання учасників...",
                            style     = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text      = "Код сесії: ${uiState.sessionCode}",
                            style     = MaterialTheme.typography.headlineSmall,
                            color     = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text      = "Поділіться кодом з другом",
                            style     = MaterialTheme.typography.bodyMedium,
                            color     = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = { viewModel.refresh(sessionCode) }) {
                            Text("Перевірити")
                        }
                    }
                }

                uiState.errorMessage != null -> {
                    Column(
                        modifier            = Modifier
                            .align(Alignment.Center)
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text      = uiState.errorMessage!!,
                            color     = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { viewModel.refresh(sessionCode) }) {
                            Text("Спробувати знову")
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier            = Modifier.fillMaxSize(),
                        contentPadding      = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Учасники сесії
                        item {
                            MembersCard(
                                members           = uiState.members,
                                aggregationMethod = uiState.aggregationMethod
                            )
                        }

                        // Вибір методу агрегації (можна змінити і перерахувати)
                        item {
                            AggregationMethodCard(
                                current    = uiState.aggregationMethod,
                                isLoading  = uiState.isRecalculating,
                                onRecalculate = { method ->
                                    viewModel.recalculate(sessionCode, method)
                                }
                            )
                        }

                        item {
                            Text(
                                text  = "Рекомендовані фільми",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }

                        itemsIndexed(uiState.recommendations) { index, rec ->
                            GroupRecommendationCard(
                                rank           = index + 1,
                                recommendation = rec
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MembersCard(
    members           : List<SessionMemberDto>,
    aggregationMethod : String
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text  = "Учасники (${members.size})",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            members.forEach { member ->
                Row(
                    modifier          = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color    = MaterialTheme.colorScheme.primaryContainer,
                        shape    = MaterialTheme.shapes.small,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text  = member.displayName.firstOrNull()?.uppercase() ?: "?",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text  = member.displayName,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

@Composable
fun AggregationMethodCard(
    current       : String,
    isLoading     : Boolean,
    onRecalculate : (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier          = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text  = "Метод підбору",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text  = when (current) {
                            "average"  -> "Середнє"
                            "minimum"  -> "Безпечний"
                            "maximum"  -> "Оптимістичний"
                            "weighted" -> "Зважений"
                            else       -> current
                        },
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
                TextButton(onClick = { expanded = !expanded }) {
                    Text("Змінити")
                }
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(8.dp))
                listOf("average", "minimum", "maximum", "weighted").forEach { method ->
                    Row(
                        modifier          = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = current == method,
                            onClick  = {
                                expanded = false
                                if (method != current) onRecalculate(method)
                            }
                        )
                        Text(
                            text  = when (method) {
                                "average"  -> "Середнє"
                                "minimum"  -> "Безпечний"
                                "maximum"  -> "Оптимістичний"
                                "weighted" -> "Зважений"
                                else       -> method
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                if (isLoading) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
fun GroupRecommendationCard(
    rank           : Int,
    recommendation : RecommendationDto
) {
    val movie = recommendation.movie

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier          = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Рейтинг-номер
            Surface(
                color    = if (rank <= 3) MaterialTheme.colorScheme.primaryContainer
                           else MaterialTheme.colorScheme.surfaceVariant,
                shape    = MaterialTheme.shapes.small,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text  = "#$rank",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (rank <= 3) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text  = movie.title,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text  = buildString {
                        movie.releaseYear?.let { append("$it") }
                        if (movie.genres.isNotEmpty()) {
                            append(" • ")
                            append(movie.genres.take(2).joinToString(", ") { it.name })
                        }
                        movie.runtime?.let { append(" • ${it}хв") }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!movie.overview.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text     = movie.overview,
                        style    = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        color    = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (movie.voteAverage > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector        = Icons.Default.Star,
                            contentDescription = null,
                            tint               = MaterialTheme.colorScheme.primary,
                            modifier           = Modifier.size(14.dp)
                        )
                        Text(
                            text  = " ${"%.1f".format(movie.voteAverage)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (recommendation.score > 0) {
                            Text(
                                text  = " • Схожість: ${"%.0f".format(recommendation.score * 100)}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
