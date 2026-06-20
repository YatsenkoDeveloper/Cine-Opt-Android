package com.cineopt.presentation.onboarding

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.cineopt.data.remote.dto.MovieDto
import com.cineopt.presentation.common.PosterImage
import com.cineopt.util.TmdbImageUrls
import java.util.Calendar

/**
 * Онбординг: користувач оцінює мінімум 5 фільмів зі списку популярних
 * щоб система могла побудувати початковий профіль смаків.
 *
 * Phase 3A: переходимо на 10-бальну шкалу. 5 зірок у UI = 2 бали кожна
 * (тап на 1-у зірку = 2.0, тап на 5-у = 10.0). Для онбордингу пів-зірки
 * не пропонуємо щоб не ускладнювати — це лише початкове налаштування,
 * точність важливіша на екрані Recommendations та MovieDetail.
 */
@Composable
fun RateMoviesScreen(
    onComplete: () -> Unit,
    viewModel : RateMoviesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.isCompleted) {
        if (uiState.isCompleted) onComplete()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text  = "Оцініть кілька фільмів",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text      = "Це допоможе нам зрозуміти ваші вподобання. Оцініть хоча б 5 фільмів за 10-бальною шкалою.",
            style     = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color     = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))

        BirthDatePicker(
            selectedDate = uiState.birthDate,
            onDateSelect = viewModel::setBirthDate
        )
        Spacer(modifier = Modifier.height(8.dp))

        val ratedCount = uiState.ratings.size
        LinearProgressIndicator(
            progress = (ratedCount / 10f).coerceIn(0f, 1f),
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text  = "Оцінено: $ratedCount / 10",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        when {
            uiState.isLoading        -> CircularProgressIndicator()
            uiState.movies.isEmpty() -> Text("Завантаження фільмів...")
            else -> {
                LazyColumn(
                    modifier            = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.movies) { movie ->
                        MovieRatingCard(
                            movie          = movie,
                            currentRating  = uiState.ratings[movie.id],
                            onRatingSelect = { rating ->
                                viewModel.rateMovie(movie.id, rating)
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick  = { viewModel.submitRatings() },
            enabled  = ratedCount >= 5 && !uiState.isSubmitting,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (uiState.isSubmitting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color    = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Text(if (ratedCount >= 5) "Почати" else "Оцініть ще ${5 - ratedCount} фільмів")
            }
        }

        uiState.errorMessage?.let { error ->
            Text(
                text  = error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
fun MovieRatingCard(
    movie         : MovieDto,
    currentRating : Double?,        // у 10-бальній шкалі: 2.0, 4.0, ..., 10.0
    onRatingSelect: (Double) -> Unit
) {
    // Зворотня конвертація з 10-бальної у "кількість заповнених зірок з 5"
    val starsLit = (currentRating ?: 0.0).toInt() / 2

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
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
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Зірки 1–5, при кліку зберігаємо як 2/4/6/8/10
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment     = Alignment.CenterVertically
            ) {
                (1..5).forEach { star ->
                    val filled = star <= starsLit
                    IconButton(
                        onClick  = { onRatingSelect((star * 2).toDouble()) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector        = if (filled) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = "${star * 2} з 10",
                            tint               = if (filled)
                                                    MaterialTheme.colorScheme.primary
                                                 else
                                                    MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier           = Modifier.size(24.dp)
                        )
                    }
                }

                if (currentRating != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text  = "${currentRating.toInt()}/10",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun BirthDatePicker(
    selectedDate : String?,
    onDateSelect : (String) -> Unit
) {
    val context  = LocalContext.current
    val calendar = Calendar.getInstance()

    val dialog = DatePickerDialog(
        context,
        { _, year, month, day ->
            onDateSelect(
                "$year-${(month + 1).toString().padStart(2, '0')}" +
                "-${day.toString().padStart(2, '0')}"
            )
        },
        calendar.get(Calendar.YEAR) - 20,
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    OutlinedButton(
        onClick  = { dialog.show() },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = selectedDate?.let { "Дата народження: $it" }
                   ?: "Вкажіть дату народження"
        )
    }
}
