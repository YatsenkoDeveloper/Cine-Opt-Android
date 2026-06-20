package com.cineopt.presentation.movie_detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarRate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.cineopt.data.remote.dto.CastMemberDto
import com.cineopt.data.remote.dto.CertificationDto
import com.cineopt.data.remote.dto.MovieStatusValues
import com.cineopt.presentation.common.PosterImage
import com.cineopt.presentation.common.RatingDialog
import com.cineopt.util.TmdbImageUrls
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieDetailScreen(
    onBack   : () -> Unit,
    viewModel: MovieDetailViewModel = hiltViewModel()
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

    if (uiState.ratingDialogOpen) {
        RatingDialog(
            currentRating = uiState.currentRating,
            movieTitle    = uiState.detail?.movie?.title ?: "",
            onConfirm     = { viewModel.rateMovie(it) },
            onDismiss     = { viewModel.closeRatingDialog() },
            onDelete      = if (uiState.currentRating != null)
                                { -> viewModel.deleteRating() }
                            else
                                null
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Деталі фільму") },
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

                uiState.detail == null -> {
                    Column(
                        modifier            = Modifier
                            .align(Alignment.Center)
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text      = uiState.errorMessage ?: "Не вдалося завантажити інформацію",
                            color     = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { viewModel.loadDetail() }) {
                            Text("Спробувати знову")
                        }
                    }
                }

                else -> {
                    DetailContent(
                        uiState          = uiState,
                        onRateClick      = { viewModel.openRatingDialog() },
                        onWatchlistClick = { viewModel.toggleWatchlist() }
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailContent(
    uiState          : MovieDetailUiState,
    onRateClick      : () -> Unit,
    onWatchlistClick : () -> Unit
) {
    val detail = uiState.detail ?: return
    val movie = detail.movie

    LazyColumn(
        modifier            = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Backdrop + накладений постер
        item {
            BackdropWithPoster(
                backdropPath = movie.backdropPath,
                posterPath   = movie.posterPath,
                title        = movie.title
            )
        }

        // Заголовок + метадані
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text  = movie.title,
                    style = MaterialTheme.typography.headlineSmall
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text  = buildString {
                        movie.releaseYear?.let { append("$it") }
                        movie.runtime?.let { rt ->
                            if (isNotEmpty()) append(" • ")
                            append("${rt}хв")
                        }
                        detail.certifications.firstOrNull { it.countryCode == "US" }
                            ?.certification?.let { cert ->
                                if (isNotEmpty()) append(" • ")
                                append(cert)
                            }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (movie.genres.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(movie.genres) { genre ->
                            AssistChip(
                                onClick = {},
                                label   = { Text(genre.name) }
                            )
                        }
                    }
                }

                if (movie.voteAverage > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector        = Icons.Default.Star,
                            contentDescription = null,
                            tint               = MaterialTheme.colorScheme.primary,
                            modifier           = Modifier.size(20.dp)
                        )
                        Text(
                            text  = " ${"%.1f".format(movie.voteAverage)} / 10",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Кнопки дій
        item {
            ActionButtonsRow(
                currentRating    = uiState.currentRating,
                currentStatus    = uiState.currentStatus,
                actionInProgress = uiState.actionInProgress,
                onRateClick      = onRateClick,
                onWatchlistClick = onWatchlistClick
            )
        }

        // Опис
        if (!movie.overview.isNullOrBlank()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text  = "Опис",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text  = movie.overview,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // Режисер
        detail.director?.let { director ->
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text  = "Режисер",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProfileAvatar(
                            profilePath = director.profilePath,
                            name        = director.name
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text  = director.name,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        }

        // Актори (горизонтальна карусель)
        if (detail.cast.isNotEmpty()) {
            item {
                Column {
                    Text(
                        text     = "Актори",
                        style    = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        contentPadding        = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(detail.cast) { castMember ->
                            CastMemberCard(member = castMember)
                        }
                    }
                }
            }
        }

        // Вікові рейтинги (всі країни)
        if (detail.certifications.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text  = "Вікові рейтинги",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    CertificationsTable(certs = detail.certifications)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun BackdropWithPoster(
    backdropPath: String?,
    posterPath  : String?,
    title       : String
) {
    val context = LocalContext.current
    val backdropUrl = TmdbImageUrls.backdropUrl(backdropPath)

    Column {
        // Backdrop
        if (backdropUrl != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(backdropUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale       = ContentScale.Crop,
                modifier           = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        }
        // Постер — окремий блок під backdrop'ом, без перекриття.
        // Це простіше і надійніше ніж absolute positioning, і виглядає
        // не гірше у Material 3 стилі.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            PosterImage(
                posterPath = posterPath,
                movieTitle = title,
                size       = TmdbImageUrls.PosterSize.W500,
                modifier   = Modifier
                    .width(120.dp)
                    .height(180.dp)
            )
        }
    }
}

@Composable
private fun ActionButtonsRow(
    currentRating    : Double?,
    currentStatus    : String?,
    actionInProgress : Boolean,
    onRateClick      : () -> Unit,
    onWatchlistClick : () -> Unit
) {
    val isInWatchlist = currentStatus == MovieStatusValues.WATCHLIST

    Row(
        modifier              = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick  = onRateClick,
            enabled  = !actionInProgress,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector        = Icons.Default.StarRate,
                contentDescription = null,
                modifier           = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                if (currentRating != null)
                    "Оцінка: ${"%.1f".format(currentRating)}"
                else
                    "Оцінити"
            )
        }

        OutlinedButton(
            onClick  = onWatchlistClick,
            enabled  = !actionInProgress,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector        = if (isInWatchlist)
                                        Icons.Default.Bookmark
                                     else
                                        Icons.Default.BookmarkBorder,
                contentDescription = null,
                modifier           = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (isInWatchlist) "У списку" else "У список")
        }
    }
}

@Composable
private fun ProfileAvatar(
    profilePath: String?,
    name       : String
) {
    val url = TmdbImageUrls.profileUrl(profilePath)
    val context = LocalContext.current

    Box(
        modifier         = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (url != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(url)
                    .crossfade(true)
                    .build(),
                contentDescription = name,
                contentScale       = ContentScale.Crop,
                modifier           = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text  = name.take(1).uppercase(),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CastMemberCard(member: CastMemberDto) {
    Column(
        modifier            = Modifier.width(90.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ProfileAvatar(
            profilePath = member.person.profilePath,
            name        = member.person.name
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text       = member.person.name,
            style      = MaterialTheme.typography.bodySmall,
            maxLines   = 2,
            textAlign  = TextAlign.Center,
            fontWeight = FontWeight.Medium
        )
        if (!member.characterName.isNullOrBlank()) {
            Text(
                text      = member.characterName,
                style     = MaterialTheme.typography.labelSmall,
                color     = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines  = 2,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CertificationsTable(certs: List<CertificationDto>) {
    Column {
        certs.forEach { cert ->
            Row(
                modifier              = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text  = cert.countryCode,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text  = cert.certification,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}
