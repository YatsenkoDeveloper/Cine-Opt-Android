package com.cineopt.presentation.recommendations

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarRate
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.cineopt.data.remote.dto.RecommendationDto
import com.cineopt.presentation.common.PosterImage
import com.cineopt.presentation.common.RatingDialog
import com.cineopt.util.TmdbImageUrls
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecommendationsScreen(
    onBack          : () -> Unit,
    onMovieClick    : (movieId: Int) -> Unit,
    viewModel       : RecommendationsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { msg ->
            scope.launch {
                snackbarHostState.showSnackbar(msg)
                viewModel.clearError()
            }
        }
    }

    // Діалог оцінювання
    uiState.ratingDialogFor?.let { rec ->
        RatingDialog(
            currentRating = null,   // у рекомендаціях фільм ще не оцінений
            movieTitle    = rec.movie.title,
            onConfirm     = { rating -> viewModel.rateMovie(rec.movie.id, rating) },
            onDismiss     = { viewModel.closeRatingDialog() }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Рекомендації для вас") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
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
                        Button(onClick = { viewModel.loadRecommendations() }) {
                            Text("Спробувати знову")
                        }
                    }
                }

                else -> {
                    val visible = uiState.recommendations.filter {
                        it.movie.id !in uiState.hiddenIds
                    }

                    if (visible.isEmpty()) {
                        Column(
                            modifier            = Modifier
                                .align(Alignment.Center)
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text      = "Ви розібрали всі рекомендації! 🎉",
                                style     = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text      = "Завантажте свіжу добірку — система врахує ваші останні дії.",
                                style     = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color     = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = { viewModel.loadRecommendations() }) {
                                Text("Оновити рекомендації")
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier            = Modifier.fillMaxSize(),
                            contentPadding      = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!uiState.vectorReady) {
                                item {
                                    Card(
                                        colors   = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Text(
                                                text  = "Популярні фільми",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            Text(
                                                text  = "Оцінено ${uiState.ratingsCount} фільмів. " +
                                                        "Для персональних рекомендацій оцініть ще " +
                                                        "${(5 - uiState.ratingsCount).coerceAtLeast(0)}.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }
                            }

                            items(
                                items = visible,
                                key   = { it.movie.id }
                            ) { rec ->
                                val isBusy = rec.movie.id in uiState.actionInProgress
                                RecommendationCard(
                                    recommendation     = rec,
                                    isActionInProgress = isBusy,
                                    onCardClick        = { onMovieClick(rec.movie.id) },
                                    onLike             = { viewModel.likeMovie(rec.movie.id) },
                                    onDislike          = { viewModel.dislikeMovie(rec.movie.id) },
                                    onAddToWatchlist   = { viewModel.addToWatchlist(rec.movie.id) },
                                    onSkip             = { viewModel.skipMovie(rec.movie.id) },
                                    onRate             = { viewModel.openRatingDialog(rec) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecommendationCard(
    recommendation     : RecommendationDto,
    isActionInProgress : Boolean,
    onCardClick        : () -> Unit,
    onLike             : () -> Unit,
    onDislike          : () -> Unit,
    onAddToWatchlist   : () -> Unit,
    onSkip             : () -> Unit,
    onRate             : () -> Unit
) {
    val movie = recommendation.movie

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Шапка картки: постер + текстова інфа поряд
            Row(modifier = Modifier.fillMaxWidth()) {
                PosterImage(
                    posterPath = movie.posterPath,
                    movieTitle = movie.title,
                    size       = TmdbImageUrls.PosterSize.W154,
                    modifier   = Modifier
                        .width(90.dp)
                        .height(135.dp)   // 2:3 співвідношення для постера
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier              = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment     = Alignment.Top
                    ) {
                        Text(
                            text     = movie.title,
                            style    = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        if (recommendation.score > 0) {
                            Surface(
                                color  = MaterialTheme.colorScheme.primaryContainer,
                                shape  = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text     = "${"%.0f".format(recommendation.score * 100)}%",
                                    style    = MaterialTheme.typography.labelSmall,
                                    color    = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text  = buildString {
                            movie.releaseYear?.let { append("$it") }
                            if (movie.genres.isNotEmpty()) {
                                if (isNotEmpty()) append(" • ")
                                append(movie.genres.take(2).joinToString(", ") { it.name })
                            }
                            movie.runtime?.let { rt ->
                                if (isNotEmpty()) append(" • ")
                                append("${rt}хв")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!movie.overview.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text     = movie.overview,
                            style    = MaterialTheme.typography.bodySmall,
                            maxLines = 4,
                            color    = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (movie.voteAverage > 0) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector        = Icons.Default.Star,
                                contentDescription = null,
                                tint               = MaterialTheme.colorScheme.primary,
                                modifier           = Modifier.size(14.dp)
                            )
                            Text(
                                text  = " ${"%.1f".format(movie.voteAverage)} / 10",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // ── Action buttons ──────────────────────────────────
            Spacer(modifier = Modifier.height(10.dp))
            Divider()
            Spacer(modifier = Modifier.height(6.dp))

            if (isActionInProgress) {
                Box(
                    modifier         = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier   = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                }
            } else {
                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    ActionButton(
                        icon          = Icons.Default.ThumbUp,
                        label         = "Сподобалось",
                        contentDesc   = "Сподобалось (оцінка 10)",
                        onClick       = onLike,
                        tint          = MaterialTheme.colorScheme.primary
                    )
                    ActionButton(
                        icon          = Icons.Default.ThumbDown,
                        label         = "Не сподобалось",
                        contentDesc   = "Не сподобалось (оцінка 1)",
                        onClick       = onDislike,
                        tint          = MaterialTheme.colorScheme.error
                    )
                    // Phase 3A: гнучке оцінювання
                    ActionButton(
                        icon          = Icons.Default.StarRate,
                        label         = "Оцінити",
                        contentDesc   = "Оцінити по 10-бальній",
                        onClick       = onRate,
                        tint          = MaterialTheme.colorScheme.secondary
                    )
                    ActionButton(
                        icon          = Icons.Default.Bookmark,
                        label         = "У список",
                        contentDesc   = "Подивитись пізніше",
                        onClick       = onAddToWatchlist,
                        tint          = MaterialTheme.colorScheme.tertiary
                    )
                    ActionButton(
                        icon          = Icons.Default.SkipNext,
                        label         = "Пропустити",
                        contentDesc   = "Не цікавить",
                        onClick       = onSkip,
                        tint          = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionButton(
    icon         : androidx.compose.ui.graphics.vector.ImageVector,
    label        : String,
    contentDesc  : String,
    onClick      : () -> Unit,
    tint         : androidx.compose.ui.graphics.Color
) {
    Column(
        modifier            = Modifier.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector        = icon,
                contentDescription = contentDesc,
                tint               = tint
            )
        }
        Text(
            text     = label,
            style    = MaterialTheme.typography.labelSmall,
            color    = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
