#include <jni.h>
#include <string>
extern "C" JNIEXPORT void JNICALL
Java_com_example_edgedemo_MainActivity_processFrameNative(JNIEnv* env, jobject /* this */, jbyteArray frameData, jint width, jint height) {
    // Native Frame Processing Stub. To be implemented later with OpenCV.
}
