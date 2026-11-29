package com.example.monbudget;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

// choose the theme: Clair, Sombre or Chaleureux
public class ThemeActivity extends BaseActivity {

    private RadioGroup radioThemes;
    private View apercuFond, apercuCarte, apercuPrincipal, apercuAccent;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_theme);
        afficherRetour();

        radioThemes = findViewById(R.id.radioThemes);
        apercuFond = findViewById(R.id.apercuFond);
        apercuCarte = findViewById(R.id.apercuCarte);
        apercuPrincipal = findViewById(R.id.apercuPrincipal);
        apercuAccent = findViewById(R.id.apercuAccent);
        Button btnAppliquer = findViewById(R.id.btnAppliquer);

        // check the current theme
        int actuel = ThemeHelper.getTheme(this);
        if (actuel == ThemeHelper.THEME_SOMBRE) {
            radioThemes.check(R.id.radioSombre);
        } else if (actuel == ThemeHelper.THEME_CHALEUREUX) {
            radioThemes.check(R.id.radioChaleureux);
        } else {
            radioThemes.check(R.id.radioClair);
        }
        afficherApercu(actuel);

        // the preview changes as soon as a theme is checked
        radioThemes.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                afficherApercu(themeCoche());
            }
        });

        btnAppliquer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int choix = themeCoche();
                ThemeHelper.saveTheme(ThemeActivity.this, choix);
                Toast.makeText(ThemeActivity.this,
                        getString(R.string.theme_applique, ThemeHelper.getThemeName(ThemeActivity.this, choix)),
                        Toast.LENGTH_SHORT).show();
                recreate();   // rebuild the screen with the new theme
            }
        });
    }

    private int themeCoche() {
        int id = radioThemes.getCheckedRadioButtonId();
        if (id == R.id.radioSombre) {
            return ThemeHelper.THEME_SOMBRE;
        } else if (id == R.id.radioChaleureux) {
            return ThemeHelper.THEME_CHALEUREUX;
        }
        return ThemeHelper.THEME_CLAIR;
    }

    // 4 small squares with the colors of the theme
    private void afficherApercu(int theme) {
        int fond, carte, principal, accent;
        if (theme == ThemeHelper.THEME_SOMBRE) {
            fond = R.color.sombre_background;
            carte = R.color.sombre_card;
            principal = R.color.sombre_lime;
            accent = R.color.sombre_danger;
        } else if (theme == ThemeHelper.THEME_CHALEUREUX) {
            fond = R.color.chaleureux_background;
            carte = R.color.chaleureux_violet;
            principal = R.color.chaleureux_coral;
            accent = R.color.chaleureux_success;
        } else {
            fond = R.color.clair_background;
            carte = R.color.clair_card;
            principal = R.color.clair_primary;
            accent = R.color.clair_warning;
        }
        apercuFond.setBackgroundColor(ContextCompat.getColor(this, fond));
        apercuCarte.setBackgroundColor(ContextCompat.getColor(this, carte));
        apercuPrincipal.setBackgroundColor(ContextCompat.getColor(this, principal));
        apercuAccent.setBackgroundColor(ContextCompat.getColor(this, accent));
    }
}
