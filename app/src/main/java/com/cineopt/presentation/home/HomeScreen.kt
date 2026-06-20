package com.cineopt.presentation.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.cineopt.data.remote.dto.MovieDto
import com.cineopt.presentation.common.ErrorBanner
import com.cineopt.presentation.common.PosterImage
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.runtime.DisposableEffect
import com.cineopt.util.TmdbImageUrls

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToRecommendations : () -> Unit,
    onNavigateToGroup           : () -> Unit,
    onNavigateToProfile         : () -> Unit,
    onNavigateToWatchlist       : () -> Unit,
    onMovieClick                : (Int) -> Unit = {},
    viewModel                   : HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.retryIfError()
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title  = { Text("CineOpt") },
                actions = {
                    IconButton(onClick = onNavigateToProfile) {
                        Icon(Icons.Default.Person, contentDescription = "Профіль")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNavigateToGroup,
                icon    = { Icon(Icons.Default.Group, "Група") },
                text    = { Text("Вибір для компанії") }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier            = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding      = PaddingValues(vertical = 16.dp)
        ) {
            // Кнопка індивідуальних рекомендацій
            item {
                ElevatedCard(
                    onClick  = onNavigateToRecommendations,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier          = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Recommend,
                            contentDescription = null,
                            tint     = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text  = "Мої рекомендації",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text  = "Підібрані саме для вас",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Icon(Icons.Default.ChevronRight, contentDescription = null)
                    }
                }
            }

            // Watchlist (Phase 2)
            item {
                ElevatedCard(
                    onClick  = onNavigateToWatchlist,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier          = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Bookmark,
                            contentDescription = null,
                            tint     = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text  = "Подивитись пізніше",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text  = "Фільми які ви відклали",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Icon(Icons.Default.ChevronRight, contentDescription = null)
                    }
                }
            }

            uiState.errorMessage?.let { msg ->
                item {
                    ErrorBanner(
                        message = msg,
                        onRetry = { viewModel.refresh() }
                    )
                }
            }

            // Популярні фільми
            item {
                Text(
                    text  = "Популярні зараз",
                    style = MaterialTheme.typography.titleLarge
                )
            }

            when {
                uiState.isLoading -> item {
                    Box(
                        modifier         = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) { CircularProgressIndicator() }
                }
                else -> items(uiState.popularMovies) { movie ->
                    PopularMovieCard(
                        movie   = movie,
                        onClick = { onMovieClick(movie.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun PopularMovieCard(
    movie   : MovieDto,
    onClick : () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.padding(12.dp)) {
            // Phase 3A: постер додано на головний екран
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
                Text(
                    text  = movie.title,
                    style = MaterialTheme.typography.titleMedium
                )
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
                        maxLines = 3,
                        color    = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (movie.voteAverage > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint     = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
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
    }
}
