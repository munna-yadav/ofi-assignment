cmake_minimum_required(VERSION 3.4.1)

add_library(
    native-lib
    SHARED
    native-lib.cpp
)

find_library(
    log-lib
    log
)

# Optional OpenCV import via environment variable OPENCV_ANDROID_SDK
if(DEFINED ENV{OPENCV_ANDROID_SDK})
    set(OPENCV_SDK $ENV{OPENCV_ANDROID_SDK})
    message(STATUS "Using OpenCV SDK at: ${OPENCV_SDK}")
    include_directories(${OPENCV_SDK}/sdk/native/jni/include)
    add_library(opencv_java4 SHARED IMPORTED)
    set_target_properties(opencv_java4 PROPERTIES
        IMPORTED_LOCATION ${OPENCV_SDK}/sdk/native/libs/${ANDROID_ABI}/libopencv_java4.so)
    target_link_libraries(native-lib ${log-lib} opencv_java4)
else()
    message(WARNING "OPENCV_ANDROID_SDK not set. Building without OpenCV (test pattern only).")
    target_link_libraries(native-lib ${log-lib})
endif()
