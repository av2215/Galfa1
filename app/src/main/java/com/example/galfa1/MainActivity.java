package com.example.galfa1;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends BaseActivity implements LocationListener {
    private TextView tv;
    private LocationManager lm;
    private boolean isTracking = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        tv = findViewById(R.id.tv);
        lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
    }

    public void button(View view) {
        if (!hasLocationPermission()) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                    1);
            return;
        }
        isTracking = true;
        startLocationUpdates();
    }

    private boolean hasLocationPermission() {
        return ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 1 && hasLocationPermission()) {
            isTracking = true;
            startLocationUpdates();
        }
    }

    @SuppressLint("MissingPermission")
    private void startLocationUpdates() {
        if (lm == null || !hasLocationPermission()) return;

        boolean hasFine = ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean gpsEnabled = hasFine && lm.isProviderEnabled(LocationManager.GPS_PROVIDER);
        boolean networkEnabled = lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        boolean fusedEnabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && lm.isProviderEnabled(LocationManager.FUSED_PROVIDER);

        if (!gpsEnabled && !networkEnabled && !fusedEnabled) {
            tv.setText("Location services are disabled. Please turn on Location in device settings.");
            return;
        }

        lm.removeUpdates(this);

        if (gpsEnabled) {
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, this, getMainLooper());
        }
        if (networkEnabled) {
            lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 1000, 0, this, getMainLooper());
        }
        if (fusedEnabled) {
            lm.requestLocationUpdates(LocationManager.FUSED_PROVIDER, 1000, 0, this, getMainLooper());
        }

        Location bestLastLoc = null;
        if (gpsEnabled) {
            bestLastLoc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
        }
        if (bestLastLoc == null && fusedEnabled) {
            bestLastLoc = lm.getLastKnownLocation(LocationManager.FUSED_PROVIDER);
        }
        if (bestLastLoc == null && networkEnabled) {
            bestLastLoc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
        }

        if (bestLastLoc != null) {
            displayLocation(bestLastLoc);
        } else {
            tv.setText("Acquiring location fix...");
        }
    }

    private void displayLocation(Location loc) {
        String time = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date(loc.getTime()));
        tv.setText("Coordinates (" + loc.getProvider() + "):\n"
                + "Lat: " + loc.getLatitude() + "\n"
                + "Lon: " + loc.getLongitude() + "\n"
                + "Alt: " + loc.getAltitude() + " m\n"
                + "Accuracy: " + loc.getAccuracy() + " m\n"
                + "Updated: " + time);
    }

    @Override
    public void onLocationChanged(@NonNull Location location) {
        displayLocation(location);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onStatusChanged(String provider, int status, Bundle extras) {
        // Stub required for API < 30 compatibility to prevent AbstractMethodError crash
    }

    @Override
    public void onProviderEnabled(@NonNull String provider) {
        // Stub required for API < 30 compatibility
    }

    @Override
    public void onProviderDisabled(@NonNull String provider) {
        // Stub required for API < 30 compatibility
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isTracking && hasLocationPermission()) {
            startLocationUpdates();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (lm != null && hasLocationPermission()) {
            lm.removeUpdates(this);
        }
    }
}
