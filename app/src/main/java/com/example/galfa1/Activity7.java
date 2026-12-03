package com.example.galfa1;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

public class Activity7 extends BaseActivity {
    private TextView tvStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_7);
        tvStatus = findViewById(R.id.tvStatus);
    }

    public void startListening(View view) {
        Intent intent = new Intent(this, PowerListenService.class);
        startService(intent);
        tvStatus.setText("Status: Listening for charger connection/disconnection...");
    }

    public void stopListening(View view) {
        Intent intent = new Intent(this, PowerListenService.class);
        stopService(intent);
        tvStatus.setText("Status: Stopped listening.");
    }
}
