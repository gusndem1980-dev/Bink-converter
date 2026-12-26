#pragma once
#include <cstdint>
#if defined(__SSE2__)
#include <emmintrin.h>
#endif
#if defined(__aarch64__) && defined(__ARM_NEON)
#include <arm_neon.h>
#endif
inline long motionScoreScalar(const unsigned char* a,const unsigned char* b,unsigned stride){
 long sum=0,sq=0;for(unsigned y=0;y<8;++y)for(unsigned x=0;x<8;++x){int e=int(a[y*8+x])-int(b[y*stride+x]);sum+=e;sq+=e*e;}return 64*sq-sum*sum;
}
inline long motionScore(const unsigned char* a,const unsigned char* b,unsigned stride,bool simd){
#if defined(__aarch64__) && defined(__ARM_NEON)
 if(simd){int16x8_t sum=vdupq_n_s16(0);int32x4_t sq=vdupq_n_s32(0);for(unsigned y=0;y<8;++y){int16x8_t d=vreinterpretq_s16_u16(vsubl_u8(vld1_u8(a+y*8),vld1_u8(b+y*stride)));sum=vaddq_s16(sum,d);sq=vmlal_s16(sq,vget_low_s16(d),vget_low_s16(d));sq=vmlal_s16(sq,vget_high_s16(d),vget_high_s16(d));}long s=vaddlvq_s16(sum),q=vaddvq_s32(sq);return 64*q-s*s;}
#elif defined(__SSE2__)
 if(simd){__m128i sum=_mm_setzero_si128(),sq=sum,z=sum;for(unsigned y=0;y<8;++y){auto av=_mm_unpacklo_epi8(_mm_loadl_epi64(reinterpret_cast<const __m128i*>(a+y*8)),z);auto bv=_mm_unpacklo_epi8(_mm_loadl_epi64(reinterpret_cast<const __m128i*>(b+y*stride)),z);auto d=_mm_sub_epi16(av,bv);sum=_mm_add_epi16(sum,d);sq=_mm_add_epi32(sq,_mm_madd_epi16(d,d));}int16_t ss[8];int32_t qq[4];_mm_storeu_si128(reinterpret_cast<__m128i*>(ss),sum);_mm_storeu_si128(reinterpret_cast<__m128i*>(qq),sq);long s=0,q=0;for(auto v:ss)s+=v;for(auto v:qq)q+=v;return 64*q-s*s;}
#else
 (void)simd;
#endif
 return motionScoreScalar(a,b,stride);
}


inline long motionScoreSample(const unsigned char* a,const unsigned char* b,unsigned stride,bool simd){
#if defined(__aarch64__) && defined(__ARM_NEON)
 if(simd){int16x8_t sum=vdupq_n_s16(0);int32x4_t sq=vdupq_n_s32(0);for(unsigned y=0;y<8;y+=2){int16x8_t d=vreinterpretq_s16_u16(vsubl_u8(vld1_u8(a+y*8),vld1_u8(b+y*stride)));sum=vaddq_s16(sum,d);sq=vmlal_s16(sq,vget_low_s16(d),vget_low_s16(d));sq=vmlal_s16(sq,vget_high_s16(d),vget_high_s16(d));}long s=vaddlvq_s16(sum),q=vaddvq_s32(sq);return 4*(32*q-s*s);}
#elif defined(__SSE2__)
 if(simd){__m128i sum=_mm_setzero_si128(),sq=sum,z=sum;for(unsigned y=0;y<8;y+=2){auto av=_mm_unpacklo_epi8(_mm_loadl_epi64(reinterpret_cast<const __m128i*>(a+y*8)),z);auto bv=_mm_unpacklo_epi8(_mm_loadl_epi64(reinterpret_cast<const __m128i*>(b+y*stride)),z);auto d=_mm_sub_epi16(av,bv);sum=_mm_add_epi16(sum,d);sq=_mm_add_epi32(sq,_mm_madd_epi16(d,d));}int16_t ss[8];int32_t qq[4];_mm_storeu_si128(reinterpret_cast<__m128i*>(ss),sum);_mm_storeu_si128(reinterpret_cast<__m128i*>(qq),sq);long s=0,q=0;for(auto v:ss)s+=v;for(auto v:qq)q+=v;return 4*(32*q-s*s);}
#else
 (void)simd;
#endif
 long sum=0,sq=0;for(unsigned y=0;y<8;y+=2)for(unsigned x=0;x<8;++x){int d=int(a[y*8+x])-int(b[y*stride+x]);sum+=d;sq+=d*d;}return 4*(32*sq-sum*sum);
}
