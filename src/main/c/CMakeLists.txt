cmake_minimum_required(VERSION 3.22.1)
project(java_tsf C)

set(CMAKE_C_STANDARD 99)
set(CMAKE_C_STANDARD_REQUIRED ON)

add_library(tsf SHARED java_tsf.c)
target_include_directories(tsf PRIVATE ${CMAKE_CURRENT_SOURCE_DIR})

if(ANDROID)
	target_link_libraries(tsf log m)
	target_link_options(tsf PRIVATE
			"-Wl,-z,max-page-size=16384"
			"-Wl,-z,common-page-size=16384")
else()
	find_package(JNI REQUIRED)
	target_include_directories(tsf PRIVATE ${JNI_INCLUDE_DIRS})
endif()