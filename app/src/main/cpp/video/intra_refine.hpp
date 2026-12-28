#pragma once
#include "reconstruct.hpp"
#include <algorithm>
#include <array>
#include <cmath>
#include <cstdint>

// Optional refinement of an already-selected INTRA-only block. Keep DC and
// quantizer unchanged. Never accept a candidate based on a floating IDCT.
inline bool intraRefineMode=false; // combined exact candidate gate + AC pruning
inline bool intraExactOnlyMode=false; // same gate, no coefficient pruning
struct IntraRefinement {unsigned removed=0,saved=0;};
struct IntraError {int peak=0;int64_t sq=0;bool range=true;};
inline IntraError intraError(const DctLow& d,const std::array<uint8_t,64>& src,std::array<int,64>* pixels=nullptr){
 IntraError e;
 reconstructIntra(d,[&](int i,int v){
  if(pixels)(*pixels)[i]=v;
  if(v<0||v>255)e.range=false;
  const int delta=v-int(src[i]);e.peak=std::max(e.peak,std::abs(delta));e.sq+=int64_t(delta)*delta;
 });
 return e;
}
inline bool exactIntraCandidate(const std::array<uint8_t,64>& src,const DctLow& d){
 bool ok=true;int64_t sq=0;reconstructIntra(d,[&](int i,int v){const int delta=v-int(src[i]);if(v<1||v>254||std::abs(delta)>maxError)ok=false;sq+=int64_t(delta)*delta;});
 return ok&&sq<=64*maxMse;
}
inline bool intraWithin(const IntraError& e,double peak,double mse){return e.range&&e.peak<=peak&&e.sq<=64*mse;}
// Rank low-energy coefficients by the dequantized amplitude and the norm of
// the normalized DCT basis. This is only a search heuristic; exact integer
// reconstruction, coefficient syntax cost, and strict limits decide acceptance.
inline const std::array<unsigned,64>& intraRankWeights(){
 static const auto weights=[](){
  std::array<unsigned,64> r{};
  for(unsigned i=0;i<64;++i){
   const int u=scanD[i]%8,v=scanD[i]/8;
   const double fu=(u?std::sqrt(0.5)/std::cos(u*3.141592653589793/16):1);
   const double fv=(v?std::sqrt(0.5)/std::cos(v*3.141592653589793/16):1);
   r[i]=unsigned(std::lround(256*fu*fv));
  }
  return r;
 }();
 return weights;
}
inline IntraRefinement refineIntra(const std::array<uint8_t,64>& src,DctLow& chosen){
 // Relative caps are deliberately tighter than the existing preset. If the
 // legacy candidate fails the exact gate (e.g. wrapped pixel), don't modify it.
 std::array<int,64> original{};
 const auto baseError=intraError(chosen,src,&original);
 if(!intraWithin(baseError,maxError,maxMse))return {};
 const double deltaPeak=std::min(8.0,maxError*0.4);
 const double deltaMse=std::min(16.0,maxMse*0.25);
 const double sourceMse=std::min(maxMse,baseError.sq/64.0+deltaMse);
 if(deltaPeak<1||deltaMse<=0)return {};
 struct Ranked{uint64_t energy;unsigned i;};
 std::array<Ranked,63> rank{};unsigned n=0;
 const auto& weights=intraRankWeights();
 for(unsigned i=0;i<63;++i)if(chosen.ac[i]){
  const uint64_t mag=uint64_t(std::abs(chosen.ac[i]))*uint64_t(quantTable[chosen.quant][i+1]);
  rank[n++]={mag*weights[i+1],i};
 }
 if(!n)return {};
 std::sort(rank.begin(),rank.begin()+n,[](const Ranked& a,const Ranked& b){
  return a.energy!=b.energy?a.energy<b.energy:a.i>b.i;
 });
 // At most six deterministic, nested prefixes. Try each even if an earlier
 // trial failed: exact integer error is not guaranteed monotonic.
 const unsigned originalCost=dctCost(chosen);
 unsigned bestCost=originalCost,bestRemoved=0,done=0;
 DctLow trial=chosen,best=chosen;
 for(unsigned count:{1u,2u,4u,8u,16u,32u}){
  const unsigned limit=std::min(n,count);if(limit==done)break;
  for(;done<limit;++done)trial.ac[rank[done].i]=0;
  const unsigned cost=dctCost(trial);
  if(cost>=bestCost||originalCost-cost<3)continue;
  bool ok=true;int64_t sq=0,diffSq=0;
  reconstructIntra(trial,[&](int i,int v){
   if(v<0||v>255||std::abs(v-int(src[i]))>maxError||std::abs(v-original[i])>deltaPeak)ok=false;
   const int e=v-int(src[i]),d=v-original[i];sq+=int64_t(e)*e;diffSq+=int64_t(d)*d;
  });
  if(ok&&sq<=64*sourceMse&&diffSq<=64*deltaMse){
   best=trial;bestCost=cost;bestRemoved=limit;
  }
 }
 if(!bestRemoved)return {};
 chosen=best;return {bestRemoved,originalCost-bestCost};
}
