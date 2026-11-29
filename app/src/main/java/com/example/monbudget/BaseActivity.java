package com.example.monbudget;

import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;

import androidx.appcompat.app.AppCompatActivity;

// every screen extends this class:
// it applies the saved theme and handles the options menu
public class BaseActivity extends AppCompatActivity {

    private int themeOuvert; // theme used when the screen was created

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);   // before setContentView() in the child class
        super.onCreate(savedInstanceState);
        themeOuvert = ThemeHelper.getTheme(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // the theme was changed on another screen: rebuild this one
        if (ThemeHelper.getTheme(this) != themeOuvert) {
            recreate();
        }
    }

    // shows the back arrow in the action bar (for the secondary screens)
    protected void afficherRetour() {
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        if (MenuHelper.onItemSelected(this, item)) {
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
