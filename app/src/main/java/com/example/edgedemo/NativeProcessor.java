package com.example.edgedemo;

public class NativeProcessor {
    static {
        System.loadLibrary("native-lib");
    }

    public static native void nativeSetUseCanny(boolean useCanny);
    public static native boolean nativeIsOpenCvAvailable();

    public static native void nativeProcessYuvToRgba(
            byte[] yuv,
            int width,
            int height,
            int strideY,
            int strideUV,
            byte[] outRgba
    );
}
