
package com.example.fasion;

import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;

public class ThemeManager {

    private static final String PREFS = "AppThemeSettings";
    private static final String KEY_DARK_MODE = "dark_mode";

    // Проверяем, включена ли тёмная тема
    public static boolean isDarkMode(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_DARK_MODE, false);
    }

    // Применяем сохранённую тему
    public static void applyTheme(Context context) {
        boolean darkMode = isDarkMode(context);

        AppCompatDelegate.setDefaultNightMode(
                darkMode
                        ? AppCompatDelegate.MODE_NIGHT_YES
                        : AppCompatDelegate.MODE_NIGHT_NO
        );
    }

    // Переключаем тему
    public static void toggleTheme(Context context) {
        boolean darkMode = !isDarkMode(context);

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_DARK_MODE, darkMode)
                .apply();

        applyTheme(context);
    }
}
