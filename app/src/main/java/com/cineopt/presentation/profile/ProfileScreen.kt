package com.cineopt.presentation.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarHalf
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.cineopt.data.remote.dto.RatingDto
import com.cineopt.presentation.common.ErrorBanner
import com.cineopt.presentation.common.RatingDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onSignOut : () -> Unit,
    onBack    : () -> Unit,
    viewModel : ProfileViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showSignOutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.signedOut) {
        if (uiState.signedOut) onSignOut()
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title            = { Text("Вийти?") },
            text             = { Text("Ваші оцінки та профіль збережуться.") },
            confirmButton    = {
                TextButton(onClick = {
                    showSignOutDialog = false
                    viewModel.signOut()
                }) { Text("Вийти") }
            },
            dismissButton    = {
                TextButton(onClick = { showSignOutDialog = false }) { Text("Скасувати") }
            }
        )
    }

    // Phase 3A: діалог переоцінки
    uiState.ratingDialogFor?.let { rating ->
        RatingDialog(
            currentRating = rating.rating,
            movieTitle    = rating.movieTitle,
            onConfirm     = { newRating -> viewModel.updateRating(rating.movieId, newRating) },
            onDismiss     = { viewModel.closeRatingDialog() },
            onDelete      = { viewModel.deleteRating(rating.movieId) }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title          = { Text("Профіль") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    TextButton(onClick = { showSignOutDialog = true }) {
                        Text("Вийти")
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
                else -> {
                    LazyColumn(
                        modifier            = Modifier.fillMaxSize(),
                        contentPadding      = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text  = uiState.displayName ?: "Користувач",
                                        style = MaterialTheme.typography.headlineSmall
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text  = "Оцінено фільмів: ${uiState.ratings.size}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    uiState.shareCode?.let { code ->
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text  = "Код для запрошення: $code",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text  = "Мої оцінки",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text  = "Тапніть на оцінку, щоб переоцінити фільм",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (uiState.ratings.isEmpty()) {
                            item {
                                Text(
                                    text  = "Ви ще не оцінили жодного фільму",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(uiState.ratings) { rating ->
                                RatingCard(
                                    rating  = rating,
                                    onClick = { viewModel.openRatingDialog(rating) }
                                )
                            }
                        }

                        uiState.errorMessage?.let { error ->
                            item {
                                ErrorBanner(
                                    message = error,
                                    onRetry = { viewModel.refresh() }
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
fun RatingCard(
    rating  : RatingDto,
    onClick : () -> Unit
) {
    // 10-бальна шкала перетворюється на 5-зіркову
    val score = rating.rating / 2.0
    val fullStars = score.toInt()
    val hasHalf = (score - fullStars) >= 0.5
    val emptyStars = 5 - fullStars - (if (hasHalf) 1 else 0)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = rating.movieTitle, style = MaterialTheme.typography.titleSmall)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // 1. Повні зірки
                    repeat(fullStars) {
                        Icon(Icons.Default.Star, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    }

                    // 2. Справжня половинка зірки
                    if (hasHalf) {
                        Icon(
                            imageVector = Icons.Default.StarHalf,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary, // Яскравий колір, без alpha
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // 3. Порожні зірки (контури)
                    repeat(emptyStars) {
                        Icon(Icons.Outlined.StarBorder, null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(16.dp))
                    }

                    Text(
                        text = " ${"%.1f".format(rating.rating)}/10",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 4.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(Icons.Default.Edit, "Переоцінити", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
