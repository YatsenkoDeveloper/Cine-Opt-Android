package com.cineopt.presentation.watchlist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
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
import com.cineopt.data.remote.dto.MovieStatusWithMovieDto
import com.cineopt.presentation.common.PosterImage
import com.cineopt.presentation.common.RatingDialog
import com.cineopt.util.TmdbImageUrls
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchlistScreen(
    onBack       : () -> Unit,
    onMovieClick : (movieId: Int) -> Unit,
    viewModel    : WatchlistViewModel = hiltViewModel()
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

    uiState.ratingDialogFor?.let { item ->
        RatingDialog(
            currentRating = null,
            movieTitle    = item.movie.title,
            onConfirm     = { rating -> viewModel.rateMovie(item.movie.id, rating) },
            onDismiss     = { viewModel.closeRatingDialog() }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Подивитись пізніше") },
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

                else -> {
                    val visible = uiState.items.filter {
                        it.movie.id !in uiState.hiddenIds
                    }

                    if (visible.isEmpty()) {
                        EmptyState(modifier = Modifier.align(Alignment.Center))
                    } else {
                        LazyColumn(
                            modifier            = Modifier.fillMaxSize(),
                            contentPadding      = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(
                                items = visible,
                                key   = { it.movie.id }
                            ) { item ->
                                val isBusy = item.movie.id in uiState.actionInProgress
                                WatchlistCard(
                                    item               = item,
                                    isActionInProgress = isBusy,
                                    onCardClick        = { onMovieClick(item.movie.id) },
                                    onLike             = { viewModel.markAsWatchedLiked(item.movie.id) },
                                    onDislike          = { viewModel.markAsWatchedDisliked(item.movie.id) },
                                    onRate             = { viewModel.openRatingDialog(item) },
                                    onRemove           = { viewModel.removeFromWatchlist(item.movie.id) }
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
private fun EmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier            = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector        = Icons.Default.Bookmark,
            contentDescription = null,
            tint               = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier           = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text      = "Тут поки порожньо",
            style     = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text      = "Додавайте фільми з рекомендацій кнопкою \"У список\", " +
                        "щоб не загубити те, що хочеться подивитись.",
            style     = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color     = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun WatchlistCard(
    item               : MovieStatusWithMovieDto,
    isActionInProgress : Boolean,
    onCardClick        : () -> Unit,
    onLike             : () -> Unit,
    onDislike          : () -> Unit,
    onRate             : () -> Unit,
    onRemove           : () -> Unit
) {
    val movie = item.movie

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                PosterImage(
                    posterPath = movie.posterPath,
                    movieTitle = movie.title,
                    size       = TmdbImageUrls.PosterSize.W342,
                    modifier   = Modifier
                        .width(90.dp)
                        .height(135.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text  = movie.title,
                        style = MaterialTheme.typography.titleMedium
                    )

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
                            maxLines = 3,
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
                    WatchlistAction(
                        icon        = Icons.Default.ThumbUp,
                        label       = "Сподобалось",
                        contentDesc = "Подивлено, сподобалось",
                        onClick     = onLike,
                        tint        = MaterialTheme.colorScheme.primary
                    )
                    WatchlistAction(
                        icon        = Icons.Default.ThumbDown,
                        label       = "Не сподобалось",
                        contentDesc = "Подивлено, не сподобалось",
                        onClick     = onDislike,
                        tint        = MaterialTheme.colorScheme.error
                    )
                    WatchlistAction(
                        icon        = Icons.Default.StarRate,
                        label       = "Оцінити",
                        contentDesc = "Оцінити по 10-бальній",
                        onClick     = onRate,
                        tint        = MaterialTheme.colorScheme.secondary
                    )
                    WatchlistAction(
                        icon        = Icons.Default.Delete,
                        label       = "Прибрати",
                        contentDesc = "Прибрати зі списку",
                        onClick     = onRemove,
                        tint        = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun WatchlistAction(
    icon         : androidx.compose.ui.graphics.vector.ImageVector,
    label        : String,
    contentDesc  : String,
    onClick      : () -> Unit,
    tint         : androidx.compose.ui.graphics.Color
) {
    Column(
        modifier            = Modifier.padding(horizontal = 4.dp),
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
