#include <jni.h>
#include <android/log.h>
#include <vector>

// If OpenCV is available, include headers; otherwise compile without processing.
#if __has_include(<opencv2/opencv.hpp>)
  #define HAS_OPENCV 1
  #include <opencv2/opencv.hpp>
  using namespace cv;
#else
  #define HAS_OPENCV 0
#endif

#define LOG_TAG "NativeProcessor"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

extern "C" {

static bool g_useCanny = true;

JNIEXPORT void JNICALL
Java_com_example_edgedemo_NativeProcessor_nativeSetUseCanny(JNIEnv*, jclass, jboolean useCanny) {
    g_useCanny = useCanny;
}

JNIEXPORT jboolean JNICALL
Java_com_example_edgedemo_NativeProcessor_nativeIsOpenCvAvailable(JNIEnv*, jclass) {
#if HAS_OPENCV
    return JNI_TRUE;
#else
    return JNI_FALSE;
#endif
}

JNIEXPORT void JNICALL
Java_com_example_edgedemo_NativeProcessor_nativeProcessYuvToRgba(
        JNIEnv* env, jclass,
        jbyteArray yuvData,
        jint width,
        jint height,
        jint strideY,
        jint strideUV,
        jbyteArray outRgba) {

    jbyte* yuvPtr = env->GetByteArrayElements(yuvData, nullptr);
    jbyte* outPtr = env->GetByteArrayElements(outRgba, nullptr);

#if HAS_OPENCV
    // Assume YUV_420_888 with NV21-like contiguous buffer from ImageReader (to be aligned later)
    // For now, fallback to simple grayscale fill if actual planes unsupported in this stub.
    try {
        // Create RGBA Mat for output
        Mat rgba(height, width, CV_8UC4, reinterpret_cast<unsigned char*>(outPtr));

        // Minimal grayscale fallback without true YUV conversion if we don't have planes
        // Fill with gradient as placeholder to validate rendering chain without camera buffers
        // Real implementation will construct Y, U, V Mats using provided strides and convert via cvtColorTwoPlane
        Mat gray(height, width, CV_8UC1);
        for (int r = 0; r < height; ++r) {
            unsigned char val = static_cast<unsigned char>((r * 255) / (height ? height : 1));
            std::memset(gray.ptr(r), val, static_cast<size_t>(width));
        }

        if (g_useCanny) {
            Mat edges;
            Canny(gray, edges, 80.0, 160.0);
            cvtColor(edges, rgba, COLOR_GRAY2RGBA);
        } else {
            cvtColor(gray, rgba, COLOR_GRAY2RGBA);
        }
    } catch (const std::exception& ex) {
        LOGE("OpenCV processing error: %s", ex.what());
    }
#else
    // No OpenCV: write a simple test pattern into outPtr to keep pipeline alive
    const int w = width;
    const int h = height;
    for (int y = 0; y < h; ++y) {
        for (int x = 0; x < w; ++x) {
            const int idx = (y * w + x) * 4;
            outPtr[idx + 0] = (jbyte)((x * 255) / (w ? w : 1)); // R
            outPtr[idx + 1] = (jbyte)((y * 255) / (h ? h : 1)); // G
            outPtr[idx + 2] = (jbyte)128;                       // B
            outPtr[idx + 3] = (jbyte)255;                       // A
        }
    }
#endif

    env->ReleaseByteArrayElements(yuvData, yuvPtr, JNI_ABORT);
    env->ReleaseByteArrayElements(outRgba, outPtr, 0);
}

}
