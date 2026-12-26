#include "audio_transform.hpp"
#include <iostream>
#include <random>
int main(){std::mt19937 g(42);for(unsigned n:{512u,1024u,2048u}){audio::Transform t(n);std::vector<double>x(n);for(auto&v:x)v=double(g()%65536)/32768-1;auto y=t.forward(x);double err=0;for(unsigned k=0;k<n;k++){double r=0;for(unsigned j=0;j<n;j++)r+=x[j]*std::sqrt((k?2.:1.)/n)*std::cos(std::acos(-1.)*(j+.5)*k/n);err=std::max(err,std::abs(r-y[k]));}std::cout<<n<<" max error "<<err<<'\n';if(err>1e-9)return 1;}}
