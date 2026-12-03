package com.example.galfa1;

import android.content.Intent;
import android.view.Menu;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

public abstract class BaseActivity extends AppCompatActivity {

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        Class<?> targetClass = null;

        if (id == R.id.menu_main) {
            targetClass = MainActivity.class;
        } else if (id == R.id.menu_activity2) {
            targetClass = Activity2.class;
        } else if (id == R.id.menu_activity3) {
            targetClass = Activity3.class;
        } else if (id == R.id.menu_activity4) {
            targetClass = Activity4.class;
        } else if (id == R.id.menu_activity5) {
            targetClass = Activity5.class;
        } else if (id == R.id.menu_activity6) {
            targetClass = Activity6.class;
        } else if (id == R.id.menu_activity71) {
            targetClass = Activity7.class;
        }

        if (targetClass != null && !this.getClass().equals(targetClass)) {
            Intent intent = new Intent(this, targetClass);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
