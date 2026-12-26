#include "motion_simd.hpp"
#include <random>
#include <array>
#include <iostream>
int main(){std::mt19937 r(123);std::array<unsigned char,64>a{};std::array<unsigned char,128>b{};for(int n=0;n<100000;++n){for(auto& x:a)x=r()%256;for(auto& x:b)x=r()%256;if(motionScore(a.data(),b.data(),16,true)!=motionScoreScalar(a.data(),b.data(),16))return 1;}a.fill(255);b.fill(0);if(motionScore(a.data(),b.data(),16,true)!=0)return 2;std::cout<<"PASS 100000 random blocks + constant extreme\n";}
