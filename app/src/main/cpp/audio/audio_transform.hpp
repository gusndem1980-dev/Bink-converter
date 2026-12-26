#pragma once
#include <vector>
#include <complex>
#include <cmath>
#include <cstdint>
#include <stdexcept>
#include <algorithm>
namespace audio {
// Reference orthonormal DCT-II / DCT-III, not yet Bink wire normalization.
inline unsigned block_size(unsigned rate){if(rate<8000||rate>48000)throw std::invalid_argument("rate");return rate<22050?512:rate<44100?1024:2048;}
class Transform {
 unsigned n;
public:
 explicit Transform(unsigned size):n(size){if(n!=512&&n!=1024&&n!=2048)throw std::invalid_argument("block size");}
 std::vector<double> forward(const std::vector<double>& x)const{
 if(x.size()!=n)throw std::invalid_argument("input size");
 using C=std::complex<double>; std::vector<C> a(n); const double pi=std::acos(-1.0);
 for(unsigned j=0;j<n/2;j++){a[j]=x[2*j];a[n-1-j]=x[2*j+1];}
 for(unsigned i=1,j=0;i<n;i++){unsigned bit=n>>1;for(;j&bit;bit>>=1)j^=bit;j^=bit;if(i<j)std::swap(a[i],a[j]);}
 for(unsigned len=2;len<=n;len*=2){C w0=std::polar(1.0,-2*pi/len);for(unsigned i=0;i<n;i+=len){C w=1;for(unsigned j=0;j<len/2;j++){C u=a[i+j],v=a[i+j+len/2]*w;a[i+j]=u+v;a[i+j+len/2]=u-v;w*=w0;}}}
 std::vector<double> y(n);for(unsigned k=0;k<n;k++)y[k]=std::real(a[k]*std::polar(1.0,-pi*k/(2*n)))*std::sqrt((k?2.0:1.0)/n);return y;
 }
 std::vector<double> inverse(const std::vector<double>& x)const{if(x.size()!=n)throw std::invalid_argument("input size");std::vector<double> y(n);for(unsigned k=0;k<n;++k)for(unsigned j=0;j<n;++j)y[j]+=std::sqrt((k?2.0:1.0)/n)*std::cos(std::acos(-1.0)*(j+0.5)*k/n)*x[k];return y;}
};
// Deinterleave, pad tail; caller retains original sample count.
inline std::vector<double> pcm_block(const std::vector<int16_t>& pcm,unsigned channels,unsigned channel,size_t start,unsigned n){if((channels!=1&&channels!=2)||channel>=channels||pcm.size()%channels)throw std::invalid_argument("PCM layout");std::vector<double> x(n);size_t frames=pcm.size()/channels;for(unsigned j=0;j<n&&start<frames&&j<frames-start;++j)x[j]=pcm[(start+j)*channels+channel]/32768.0;return x;}
// Reference linear crossfade, overlap length N/16; not decoder-exact integer rounding.
inline std::vector<double> overlap(const std::vector<double>& previous,const std::vector<double>& next){if(previous.size()!=next.size()||next.empty()||next.size()%16)throw std::invalid_argument("overlap size");size_t m=next.size()/16;auto out=next;for(size_t i=0;i<m;++i){double t=double(i)/m;out[i]=(1-t)*previous[previous.size()-m+i]+t*next[i];}out.resize(next.size()-m);return out;}
}
