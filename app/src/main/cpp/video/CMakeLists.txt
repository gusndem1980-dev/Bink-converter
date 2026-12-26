cmake_minimum_required(VERSION 3.16)
project(bink_container LANGUAGES CXX)
add_executable(binktool main.cpp)
target_compile_features(binktool PRIVATE cxx_std_17)

enable_testing()
add_executable(test_bits test_bits.cpp)
add_test(NAME bitstream COMMAND test_bits)

find_package(Threads REQUIRED)
target_link_libraries(binktool PRIVATE Threads::Threads)
add_executable(test_motion test_motion.cpp)
target_compile_features(test_motion PRIVATE cxx_std_17)
add_test(NAME motion_score COMMAND test_motion)
