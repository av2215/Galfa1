package com.example.galfa1;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.io.InputStream;

public class Activity4 extends BaseActivity {
    private ImageView imageView;
    private TextView tvDescription;

    private final ActivityResultLauncher<Void> takePhotoLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), bitmap -> {
                if (bitmap != null) {
                    processImageWithGemini(bitmap);
                }
            });

    private final ActivityResultLauncher<String> pickGalleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    try (InputStream inputStream = getContentResolver().openInputStream(uri)) {
                        Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
                        if (bitmap != null) {
                            processImageWithGemini(bitmap);
                        }
                    } catch (Exception e) {
                        tvDescription.setText("Error loading image: " + e.getMessage());
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_4);

        imageView = findViewById(R.id.imageView);
        tvDescription = findViewById(R.id.tvDescription);
    }

    public void button(View view) {
        String[] options = {"Take Photo", "Choose from Gallery"};
        new AlertDialog.Builder(this)
                .setTitle("Select Image Source")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        checkCameraPermissionAndLaunch();
                    } else {
                        pickGalleryLauncher.launch("image/*");
                    }
                })
                .show();
    }

    private void checkCameraPermissionAndLaunch() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, 101);
            return;
        }
        takePhotoLauncher.launch(null);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 101) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                takePhotoLauncher.launch(null);
            } else {
                tvDescription.setText("Camera permission is required to take a photo.");
            }
        }
    }

    private void processImageWithGemini(Bitmap bitmap) {
        imageView.setImageBitmap(bitmap);
        tvDescription.setText("AI (Gemini) is analyzing image content and guessing location...");

        Bitmap resizedBitmap = getResizedBitmap(bitmap, 1024);
        String prompt = "Analyze this image in detail and respond with:\n" +
                "Description of the image contents.\n" +
                "A guess regarding the location where the photo was taken (e.g. landmark, city, country, or environment) with reasoning.\n" +
                "Provide a brief response, no longer than 8 lines.\n" +
                "In the response, remove the asterisks so that the text is clean.";

        GeminiManager.getInstance().sendTextWithPhotoPrompt(prompt, resizedBitmap, new GeminiCallback() {
            @Override
            public void onSuccess(String result) {
                runOnUiThread(() -> tvDescription.setText("AI Image Analysis & Location Guess:\n\n" + result));
            }

            @Override
            public void onFailure(Throwable error) {
                runOnUiThread(() -> tvDescription.setText("Error analyzing image: " + error.getMessage()));
            }
        });
    }

    private Bitmap getResizedBitmap(Bitmap image, int maxSize) {
        int width = image.getWidth();
        int height = image.getHeight();

        float bitmapRatio = (float) width / (float) height;
        if (bitmapRatio > 1) {
            width = maxSize;
            height = (int) (width / bitmapRatio);
        } else {
            height = maxSize;
            width = (int) (height * bitmapRatio);
        }
        return Bitmap.createScaledBitmap(image, width, height, true);
    }
}
