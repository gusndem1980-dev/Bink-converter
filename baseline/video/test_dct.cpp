#include "bitstream.hpp"
#include "dct.hpp"
#include <iostream>
int main(){for(int k=0;k<63;k++){DctLow d{};d.ac[k]=(k%2?-1:1)*17;BitWriter w;writeLowDct(w,d);if(w.bytes().empty())return 1;}std::cout<<"63 coefficient writer smoke tests passed\n";}
