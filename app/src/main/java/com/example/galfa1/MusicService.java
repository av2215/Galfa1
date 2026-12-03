package com.example.galfa1;

import android.app.Service;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.IBinder;

import androidx.annotation.Nullable;

public class MusicService extends Service {
    private Thread playerThread;
    private volatile boolean isPlaying = false;
    private AudioTrack audioTrack;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && "ACTION_STOP".equals(intent.getAction())) {
            stopPlay();
            stopSelf();
            return START_NOT_STICKY;
        }

        if (!isPlaying) {
            startPlay();
        }
        return START_STICKY;
    }

    private void startPlay() {
        isPlaying = true;
        playerThread = new Thread(() -> {
            int sampleRate = 44100;
            int channelConfig = AudioFormat.CHANNEL_OUT_MONO;
            int audioFormat = AudioFormat.ENCODING_PCM_16BIT;
            int bufferSize = AudioTrack.getMinBufferSize(sampleRate, channelConfig, audioFormat);

            audioTrack = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setEncoding(audioFormat)
                            .setSampleRate(sampleRate)
                            .setChannelMask(channelConfig)
                            .build())
                    .setBufferSizeInBytes(Math.max(bufferSize, 4096))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build();

            try {
                audioTrack.play();
            } catch (Exception e) {
                isPlaying = false;
                return;
            }

            // Frequencies (Hz) for a cheerful melody sequence
            double[] notes = {523.25, 587.33, 659.25, 698.46, 783.99, 880.00, 987.77, 1046.50};
            int[] melodySequence = {0, 2, 4, 2, 0, 2, 4, 4, 5, 4, 2, 0, 2, 4, 2, 0};
            int noteDurationMs = 250;

            while (isPlaying) {
                for (int noteIndex : melodySequence) {
                    if (!isPlaying) break;
                    double freq = notes[noteIndex];
                    int numSamples = (int) (sampleRate * (noteDurationMs / 1000.0));
                    short[] buffer = new short[numSamples];

                    for (int i = 0; i < numSamples; i++) {
                        double t = (double) i / sampleRate;
                        double envelope = 1.0;
                        if (i < 1000) {
                            envelope = (double) i / 1000.0;
                        } else if (i > numSamples - 1000) {
                            envelope = (double) (numSamples - i) / 1000.0;
                        }

                        buffer[i] = (short) (Math.sin(2 * Math.PI * freq * t) * 8000 * envelope);
                    }

                    if (audioTrack != null && audioTrack.getState() == AudioTrack.STATE_INITIALIZED) {
                        audioTrack.write(buffer, 0, buffer.length);
                    }
                }
                try {
                    Thread.sleep(400);
                } catch (InterruptedException e) {
                    break;
                }
            }

            if (audioTrack != null) {
                try {
                    audioTrack.stop();
                    audioTrack.release();
                } catch (Exception ignored) {}
                audioTrack = null;
            }
        });
        playerThread.start();
    }

    private void stopPlay() {
        isPlaying = false;
        if (playerThread != null) {
            playerThread.interrupt();
            playerThread = null;
        }
        if (audioTrack != null) {
            try {
                audioTrack.stop();
                audioTrack.release();
            } catch (Exception ignored) {}
            audioTrack = null;
        }
    }

    @Override
    public void onDestroy() {
        stopPlay();
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
