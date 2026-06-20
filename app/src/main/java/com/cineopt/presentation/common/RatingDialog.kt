package com.cineopt.presentation.common

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.StarHalf
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Діалог оцінки фільму (Phase 3B: спрощено керування пів-зірками).
 *
 * UI показує 5 зірок з підтримкою пів-зірок (10 рівнів від 1.0 до 10.0).
 *
 * НОВА механіка: тап у ЛІВУ половину зірки → пів-зірки, тап у ПРАВУ → повна.
 * Окрема кнопка "+ Пів зірки" прибрана — взаємодія тепер така ж як у
 * Letterboxd, IMDb та інших сервісах.
 *
 * Приклади:
 *   - Тап у ліву половину 3-ї зірки → 2.5 зірок = 5.0/10
 *   - Тап у праву половину 3-ї зірки → 3 повні зірки = 6.0/10
 *   - Тап у ту саму позицію де вже стоїть оцінка → знімає (повторний тап знімає)
 *
 * Шкала зберігається у 10-бальній (1.0–10.0) для сумісності з TMDB.
 */
@Composable
fun RatingDialog(
    currentRating : Double?,
    movieTitle    : String,
    onConfirm     : (rating: Double) -> Unit,
    onDismiss     : () -> Unit,
    onDelete      : (() -> Unit)? = null
) {
    // Внутрішній стан: tenScale від 0.0 до 10.0 з кроком 1.0
    var tenScaleRating by remember { mutableStateOf(currentRating ?: 0.0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(text = "Оцінити фільм")
                Text(
                    text  = movieTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier            = Modifier.fillMaxWidth()
            ) {
                Row {
                    for (starIndex in 1..5) {
                        StarButton(
                            starIndex = starIndex,
                            rating    = tenScaleRating,
                            onTapHalf = {
                                // Тап у ліву половину starIndex-ої зірки.
                                // Виставляємо рейтинг = (starIndex-1)*2 + 1
                                val newRating = (starIndex - 1) * 2.0 + 1.0
                                // Якщо вже цей рейтинг — знімаємо (toggle off)
                                tenScaleRating = if (tenScaleRating == newRating) 0.0 else newRating
                            },
                            onTapFull = {
                                val newRating = starIndex * 2.0
                                tenScaleRating = if (tenScaleRating == newRating) 0.0 else newRating
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text  = if (tenScaleRating == 0.0) "Оберіть оцінку"
                            else "Ваша оцінка: ${"%.1f".format(tenScaleRating)} / 10",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (tenScaleRating == 0.0)
                        MaterialTheme.colorScheme.onSurfaceVariant
                    else
                        MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text  = "Підказка: тап у ліву половину зірки = пів-зірки",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (currentRating != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text      = "Попередня оцінка: ${"%.1f".format(currentRating)}",
                        style     = MaterialTheme.typography.labelSmall,
                        color     = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(tenScaleRating) },
                enabled = tenScaleRating > 0.0
            ) {
                Text("Зберегти")
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        colors  = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("Видалити")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Скасувати")
                }
            }
        }
    )
}

/**
 * Зірка з підтримкою тапу у ліву (= пів) і праву (= повну) половини.
 *
 * detectTapGestures дозволяє визначити X-координату натискання всередині
 * зірки. Розмір зірки — 48dp ширини. Якщо тап у лівій половині — пів-зірки,
 * у правій — повна.
 */
@Composable
private fun StarButton(
    starIndex : Int,
    rating    : Double,
    onTapHalf : () -> Unit,
    onTapFull : () -> Unit
) {
    val starValue = starIndex * 2.0   // у 10-бальній шкалі: 1*2=2, 2*2=4, ...
    val halfValue = starValue - 1.0   // 1, 3, 5, 7, 9

    val state: StarState = when {
        rating >= starValue -> StarState.FULL
        rating >= halfValue -> StarState.HALF
        else                -> StarState.EMPTY
    }

    Box(
        modifier = Modifier
            .size(48.dp)
            .pointerInput(starIndex) {
                detectTapGestures { offset ->
                    val width = size.width
                    if (offset.x < width / 2f) onTapHalf()
                    else onTapFull()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        when (state) {
            StarState.FULL  -> Icon(
                imageVector        = Icons.Filled.Star,
                contentDescription = "$starIndex повних зірок",
                tint               = MaterialTheme.colorScheme.primary,
                modifier           = Modifier.size(36.dp)
            )
            StarState.HALF  -> Icon(
                imageVector        = Icons.AutoMirrored.Filled.StarHalf,
                contentDescription = "$starIndex пів-зірки",
                tint               = MaterialTheme.colorScheme.primary,
                modifier           = Modifier.size(36.dp)
            )
            StarState.EMPTY -> Icon(
                imageVector        = Icons.Outlined.StarOutline,
                contentDescription = "Не оцінено",
                tint               = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier           = Modifier.size(36.dp)
            )
        }
    }
}

private enum class StarState { FULL, HALF, EMPTY }
