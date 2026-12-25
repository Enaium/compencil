# Copyright (c) 2026 Enaium
#
# Permission is hereby granted, free of charge, to any person obtaining a copy
# of this software and associated documentation files (the "Software"), to deal
# in the Software without restriction, including without limitation the rights
# to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
# copies of the Software, and to permit persons to whom the Software is
# furnished to do so, subject to the following conditions:
#
# The above copyright notice and this permission notice shall be included in all
# copies or substantial portions of the Software.
#
# THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
# IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
# FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
# AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
# LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
# OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
# SOFTWARE.

cmake_minimum_required(VERSION 3.20)
project(compencil_jni CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_POSITION_INDEPENDENT_CODE ON)

if(NOT DEFINED JAVA_HOME)
    if(DEFINED ENV{JAVA_HOME})
        set(JAVA_HOME "$ENV{JAVA_HOME}")
    else()
        find_package(Java REQUIRED)
        get_filename_component(JAVA_HOME "${Java_JAVA_EXECUTABLE}" DIRECTORY)
        get_filename_component(JAVA_HOME "${JAVA_HOME}" DIRECTORY)
    endif()
endif()

find_path(JNI_INCLUDE_DIR jni.h
    PATHS "${JAVA_HOME}/include" "${JAVA_HOME}/include/darwin" "${JAVA_HOME}/include/linux" "${JAVA_HOME}/include/win32"
    NO_DEFAULT_PATH)
if(NOT JNI_INCLUDE_DIR)
    find_path(JNI_INCLUDE_DIR jni.h)
endif()
if(NOT JNI_INCLUDE_DIR)
    message(FATAL_ERROR "jni.h was not found under JAVA_HOME=${JAVA_HOME}")
endif()

if(ANDROID)
    find_path(JNI_MD_INCLUDE_DIR jni_md.h PATHS "${JNI_INCLUDE_DIR}/linux" "${JNI_INCLUDE_DIR}")
elseif(WIN32)
    find_path(JNI_MD_INCLUDE_DIR jni_md.h PATHS "${JNI_INCLUDE_DIR}/win32" "${JNI_INCLUDE_DIR}")
elseif(APPLE)
    find_path(JNI_MD_INCLUDE_DIR jni_md.h PATHS "${JNI_INCLUDE_DIR}/darwin" "${JNI_INCLUDE_DIR}")
else()
    find_path(JNI_MD_INCLUDE_DIR jni_md.h PATHS "${JNI_INCLUDE_DIR}/linux" "${JNI_INCLUDE_DIR}")
endif()
if(NOT JNI_MD_INCLUDE_DIR AND NOT ANDROID)
    message(FATAL_ERROR "jni_md.h was not found under JAVA_HOME=${JAVA_HOME}")
endif()

add_library(compencil_jni SHARED compencil_jni.cpp)
target_include_directories(compencil_jni PRIVATE "${JNI_INCLUDE_DIR}")
if(JNI_MD_INCLUDE_DIR)
    target_include_directories(compencil_jni PRIVATE "${JNI_MD_INCLUDE_DIR}")
endif()

if(ANDROID)
    target_link_libraries(compencil_jni PRIVATE dl log)
elseif(WIN32)
    target_link_libraries(compencil_jni PRIVATE)
else()
    target_link_libraries(compencil_jni PRIVATE ${CMAKE_DL_LIBS})
    if(APPLE)
        target_link_libraries(compencil_jni PRIVATE "-framework CoreFoundation" "-framework AppKit")
    endif()
endif()
