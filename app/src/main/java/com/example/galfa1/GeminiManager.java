package com.example.galfa1;

import android.graphics.Bitmap;

import com.google.ai.client.generativeai.GenerativeModel;
import com.google.ai.client.generativeai.type.Content;
import com.google.ai.client.generativeai.type.GenerateContentResponse;
import com.google.ai.client.generativeai.type.ImagePart;
import com.google.ai.client.generativeai.type.Part;
import com.google.ai.client.generativeai.type.TextPart;

import java.util.ArrayList;
import java.util.List;

public class GeminiManager {
    private static GeminiManager instance;
    private GenerativeModel gemini;

    private GeminiManager() {
        gemini = new GenerativeModel(
                "gemini-3.5-flash-lite",
                BuildConfig.Gemini_API_Key
        );
    }

    public static synchronized GeminiManager getInstance() {
        if (instance == null) {
            instance = new GeminiManager();
        }
        return instance;
    }

    public void sendTextWithPhotoPrompt(String prompt, Bitmap photo, GeminiCallback callback) {
        new Thread(() -> {
            try {
                List<Part> parts = new ArrayList<>();
                parts.add(new TextPart(prompt));
                parts.add(new ImagePart(photo));
                Content content = new Content(parts);

                GenerateContentResponse response = kotlinx.coroutines.BuildersKt.runBlocking(
                        kotlin.coroutines.EmptyCoroutineContext.INSTANCE,
                        (scope, continuation) -> gemini.generateContent(new Content[]{content}, continuation)
                );

                if (response != null && response.getText() != null) {
                    callback.onSuccess(response.getText());
                } else {
                    callback.onFailure(new Exception("Empty response from Gemini"));
                }
            } catch (Exception e) {
                callback.onFailure(e);
            }
        }).start();
    }
}
