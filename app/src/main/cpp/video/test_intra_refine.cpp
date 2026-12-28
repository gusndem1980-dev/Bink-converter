#include "intra_refine.hpp"
#include <cassert>
#include <iostream>
#include <random>

int main(){
 std::mt19937 rng(242);
 unsigned accepted=0,pruned=0;
 for(unsigned preset=0;preset<3;++preset){
  maxQuant=preset==0?15:preset==1?11:0;
  maxError=preset==0?35:preset==1?20:7;
  maxMse=preset==0?196:preset==1?64:9;
  for(unsigned t=0;t<450;++t){
   std::array<uint8_t,64> src{};
   for(unsigned i=0;i<64;++i){
    int x=i%8,y=i/8;
    int value=t%5==0?128+3*x+2*y+int(rng()%9)-4:t%5==1?(x<4?55:190)+int(rng()%11)-5:t%5==2?int(rng()%256):t%5==3?int(rng()%10):245+int(rng()%11);
    src[i]=uint8_t(value);
   }
   DctLow before{};if(!lowDct(src,before,exactIntraCandidate))continue;
   ++accepted;assert(exactIntraCandidate(src,before));
   std::array<int,64> original{},pixels{};
   auto base=intraError(before,src,&original);
   assert(intraWithin(base,maxError,maxMse));
   auto after=before;auto change=refineIntra(src,after);
   unsigned removed=0;
   for(unsigned j=0;j<63;++j){if(after.ac[j]!=before.ac[j]){assert(before.ac[j]!=0&&after.ac[j]==0);++removed;}}
   assert(after.dc==before.dc&&after.quant==before.quant&&removed==change.removed);
   assert(dctCost(before)-dctCost(after)==change.saved);
   if(removed){
    ++pruned;assert(removed<=32&&change.saved>=3);
    auto e=intraError(after,src,&pixels);assert(intraWithin(e,maxError,maxMse));
    const double dp=std::min(8.0,maxError*0.4),dm=std::min(16.0,maxMse*0.25);
    int64_t sq=0;
    for(unsigned i=0;i<64;++i){int d=pixels[i]-original[i];assert(std::abs(d)<=dp);sq+=d*d;}
    assert(sq<=64*dm&&e.sq<=64*std::min(maxMse,base.sq/64.0+dm));
   }else assert(!change.saved);
  }
 }
 assert(accepted>100&&pruned>20);
 std::array<uint8_t,64> black{};DctLow invalid{};invalid.dc=2047;invalid.ac[0]=1;
 assert(!intraWithin(intraError(invalid,black),maxError,maxMse));auto after=invalid;
 auto c=refineIntra(black,after);assert(!c.removed&&!c.saved&&after.ac==invalid.ac&&after.dc==invalid.dc);
 std::cout<<"PASS: "<<accepted<<" valid exact candidates, "<<pruned<<" bounded AC refinements\n";
}
