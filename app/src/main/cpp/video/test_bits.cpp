#include "bitstream.hpp"
#include <cassert>
#include <random>
#include <iostream>
int main(){BitWriter w;w.put(5,3);w.put(19,5);assert(w.bytes()[0]==0x9d);w.align32();assert(w.bytes().size()==4);BitReader r(w.bytes());assert(r.get(3)==5&&r.get(5)==19&&r.get(24)==0);std::mt19937 gen(123);BitWriter x;std::vector<std::pair<uint32_t,unsigned>> fields;for(int i=0;i<10000;++i){unsigned n=gen()%33;uint32_t v=gen();if(n<32)v&=(uint32_t(1)<<n)-1;fields.emplace_back(v,n);x.put(v,n);}BitReader y(x.bytes());for(auto f:fields)assert(y.get(f.second)==f.first);bool caught=false;try{w.put(8,3);}catch(const std::invalid_argument&){caught=true;}assert(caught);caught=false;try{r.get(1);}catch(const std::out_of_range&){caught=true;}assert(caught);std::cout<<"PASS: known byte, alignment, 10000 fields, overflow and EOF\n";}
