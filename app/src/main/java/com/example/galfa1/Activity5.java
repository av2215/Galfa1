package com.example.galfa1;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import java.util.List;
import java.util.Locale;

public class Activity5 extends BaseActivity {

    private Button btnRecord;
    private TextView tvStatus;
    private TextView tvMovementData;

    private boolean isRecording = false;
    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private Runnable liveUpdateRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_5);

        btnRecord = findViewById(R.id.btnRecord);
        tvStatus = findViewById(R.id.tvStatus);
        tvMovementData = findViewById(R.id.tvMovementData);

        updateUIState();
    }

    public void toggleRecording(View view) {
        Intent intent = new Intent(this, SensorRecordingService.class);
        if (!isRecording) {
            // Start background service
            isRecording = true;
            startService(intent);
            btnRecord.setText("Stop Recording");
            tvStatus.setText("Status: Recording movement in background...");
            tvMovementData.setText("");
            startLiveUpdates();
        } else {
            // Stop background service
            isRecording = false;
            stopLiveUpdates();
            stopService(intent);

            btnRecord.setText("Start Recording");

            List<String> points = SensorRecordingService.getRecordedPoints();
            tvStatus.setText(String.format(Locale.US, "Status: Recording stopped. Captured %d samples.", points.size()));

            if (points.isEmpty()) {
                tvMovementData.setText("No movement data recorded.");
            } else {
                StringBuilder sb = new StringBuilder();
                for (String data : points) {
                    sb.append(data).append("\n");
                }
                tvMovementData.setText(sb.toString());
            }
        }
    }

    private void startLiveUpdates() {
        stopLiveUpdates();
        liveUpdateRunnable = new Runnable() {
            @Override
            public void run() {
                if (isRecording) {
                    List<String> points = SensorRecordingService.getRecordedPoints();
                    tvStatus.setText(String.format(Locale.US, "Status: Recording... (%d samples captured)", points.size()));
                    tvMovementData.setText(""); // Keep results hidden until user clicks stop
                    uiHandler.postDelayed(this, 1000); // update status every 1s
                }
            }
        };
        uiHandler.post(liveUpdateRunnable);
    }

    private void stopLiveUpdates() {
        if (liveUpdateRunnable != null) {
            uiHandler.removeCallbacks(liveUpdateRunnable);
            liveUpdateRunnable = null;
        }
    }

    private void updateUIState() {
        isRecording = SensorRecordingService.isRunning;
        if (isRecording) {
            btnRecord.setText("Stop Recording");
            tvStatus.setText("Status: Recording movement in background...");
            tvMovementData.setText(""); // Keep results hidden while recording
            startLiveUpdates();
        } else {
            stopLiveUpdates();
            btnRecord.setText("Start Recording");
            List<String> points = SensorRecordingService.getRecordedPoints();
            if (!points.isEmpty()) {
                tvStatus.setText(String.format(Locale.US, "Status: Recording finished. Captured %d samples.", points.size()));
                StringBuilder sb = new StringBuilder();
                for (String data : points) {
                    sb.append(data).append("\n");
                }
                tvMovementData.setText(sb.toString());
            } else {
                tvStatus.setText("Status: Ready to record");
                tvMovementData.setText("");
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateUIState();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopLiveUpdates();
    }
}
