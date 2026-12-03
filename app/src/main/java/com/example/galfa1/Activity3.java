package com.example.galfa1;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class Activity3 extends BaseActivity implements LocationListener, SensorEventListener {
    private TextView tvInfo;
    private ImageView imageView;

    private LocationManager locationManager;
    private SensorManager sensorManager;
    private Sensor accelerometer;
    private Sensor magnetometer;

    private Location currentLocation;
    private final float[] gravity = new float[3];
    private final float[] geomagnetic = new float[3];
    private boolean hasGravity = false;
    private boolean hasGeomagnetic = false;

    private float azimuth = 0f;
    private float pitch = 0f;
    private float roll = 0f;

    private String recordedInfo = "";

    private final ActivityResultLauncher<Void> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), bitmap -> {
                if (bitmap != null) {
                    onPhotoCaptured(bitmap);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_3);

        tvInfo = findViewById(R.id.tvInfo);
        imageView = findViewById(R.id.imageView);

        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);

        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        }

        startLocationTracking();
    }

    public void takePhoto(View view) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.CAMERA,
                    Manifest.permission.ACCESS_FINE_LOCATION
            }, 100);
            return;
        }
        takePictureLauncher.launch(null);
    }

    private void onPhotoCaptured(Bitmap bitmap) {
        imageView.setImageBitmap(bitmap);
        recordedInfo = buildInfoString();
        tvInfo.setText("Saving photo & info to Firestore (FBRef)...");

        new Thread(() -> {
            String base64Image = bitmapToBase64(bitmap);

            Map<String, Object> photoData = new HashMap<>();
            photoData.put("image", base64Image);
            photoData.put("latitude", currentLocation != null ? currentLocation.getLatitude() : 0.0);
            photoData.put("longitude", currentLocation != null ? currentLocation.getLongitude() : 0.0);
            photoData.put("altitude", currentLocation != null ? currentLocation.getAltitude() : 0.0);
            photoData.put("azimuth", azimuth);
            photoData.put("pitch", pitch);
            photoData.put("roll", roll);
            photoData.put("info", recordedInfo);
            photoData.put("timestamp", System.currentTimeMillis());

            runOnUiThread(() -> {
                FBRef.refImageFull.document("latest_photo")
                        .set(photoData)
                        .addOnSuccessListener(aVoid -> {
                            tvInfo.setText("Photo & data saved to Firestore successfully!\n\n" + recordedInfo);
                            Toast.makeText(this, "Saved to Firestore", Toast.LENGTH_SHORT).show();
                        })
                        .addOnFailureListener(e -> {
                            tvInfo.setText("Save failed: " + e.getMessage());
                        });
            });
        }).start();
    }

    public void downloadPhoto(View view) {
        tvInfo.setText("Fetching photo & info from Firestore (FBRef)...");

        FBRef.refImageFull.document("latest_photo")
                .get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String base64Image = documentSnapshot.getString("image");
                        String info = documentSnapshot.getString("info");
                        if (info == null) info = buildInfoString();

                        if (base64Image != null && !base64Image.isEmpty()) {
                            Bitmap bitmap = base64ToBitmap(base64Image);
                            imageView.setImageBitmap(bitmap);
                            tvInfo.setText("Photo loaded from Firestore successfully!\n\n" + info);
                            Toast.makeText(this, "Loaded from Firestore", Toast.LENGTH_SHORT).show();
                        } else {
                            tvInfo.setText("No image data found in Firestore document.");
                        }
                    } else {
                        tvInfo.setText("No photo found in Firestore. Please take and save a photo first.");
                    }
                })
                .addOnFailureListener(e -> {
                    tvInfo.setText("Load failed: " + e.getMessage());
                });
    }

    private String bitmapToBase64(Bitmap bitmap) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, byteArrayOutputStream);
        byte[] byteArray = byteArrayOutputStream.toByteArray();
        return Base64.encodeToString(byteArray, Base64.DEFAULT);
    }

    private Bitmap base64ToBitmap(String base64Str) {
        byte[] decodedBytes = Base64.decode(base64Str, Base64.DEFAULT);
        return BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
    }

    private String buildInfoString() {
        double lat = currentLocation != null ? currentLocation.getLatitude() : 0.0;
        double lon = currentLocation != null ? currentLocation.getLongitude() : 0.0;
        double alt = currentLocation != null ? currentLocation.getAltitude() : 0.0;

        return String.format(Locale.US,
                "3D Coordinates:\nLat: %.4f, Lon: %.4f, Alt: %.1f m\n\n" +
                        "Orientation (Rel to North): %.1f°\n" +
                        "Physical Orientation: Pitch: %.1f°, Roll: %.1f°",
                lat, lon, alt, azimuth, pitch, roll);
    }

    @SuppressLint("MissingPermission")
    private void startLocationTracking() {
        if (locationManager == null) return;
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, this, getMainLooper());
                currentLocation = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            }
            if (currentLocation == null && locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 1000, 0, this, getMainLooper());
                currentLocation = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            }
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            System.arraycopy(event.values, 0, gravity, 0, event.values.length);
            hasGravity = true;
        } else if (event.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
            System.arraycopy(event.values, 0, geomagnetic, 0, event.values.length);
            hasGeomagnetic = true;
        }

        if (hasGravity && hasGeomagnetic) {
            float[] R = new float[9];
            float[] I = new float[9];
            if (SensorManager.getRotationMatrix(R, I, gravity, geomagnetic)) {
                float[] orientation = new float[3];
                SensorManager.getOrientation(R, orientation);
                float az = (float) Math.toDegrees(orientation[0]);
                if (az < 0) {
                    az += 360f;
                }
                azimuth = az;
                pitch = (float) Math.toDegrees(orientation[1]);
                roll = (float) Math.toDegrees(orientation[2]);
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    @Override
    public void onLocationChanged(@NonNull Location location) {
        this.currentLocation = location;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onStatusChanged(String provider, int status, Bundle extras) {}

    @Override
    public void onProviderEnabled(@NonNull String provider) {}

    @Override
    public void onProviderDisabled(@NonNull String provider) {}

    @Override
    protected void onResume() {
        super.onResume();
        if (sensorManager != null) {
            if (accelerometer != null) {
                sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI);
            }
            if (magnetometer != null) {
                sensorManager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_UI);
            }
        }
        startLocationTracking();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
        if (locationManager != null && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            locationManager.removeUpdates(this);
        }
    }
}
