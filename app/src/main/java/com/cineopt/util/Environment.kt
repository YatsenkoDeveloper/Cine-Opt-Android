package com.cineopt.util

import android.os.Build
import com.cineopt.BuildConfig

/**
 * Допоміжний об'єкт для визначення на якому типі пристрою запущено
 * додаток, та для вибору правильної конфігурації під поточне середовище.
 *
 * Основне використання — обрати правильний BASE_URL для бекенду:
 *   - Емулятор Android Studio (AVD) бачить локальний бекенд за адресою
 *     10.0.2.2, бо в AVD це NAT-адреса хост-комп'ютера
 *   - Фізичний телефон у тій же WiFi мережі бачить бекенд за реальним
 *     IP комп'ютера в локальній мережі (зазвичай 192.168.X.X)
 *
 * Завдяки цьому одне APK можна ставити і на емулятор, і на телефон, і
 * на обох воно автоматично йде на правильну адресу.
 *
 * Детекція емулятора базується на полях Build.* які гарантовано містять
 * характерні маркери в AVD (generic, sdk, ranchu, goldfish тощо). Це
 * стандартний підхід — використовується Firebase Test Lab, Google
 * Mobile Vision SDK, та десятками інших AOSP-сумісних бібліотек.
 */
object Environment {

    /**
     * @return true якщо ми зараз в Android Emulator (AVD), false на
     * справжньому пристрої. Релізна збірка не міняє поведінку — детекція
     * однакова в debug і release.
     */
    val isEmulator: Boolean by lazy {
        // Кілька різних маркерів, бо різні версії AVD заповнюють Build
        // по-різному. Достатньо щоб збігся хоч один — це майже точно
        // означає AVD (false positive можливий лише на дуже екзотичних
        // кастомних ROM, чим можна знехтувати).
        (Build.FINGERPRINT.startsWith("generic")
            || Build.FINGERPRINT.startsWith("unknown")
            || Build.MODEL.contains("google_sdk")
            || Build.MODEL.contains("Emulator")
            || Build.MODEL.contains("Android SDK built for")
            || Build.MANUFACTURER.contains("Genymotion")
            || Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic")
            || "google_sdk" == Build.PRODUCT
            || Build.HARDWARE.contains("ranchu")           // AVD x86_64 hardware
            || Build.HARDWARE.contains("goldfish"))        // AVD ARM hardware
    }

    /**
     * Базовий URL бекенду для поточного середовища.
     *
     * Логіка вибору:
     *   - release build → BASE_URL_RELEASE (production деплой, наприклад Render)
     *   - debug + emulator → BASE_URL_EMULATOR (типово http://10.0.2.2:8080)
     *   - debug + фізичний телефон → BASE_URL_DEVICE (IP комп'ютера у WiFi)
     *
     * Значення задаються в local.properties і не комітяться в git —
     * див. app/build.gradle.kts.
     */
    val baseUrl: String by lazy {
        when {
            !BuildConfig.DEBUG -> BuildConfig.BASE_URL_RELEASE
            isEmulator         -> BuildConfig.BASE_URL_EMULATOR
            else               -> BuildConfig.BASE_URL_DEVICE
        }
    }
}
