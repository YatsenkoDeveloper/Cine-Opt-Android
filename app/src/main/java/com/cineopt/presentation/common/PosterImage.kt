package com.cineopt.presentation.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.cineopt.util.TmdbImageUrls

/**
 * Постер фільму з TMDB. Має 3 стани:
 *   - URL є та зображення завантажилось → показуємо AsyncImage
 *   - URL є, але триває завантаження → placeholder з прогрес-індикатором
 *   - URL відсутній або помилка завантаження → placeholder з іконкою плівки
 *
 * Параметри:
 *   - posterPath — відносний шлях з бекенду, може бути null
 *   - size — який розмір тягнути з TMDB. За замовч. W342 для карток у списку
 *   - movieTitle — fallback текст для placeholder
 *   - modifier — звичайний модифікатор для розмірів/відступів
 *   - cornerRadius — для контролю заокруглення (за замовч. 8.dp)
 *
 * Реалізація через SubcomposeAsyncImage (Coil 2.x) — дозволяє різний UI
 * для станів Loading / Error / Success. У версіях Coil 1.x API було через
 * параметри `loading=` і `error=` напряму у AsyncImage, але у 2.x вони
 * прибрали ці параметри і замінили на SubcomposeAsyncImage.
 */
@Composable
fun PosterImage(
    posterPath  : String?,
    movieTitle  : String,
    size        : TmdbImageUrls.PosterSize = TmdbImageUrls.PosterSize.W342,
    modifier    : Modifier = Modifier,
    cornerRadius: Dp = 8.dp
) {

    val context = LocalContext.current
    val imageUrl = TmdbImageUrls.posterUrl(posterPath, size)

    Box(
        modifier         = modifier.clip(RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        if (imageUrl != null) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .crossfade(true)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .build(),
                contentDescription = "Постер: $movieTitle",
                contentScale       = ContentScale.Crop,
                modifier           = Modifier.fillMaxSize()
            ) {
                when (painter.state) {
                    is AsyncImagePainter.State.Loading -> PosterLoading()
                    is AsyncImagePainter.State.Error   -> PosterPlaceholder(title = movieTitle)
                    else -> SubcomposeAsyncImageContent()
                }
            }
        } else {
            // Постера взагалі немає — одразу placeholder
            PosterPlaceholder(title = movieTitle)
        }
    }
}

@Composable
private fun PosterPlaceholder(title: String) {
    Surface(
        color    = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier            = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector        = Icons.Outlined.Movie,
                contentDescription = null,
                tint               = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier           = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text      = title,
                style     = MaterialTheme.typography.labelSmall,
                color     = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines  = 3
            )
        }
    }
}

@Composable
private fun PosterLoading() {
    Box(
        modifier         = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            modifier   = Modifier.size(24.dp),
            strokeWidth = 2.dp
        )
    }
}