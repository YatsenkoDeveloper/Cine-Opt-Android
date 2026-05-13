package com.cineopt.presentation.onboarding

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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.cineopt.data.remote.dto.MovieDto
import android.app.DatePickerDialog
import androidx.compose.ui.platform.LocalContext
import java.util.Calendar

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
            text  = "Оцінить кілька фільмів",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text      = "Це допоможе нам зрозуміти ваші вподобання. Оцініть хоча б 5 фільмів.",
            style     = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color     = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Дата народження
        BirthDatePicker(
            selectedDate = uiState.birthDate,
            onDateSelect = viewModel::setBirthDate
        )
        Spacer(modifier = Modifier.height(8.dp))

        // Прогрес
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
            uiState.isLoading -> CircularProgressIndicator()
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
    currentRating : Double?,
    onRatingSelect: (Double) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier            = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment   = Alignment.Top
            ) {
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
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Зірки для оцінки: 1–5
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (1..5).forEach { star ->
                    val filled = currentRating != null && currentRating >= star
                    IconButton(
                        onClick  = { onRatingSelect(star.toDouble()) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (filled) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = "$star зірок",
                            tint = if (filled) MaterialTheme.colorScheme.primary
                                   else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                if (currentRating != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text     = "${currentRating.toInt()}/5",
                        style    = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.align(Alignment.CenterVertically),
                        color    = MaterialTheme.colorScheme.primary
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
        calendar.get(Calendar.YEAR) - 18,
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    ).apply {
        datePicker.maxDate = System.currentTimeMillis()
    }

    OutlinedButton(
        onClick  = { dialog.show() },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(selectedDate ?: "Вкажіть дату народження")
    }
}
