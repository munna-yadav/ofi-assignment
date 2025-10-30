package com.example.edgedemo;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.example.edgedemo.gl.GLFrameView;

public class MainActivity extends Activity {
    private static final int REQUEST_CAMERA_PERMISSION = 200;

    private GLFrameView glView;
    private Button btnToggle;
    private TextView txtFps;
    private boolean useCanny = true;

    private final Handler renderHandler = new Handler(Looper.getMainLooper());
    private long lastFpsTime = 0L;
    private int frameCount = 0;

    static {
        System.loadLibrary("native-lib");
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        glView = findViewById(R.id.glView);
        btnToggle = findViewById(R.id.btnToggle);
        txtFps = findViewById(R.id.txtFps);

        btnToggle.setOnClickListener(v -> {
            useCanny = !useCanny;
            NativeProcessor.nativeSetUseCanny(useCanny);
            btnToggle.setText(useCanny ? "Mode: Canny" : "Mode: Gray");
        });

        NativeProcessor.nativeSetUseCanny(useCanny);

        requestCameraPermission();
    }

    private void requestCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, REQUEST_CAMERA_PERMISSION);
        } else {
            startRenderingLoop();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CAMERA_PERMISSION && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startRenderingLoop();
        } else {
            Toast.makeText(this, "Camera permission required", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void startRenderingLoop() {
        // For now render a synthetic frame via native code to validate GL + JNI path
        final int width = 640;
        final int height = 480;
        final byte[] dummyYuv = new byte[width * height * 3 / 2]; // placeholder
        final byte[] rgba = new byte[width * height * 4];

        lastFpsTime = System.currentTimeMillis();
        frameCount = 0;

        renderHandler.post(new Runnable() {
            @Override
            public void run() {
                NativeProcessor.nativeProcessYuvToRgba(dummyYuv, width, height, width, width, rgba);
                glView.updateFrame(rgba, width, height);
                updateFps(width, height);
                renderHandler.postDelayed(this, 16); // ~60fps target; device will cap
            }
        });
    }

    private void updateFps(int width, int height) {
        frameCount++;
        long now = System.currentTimeMillis();
        if (now - lastFpsTime >= 1000) {
            int fps = frameCount;
            frameCount = 0;
            lastFpsTime = now;
            txtFps.setText("FPS: " + fps + "  Res: " + width + "x" + height + (NativeProcessor.nativeIsOpenCvAvailable() ? "  (OpenCV)" : "  (no OpenCV)"));
        }
    }
}
