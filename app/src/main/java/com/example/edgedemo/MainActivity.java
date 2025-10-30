package com.example.edgedemo;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.ImageFormat;
import android.hardware.camera2.*;
import android.media.Image;
import android.media.ImageReader;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.util.Size;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.example.edgedemo.gl.GLFrameView;

import java.nio.ByteBuffer;
import java.util.Arrays;

public class MainActivity extends Activity {
    private static final int REQUEST_CAMERA_PERMISSION = 200;

    private GLFrameView glView;
    private Button btnToggle;
    private TextView txtFps;
    private boolean useCanny = true;

    private HandlerThread cameraThread;
    private Handler cameraHandler;

    private CameraDevice cameraDevice;
    private CameraCaptureSession captureSession;
    private ImageReader imageReader;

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

    @Override
    protected void onDestroy() {
        super.onDestroy();
        closeCamera();
        stopCameraThread();
    }

    private void requestCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, REQUEST_CAMERA_PERMISSION);
        } else {
            startCamera();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CAMERA_PERMISSION && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            Toast.makeText(this, "Camera permission required", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void startCamera() {
        startCameraThread();
        CameraManager manager = (CameraManager) getSystemService(CAMERA_SERVICE);
        try {
            String cameraId = manager.getCameraIdList()[0];
            CameraCharacteristics chars = manager.getCameraCharacteristics(cameraId);
            StreamConfigurationMap map = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
            Size[] sizes = map.getOutputSizes(ImageFormat.YUV_420_888);
            Size chosen = sizes != null && sizes.length > 0 ? sizes[0] : new Size(640, 480);

            imageReader = ImageReader.newInstance(chosen.getWidth(), chosen.getHeight(), ImageFormat.YUV_420_888, 2);
            imageReader.setOnImageAvailableListener(onImageAvailableListener, cameraHandler);

            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                return;
            }
            manager.openCamera(cameraId, stateCallback, cameraHandler);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Camera open failed", Toast.LENGTH_SHORT).show();
        }
    }

    private void startCameraThread() {
        cameraThread = new HandlerThread("CameraBackground");
        cameraThread.start();
        cameraHandler = new Handler(cameraThread.getLooper());
    }

    private void stopCameraThread() {
        if (cameraThread != null) {
            cameraThread.quitSafely();
            try {
                cameraThread.join();
            } catch (InterruptedException ignored) {}
            cameraThread = null;
            cameraHandler = null;
        }
    }

    private final CameraDevice.StateCallback stateCallback = new CameraDevice.StateCallback() {
        @Override
        public void onOpened(@NonNull CameraDevice camera) {
            cameraDevice = camera;
            createCaptureSession();
        }
        @Override
        public void onDisconnected(@NonNull CameraDevice camera) {
            camera.close();
            cameraDevice = null;
        }
        @Override
        public void onError(@NonNull CameraDevice camera, int error) {
            camera.close();
            cameraDevice = null;
        }
    };

    private void createCaptureSession() {
        try {
            CaptureRequest.Builder requestBuilder = cameraDevice.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            requestBuilder.addTarget(imageReader.getSurface());
            cameraDevice.createCaptureSession(Arrays.asList(imageReader.getSurface()), new CameraCaptureSession.StateCallback() {
                @Override
                public void onConfigured(@NonNull CameraCaptureSession session) {
                    captureSession = session;
                    try {
                        requestBuilder.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO);
                        session.setRepeatingRequest(requestBuilder.build(), null, cameraHandler);
                        resetFps();
                    } catch (CameraAccessException e) {
                        e.printStackTrace();
                    }
                }
                @Override
                public void onConfigureFailed(@NonNull CameraCaptureSession session) {}
            }, cameraHandler);
        } catch (CameraAccessException e) {
            e.printStackTrace();
        }
    }

    private final ImageReader.OnImageAvailableListener onImageAvailableListener = reader -> {
        Image image = null;
        try {
            image = reader.acquireLatestImage();
            if (image == null) return;
            if (image.getFormat() != ImageFormat.YUV_420_888) return;
            int width = image.getWidth();
            int height = image.getHeight();

            byte[] nv21 = yuv420ToNV21(image);
            byte[] rgba = new byte[width * height * 4];
            // Using width for strides simplifies to tightly packed assumption for demo
            NativeProcessor.nativeProcessYuvToRgba(nv21, width, height, width, width, rgba);

            runOnUiThread(() -> {
                glView.updateFrame(rgba, width, height);
                updateFps(width, height);
            });
        } finally {
            if (image != null) image.close();
        }
    };

    private static byte[] yuv420ToNV21(Image image) {
        Image.Plane[] planes = image.getPlanes();
        ByteBuffer yBuffer = planes[0].getBuffer();
        ByteBuffer uBuffer = planes[1].getBuffer();
        ByteBuffer vBuffer = planes[2].getBuffer();

        int ySize = yBuffer.remaining();
        int uSize = uBuffer.remaining();
        int vSize = vBuffer.remaining();

        byte[] nv21 = new byte[ySize + uSize + vSize];

        // Y goes first
        yBuffer.get(nv21, 0, ySize);

        // VU interleaved (NV21) - some devices give UV planes; here we append V then U to form VU
        byte[] uBytes = new byte[uSize];
        byte[] vBytes = new byte[vSize];
        uBuffer.get(uBytes);
        vBuffer.get(vBytes);

        // Interleave V and U (best-effort; actual stride/pixel stride vary by device)
        int pos = ySize;
        int min = Math.min(uBytes.length, vBytes.length);
        for (int i = 0; i < min; i += 1) {
            nv21[pos++] = vBytes[i];
            nv21[pos++] = uBytes[i];
        }
        return nv21;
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

    private void resetFps() {
        frameCount = 0;
        lastFpsTime = System.currentTimeMillis();
    }

    private void closeCamera() {
        if (captureSession != null) {
            try { captureSession.stopRepeating(); } catch (Exception ignored) {}
            try { captureSession.abortCaptures(); } catch (Exception ignored) {}
            captureSession.close();
            captureSession = null;
        }
        if (cameraDevice != null) {
            cameraDevice.close();
            cameraDevice = null;
        }
        if (imageReader != null) {
            imageReader.close();
            imageReader = null;
        }
    }
}
