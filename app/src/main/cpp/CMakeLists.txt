cmake_minimum_required(VERSION 3.4.1)

add_library(
    native-lib
    SHARED
    native-lib.cpp # Will create this file soon
)

find_library(
    log-lib
    log
)

target_link_libraries(
    native-lib
    ${log-lib}
    # opencv_java4 # Uncomment and link to OpenCV if available
)
