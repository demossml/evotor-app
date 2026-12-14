# Keep Evotor / Moshi if minify enabled later

# A-02: сохранить публичные классы Evotor SDK и модели приложения при R8.
-keep class ru.evotor.** { *; }
-keep class ru.sixthcup.evotor.** { *; }
-keep class org.json.** { *; }
-dontwarn ru.evotor.**
-dontwarn org.json.**
