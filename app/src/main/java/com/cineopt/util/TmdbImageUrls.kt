package com.cineopt.util

/**
 * Утиліта для побудови URL зображень з TMDB.
 *
 * Бекенд зберігає тільки відносний шлях (наприклад "/abc123.jpg"),
 * тому що TMDB пропонує кілька розмірів того ж зображення під різними
 * префіксами. Клієнт обирає який розмір йому потрібен у залежності
 * від UI контексту:
 *
 *   - W92  / W154 — мініатюри (карусель, список)
 *   - W185 / W342 — невеликі картки
 *   - W500 — стандартний постер у списку рекомендацій / watchlist
 *   - W780 — Movie Detail Screen (велика картинка)
 *   - ORIGINAL — fullscreen view
 *
 * Якщо шлях null — повертаємо null. Клієнт сам показує placeholder.
 */
object TmdbImageUrls {

    const val BASE_URL = "https://image.tmdb.org/t/p"

    enum class PosterSize(val suffix: String) {
        W92      ("w92"),
        W154     ("w154"),
        W185     ("w185"),
        W342     ("w342"),
        W500     ("w500"),
        W780     ("w780"),
        ORIGINAL ("original")
    }

    enum class BackdropSize(val suffix: String) {
        W300     ("w300"),
        W780     ("w780"),
        W1280    ("w1280"),
        ORIGINAL ("original")
    }

    enum class ProfileSize(val suffix: String) {
        W45      ("w45"),
        W185     ("w185"),
        H632     ("h632"),
        ORIGINAL ("original")
    }

    fun posterUrl(path: String?, size: PosterSize = PosterSize.W500): String? =
        path?.let { "$BASE_URL/${size.suffix}$it" }

    fun backdropUrl(path: String?, size: BackdropSize = BackdropSize.W780): String? =
        path?.let { "$BASE_URL/${size.suffix}$it" }

    fun profileUrl(path: String?, size: ProfileSize = ProfileSize.W185): String? =
        path?.let { "$BASE_URL/${size.suffix}$it" }
}
