package com.example.galfa1;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Activity6 extends BaseActivity {
    private TextView tvStatus;
    private ListView listView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_6);

        tvStatus = findViewById(R.id.tvStatus);
        listView = findViewById(R.id.listView);
    }

    public void startLocationTracking(View view) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 102);
            return;
        }
        Intent intent = new Intent(this, LocationTrackingService.class);
        startService(intent);
        tvStatus.setText("Status: Background location tracking started.");
        Toast.makeText(this, "Location tracking started in background", Toast.LENGTH_SHORT).show();
    }

    public void stopLocationTracking(View view) {
        Intent intent = new Intent(this, LocationTrackingService.class);
        stopService(intent);
        tvStatus.setText("Status: Background location tracking stopped.");
        Toast.makeText(this, "Location tracking stopped", Toast.LENGTH_SHORT).show();
    }

    public void uploadAndShowList(View view) {
        List<String> points = new ArrayList<>(LocationTrackingService.getLocationPoints());
        if (points.isEmpty()) {
            tvStatus.setText("Status: No location points recorded yet.");
            Toast.makeText(this, "No location data to upload", Toast.LENGTH_SHORT).show();
            return;
        }

        tvStatus.setText("Status: Uploading location data to cloud...");

        StringBuilder sb = new StringBuilder();
        for (String p : points) {
            sb.append(p).append("\n");
        }

        Map<String, Object> locationData = new HashMap<>();
        locationData.put("points", points);
        locationData.put("data", sb.toString());
        locationData.put("timestamp", System.currentTimeMillis());

        FBRef.refLocations.document("latest_locations")
                .set(locationData)
                .addOnSuccessListener(aVoid -> {
                    tvStatus.setText("Status: Uploaded successfully! Displaying points:");
                    displayPointsInListView(points);
                    Toast.makeText(this, "Uploaded to cloud successfully!", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    tvStatus.setText("Upload failed: " + e.getMessage() + ". Displaying local points:");
                    displayPointsInListView(points);
                });
    }

    private void displayPointsInListView(List<String> points) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, new ArrayList<>(points));
        listView.setAdapter(adapter);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 102) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startLocationTracking(null);
            } else {
                tvStatus.setText("Status: Location permission is required for tracking.");
            }
        }
    }
}
