#pragma once
#include "dct.hpp"
// Integer butterfly adapted from FFmpeg binkdsp.c, Copyright (c) 2009
// Konstantin Shishkov, LGPL-2.1-or-later. See LICENSE.LGPL-2.1.
inline int floorShift(int64_t x,int n){return int(x>=0?(x>>n):-((-x+(1LL<<n)-1)>>n));}
inline int bmul(int a,int b){uint32_t u=uint32_t(a)*uint32_t(b);return floorShift(u<=0x7fffffff?int64_t(u):int64_t(u)-4294967296LL,11);}
inline std::array<int,8> butterfly(const std::array<int,8>& s){
 int a=s[0]+s[4],b=s[0]-s[4],c=s[2]+s[6],d=bmul(2896,s[2]-s[6]);
 int e=s[5]+s[3],f=s[5]-s[3],g=s[1]+s[7],h=s[1]-s[7];
 int j=e+g,k=bmul(3784,f+h),l=bmul(-5352,f)-j+k,m=bmul(2896,g-e)-l,n=bmul(2217,h)+m-k;
 return {a+c+j,b+d-c+l,b-d+c+m,a-c-n,a-c+n,b-d+c-m,b+d-c-l,a+c-j};
}
template<class Sink> inline void reconstructIntra(const DctLow& d,Sink sink){
 std::array<int,64> c{},t{};
 const auto& qt=quantTable[d.quant];
 if(d.dc)c[scanD[0]]=floorShift(int64_t(d.dc)*qt[0],11);
 for(int k=1;k<64;k++)if(d.ac[k-1])c[scanD[k]]=floorShift(int64_t(d.ac[k-1])*qt[k],11);
 for(int x=0;x<8;x++){std::array<int,8> s{};for(int y=0;y<8;y++)s[y]=c[y*8+x];auto r=butterfly(s);for(int y=0;y<8;y++)t[y*8+x]=r[y];}
 for(int y=0;y<8;y++){std::array<int,8> s{};for(int x=0;x<8;x++)s[x]=t[y*8+x];auto r=butterfly(s);for(int x=0;x<8;x++)sink(y*8+x,floorShift(r[x]+127,8));}
}
inline std::array<uint8_t,64> reconstruct(const DctLow& d){
 std::array<uint8_t,64> p{};reconstructIntra(d,[&](int i,int v){p[i]=uint8_t(v);});return p;
}
