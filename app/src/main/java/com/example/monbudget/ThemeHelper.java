package com.example.monbudget;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.util.TypedValue;

public class ThemeHelper {

    public static final int THEME_CLAIR = 0;
    public static final int THEME_SOMBRE = 1;
    public static final int THEME_CHALEUREUX = 2;

    private static final String PREFS = "monbudget_prefs";
    private static final String KEY_THEME = "theme_id";

    public static void saveTheme(Context context, int themeId) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        prefs.edit().putInt(KEY_THEME, themeId).apply();
    }

    public static int getTheme(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return prefs.getInt(KEY_THEME, THEME_CLAIR);
    }

    // must be called before setContentView()
    public static void applyTheme(Activity activity) {
        int themeId = getTheme(activity);
        if (themeId == THEME_SOMBRE) {
            activity.setTheme(R.style.Theme_MonBudget_Sombre);
        } else if (themeId == THEME_CHALEUREUX) {
            activity.setTheme(R.style.Theme_MonBudget_Chaleureux);
        } else {
            activity.setTheme(R.style.Theme_MonBudget_Clair);
        }
    }

    public static String getThemeName(Context context, int themeId) {
        if (themeId == THEME_SOMBRE) {
            return context.getString(R.string.theme_sombre);
        } else if (themeId == THEME_CHALEUREUX) {
            return context.getString(R.string.theme_chaleureux);
        }
        return context.getString(R.string.theme_clair);
    }

    // reads a color of the current theme, ex: getColor(this, R.attr.colorDanger)
    public static int getColor(Context context, int attr) {
        TypedValue value = new TypedValue();
        context.getTheme().resolveAttribute(attr, value, true);
        return value.data;
    }

    // green if ok, orange from 85%, red if the budget is passed
    public static int getStatusColor(Context context, int pourcent) {
        if (pourcent > 100) {
            return getColor(context, R.attr.colorDanger);
        } else if (pourcent >= 85) {
            return getColor(context, R.attr.colorWarning);
        }
        return getColor(context, R.attr.colorSuccess);
    }
}
