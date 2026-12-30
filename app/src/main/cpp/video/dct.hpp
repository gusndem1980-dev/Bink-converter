#pragma once
#include <atomic>
#include <array>
#include <cstdlib>
#include <cmath>
#include <cstdint>
#include <algorithm>
#include "quant.hpp"
inline bool dctMode=false;
inline int fastDctOverride=-1; // -1: query env, 0: false, 1: true
inline bool fastDctEnabled(){return fastDctOverride>=0?(fastDctOverride!=0):(std::getenv("BINK_FAST_DCT")!=nullptr);}
inline unsigned maxQuant=0;
inline double maxError=7, maxMse=9;
inline std::atomic<unsigned> quantUsed[16]{};
struct DctLow { int dc; std::array<int,63> ac; unsigned quant=0; };
// Bink scan order and quantizer 0 format constants, reference FFmpeg binkdata.h.
inline constexpr int scanD[64]={0,1,8,9,2,3,10,11,4,5,12,13,6,7,14,15,20,21,28,29,22,23,30,31,16,17,24,25,32,33,40,41,34,35,42,43,48,49,56,57,50,51,58,59,18,19,26,27,36,37,44,45,38,39,46,47,52,53,60,61,54,55,62,63};
inline unsigned dctCost(const DctLow& d);
// Separable forward transform; retain original normalization and scan order.
template<class Sample> inline void fastForward(Sample sample,double* out){
 static const auto a=[](){std::array<std::array<double,8>,8> t{};for(int u=0;u<8;u++)for(int x=0;x<8;x++)t[u][x]=std::cos((2*x+1)*u*3.141592653589793/16)/std::cos(u*3.141592653589793/16);return t;}();
 double rows[8][8]{};for(int y=0;y<8;y++)for(int u=0;u<8;u++)for(int x=0;x<8;x++)rows[y][u]+=sample(y*8+x)*a[u][x];
 for(int k=0;k<64;k++){int u=scanD[k]%8,v=scanD[k]/8;double z=0;for(int y=0;y<8;y++)z+=rows[y][u]*a[v][y];out[k]=z;}
}
using IntraCandidateGate=bool(*)(const std::array<uint8_t,64>&,const DctLow&);
inline bool lowDct(const std::array<uint8_t,64>& p,DctLow& d,IntraCandidateGate exactGate=nullptr){
 static const auto basis=[](){std::array<std::array<double,64>,64> b{};for(int k=0;k<64;k++){int u=scanD[k]%8,v=scanD[k]/8;for(int y=0;y<8;y++)for(int x=0;x<8;x++)b[k][y*8+x]=std::cos((2*x+1)*u*3.141592653589793/16)/std::cos(u*3.141592653589793/16)*std::cos((2*y+1)*v*3.141592653589793/16)/std::cos(v*3.141592653589793/16);}return b;}();
 static const auto norm=[](){std::array<double,64> n{};for(int k=0;k<64;k++)for(double v:basis[k])n[k]+=v*v;return n;}();
 double coeff[64]{};if(fastDctEnabled()){fastForward([&](int i){return p[i];},coeff);for(int k=0;k<64;k++)coeff[k]=coeff[k]/norm[k]*524288;}else{for(int k=0;k<64;k++){double v=0;for(int i=0;i<64;i++)v+=p[i]*basis[k][i];coeff[k]=v/norm[k]*524288;}}
 unsigned best=~0u;
 for(unsigned qi=0;qi<=maxQuant;qi++){
 const auto& qt=quantTable[qi];
 const int q0=int(std::lround(coeff[0]/qt[0]));
 if(q0<0||q0>2047)continue;
 DctLow c{};c.dc=q0;c.quant=qi;
 for(int k=1;k<64;k++)c.ac[k-1]=int(std::lround(coeff[k]/qt[k]));
 unsigned cost=dctCost(c);if(cost>=best)continue;
 if(exactGate){if(!exactGate(p,c))continue;}else{
  double recon[64];
  recon[0]=std::floor(q0*double(qt[0])/2048)/256;
  for(int k=1;k<64;k++)recon[k]=std::floor(c.ac[k-1]*double(qt[k])/2048)/256;
  double err=0;bool ok=true;for(int i=0;i<64;i++){double v=0;for(int k=0;k<64;k++)v+=recon[k]*basis[k][i];if(v<1||v>254||std::abs(v-p[i])>maxError){ok=false;break;}err+=(v-p[i])*(v-p[i]);}if(!ok||err>64*maxMse)continue;
 }
 best=cost;d=c;
 }return best!=~0u;
}
// Encode the hierarchical significance list, expanding groups only when needed.
template<class W> inline void writeLowDct(W& out,const DctLow& d){
 struct Node{int k,mode;};Node nodes[128];int begin=64,end=70;nodes[64]={4,0};nodes[65]={24,0};nodes[66]={44,0};nodes[67]={1,3};nodes[68]={2,3};nodes[69]={3,3};
 unsigned mags[64];unsigned maxMag=0;
 for(int k=1;k<64;++k){unsigned a=unsigned(std::abs(d.ac[k-1]));mags[k]=a;if(a>maxMag)maxMag=a;}
 unsigned top=0;for(unsigned m=maxMag;m;m>>=1)++top;
 out.put(top,4);
 for(int bit=int(top)-1;bit>=0;--bit){unsigned threshold=1u<<bit;auto emit=[&](int k){unsigned a=mags[k];if(bit)out.put(a-threshold,bit);out.put(d.ac[k-1]<0,1);};
 for(int pos=begin;pos<end;){auto [k,m]=nodes[pos];if(!k){++pos;continue;}int span=m==3?1:m==2?4:m==1?16:20;bool active=false;for(int j=k;j<k+span;j++)if(mags[j]>=threshold){active=true;break;}out.put(active,1);if(!active){++pos;continue;}
 if(m==3){emit(k);nodes[pos++]={0,0};}else if(m==1){nodes[pos]={k,2};for(int j=1;j<4;j++)nodes[end++]={k+4*j,2};}else{if(m==0)nodes[pos]={k+4,1};else nodes[pos++]={0,0};for(int j=k;j<k+4;j++){bool defer=mags[j]<threshold;out.put(defer,1);if(defer)nodes[--begin]={j,3};else emit(j);}}}}
 out.put(d.quant,4);
}
struct BitCountD {unsigned n=0;void put(unsigned,unsigned bits){n+=bits;}};
inline unsigned dctCost(const DctLow& d){BitCountD b;writeLowDct(b,d);return b.n+16;}
