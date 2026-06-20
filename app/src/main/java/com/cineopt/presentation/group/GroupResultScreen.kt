package com.cineopt.presentation.group

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.cineopt.data.remote.dto.AggregationQualityDto
import com.cineopt.data.remote.dto.RecommendationDto
import com.cineopt.data.remote.dto.SessionMemberDto
import com.cineopt.presentation.common.PosterImage
import com.cineopt.util.TmdbImageUrls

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
                    Column(
                        modifier            = Modifier
                            .align(Alignment.Center)
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text      = if (uiState.isHost)
                                "Очікуємо приєднання учасників..."
                            else
                                "Очікуємо ще учасників...",
                            style     = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text      = "Код сесії: ${uiState.sessionCode}",
                            style     = MaterialTheme.typography.headlineSmall,
                            color     = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                        if (uiState.isHost) {
                            Text(
                                text      = "Поділіться кодом з другом",
                                style     = MaterialTheme.typography.bodyMedium,
                                color     = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                        Button(onClick = { viewModel.refresh(sessionCode) }) {
                            Text("Перевірити")
                        }
                    }
                }

                uiState.errorMessage != null && uiState.recommendations.isEmpty() -> {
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
                        item {
                            MembersCard(
                                members           = uiState.members,
                                aggregationMethod = uiState.aggregationMethod,
                                hostUserId        = uiState.hostUserId
                            )
                        }

                        // Phase 3B: картка з метриками якості підбору
                        uiState.quality?.let { quality ->
                            item {
                                QualityMetricsCard(quality = quality)
                            }
                        }

                        item {
                            AggregationMethodCard(
                                current       = uiState.aggregationMethod,
                                isLoading     = uiState.isRecalculating,
                                isHost        = uiState.isHost,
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
    aggregationMethod : String,
    hostUserId        : String?
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text  = "Учасники (${members.size})",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            members.forEach { member ->
                val isHostMember = member.userId == hostUserId
                Row(
                    modifier          = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color    = if (isHostMember)
                                       MaterialTheme.colorScheme.primaryContainer
                                   else
                                       MaterialTheme.colorScheme.secondaryContainer,
                        shape    = MaterialTheme.shapes.small,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text  = member.displayName.firstOrNull()?.uppercase() ?: "?",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isHostMember)
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        else
                                            MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text  = member.displayName + if (isHostMember) " (організатор)" else "",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

/**
 * Картка з метриками якості агрегації (Phase 3B).
 *
 * Показує три значення:
 *  - avgSat — середнє індивідуальне задоволення учасників (0-100%)
 *  - minSat — мінімальне задоволення (показник справедливості)
 *  - fairnessGap — різниця між max і min задоволенням (менше = справедливіше)
 *
 * Колір індикаторів змінюється залежно від значення:
 *  - зелений: >= 0.7 (хороший підбір)
 *  - жовтий: 0.4 - 0.7 (середній)
 *  - червоний: < 0.4 (слабкий)
 *
 * Для fairnessGap логіка інверсна — менше значення це краще.
 */
@Composable
fun QualityMetricsCard(quality: AggregationQualityDto) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors   = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector        = Icons.Outlined.Balance,
                    contentDescription = null,
                    tint               = MaterialTheme.colorScheme.primary,
                    modifier           = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text  = "Якість підбору",
                    style = MaterialTheme.typography.titleSmall
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                MetricBox(
                    label      = "Середнє",
                    value      = quality.avgSat,
                    isFairness = false,
                    hint       = "avgSat"
                )
                MetricBox(
                    label      = "Мінімум",
                    value      = quality.minSat,
                    isFairness = false,
                    hint       = "minSat"
                )
                MetricBox(
                    label      = "Розкид",
                    value      = quality.fairnessGap,
                    isFairness = true,
                    hint       = "gap"
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text  = "Середнє — наскільки результат подобається всім, " +
                        "Мінімум — наскільки задоволений найменш зацікавлений учасник, " +
                        "Розкид — наскільки різно сприймають учасники (менше — справедливіше)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Одна метрика з колірною індикацією.
 *
 * Для avgSat і minSat: зелений якщо >= 0.7, жовтий 0.4-0.7, червоний < 0.4
 * Для fairnessGap: інверсно — зелений якщо <= 0.2, жовтий 0.2-0.5, червоний > 0.5
 */
@Composable
private fun MetricBox(
    label     : String,
    value     : Double,
    isFairness: Boolean,
    hint      : String
) {
    val color = when {
        isFairness && value <= 0.2  -> Color(0xFF2E7D32)   // green
        isFairness && value <= 0.5  -> Color(0xFFEF6C00)   // amber
        isFairness                  -> Color(0xFFC62828)   // red
        value >= 0.7                -> Color(0xFF2E7D32)
        value >= 0.4                -> Color(0xFFEF6C00)
        else                        -> Color(0xFFC62828)
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier         = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(color.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text       = "%.2f".format(value),
                style      = MaterialTheme.typography.titleMedium,
                color      = color,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text  = label,
            style = MaterialTheme.typography.labelMedium
        )
        Text(
            text  = hint,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun AggregationMethodCard(
    current       : String,
    isLoading     : Boolean,
    isHost        : Boolean,
    onRecalculate : (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier              = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment     = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text  = "Метод підбору",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text  = methodLabel(current),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    if (!isHost) {
                        Text(
                            text  = "Лише організатор може змінити",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (isHost) {
                    TextButton(onClick = { expanded = !expanded }) {
                        Text(if (expanded) "Сховати" else "Змінити")
                    }
                }
            }

            if (expanded && isHost) {
                Spacer(modifier = Modifier.height(8.dp))
                // Phase 3B: тепер 5 методів включаючи "combined"
                listOf("average", "minimum", "maximum", "weighted", "combined").forEach { method ->
                    Row(
                        modifier          = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = current == method,
                            onClick  = {
                                if (method != current) {
                                    expanded = false
                                    onRecalculate(method)
                                }
                            }
                        )
                        Text(
                            text  = methodLabel(method),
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

private fun methodLabel(method: String): String = when (method) {
    "average"  -> "Середнє"
    "minimum"  -> "Безпечний"
    "maximum"  -> "Оптимістичний"
    "weighted" -> "Зважений"
    "combined" -> "Комбінований (β=0.3)"
    else       -> method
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
            PosterImage(
                posterPath = movie.posterPath,
                movieTitle = movie.title,
                size       = TmdbImageUrls.PosterSize.W342,
                modifier   = Modifier
                    .width(70.dp)
                    .height(105.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color    = if (rank <= 3) MaterialTheme.colorScheme.primaryContainer
                                   else MaterialTheme.colorScheme.surfaceVariant,
                        shape    = MaterialTheme.shapes.small,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text  = "$rank",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (rank <= 3) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text  = movie.title,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text  = buildString {
                        movie.releaseYear?.let { append("$it") }
                        if (movie.genres.isNotEmpty()) {
                            if (isNotEmpty()) append(" • ")
                            append(movie.genres.take(2).joinToString(", ") { it.name })
                        }
                        movie.runtime?.let {
                            if (isNotEmpty()) append(" • ")
                            append("${it}хв")
                        }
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
