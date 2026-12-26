#include "blocks.hpp"
#include <random>
#include <iostream>
#include <stdexcept>

// Independent exhaustive raster-order implementation used before M2.3.6.
static TemporalMatch referenceMatch(const std::array<uint8_t,64>& block,const Pixels& ref,unsigned w,unsigned h,unsigned x,unsigned y,double maxError,double maxMse){
 TemporalMatch match;double best=1e30;
 for(int dy=-4;dy<=4;++dy)for(int dx=-4;dx<=4;++dx){
  int sx=int(x)+dx,sy=int(y)+dy;if(sx<0||sy<0||sx+8>int(w)||sy+8>int(h))continue;
  double err=0;bool ok=true;
  for(int j=0;j<8&&ok;++j)for(int i=0;i<8;++i){
   int d=int(block[j*8+i])-int(ref[size_t(sy+j)*w+sx+i]);
   if(std::abs(d)>maxError){ok=false;break;}
   err+=d*d;if(err+((dx||dy)?32:0)>=best||err>64*maxMse){ok=false;break;}
  }
  if(ok&&err<=64*maxMse){double score=err+((dx||dy)?32:0);if(score<best){best=score;match={dx,dy,true};}}
 }
 return match;
}
int main(){
 std::mt19937 rng(236);
 constexpr unsigned w=32,h=24;
 Pixels ref(w*h);
 unsigned checks=0;
 auto check=[&](const std::array<uint8_t,64>& block,unsigned x,unsigned y,double e,double mse){
  auto a=referenceMatch(block,ref,w,h,x,y,e,mse);
  auto b=findTemporalMatch(block,ref,w,h,x,y,int(e),int(64*mse));
  if(a.found!=b.found||(a.found&&(a.dx!=b.dx||a.dy!=b.dy)))throw std::runtime_error("Temporal match differs");
  ++checks;
 };
 // Random, flat, gradients, and shifted near-matches. Exercise corners and fractional
 // thresholds from interpolated quality settings as well as score ties.
 for(unsigned t=0;t<2000;++t){
  for(unsigned j=0;j<h;++j)for(unsigned i=0;i<w;++i){
   unsigned v=t%4==0?128:t%4==1?(i+j)*3:t%4==2?100+rng()%12:rng()%256;
   ref[j*w+i]=uint8_t(v);
  }
  unsigned x=(rng()%4)*8,y=(rng()%3)*8;
  int sx=std::clamp(int(x)+int(rng()%9)-4,0,int(w)-8),sy=std::clamp(int(y)+int(rng()%9)-4,0,int(h)-8);
  std::array<uint8_t,64> block{};
  for(int j=0;j<8;++j)for(int i=0;i<8;++i){int p=ref[(sy+j)*w+sx+i];int noise=int(rng()%11)-5;block[j*8+i]=uint8_t(std::clamp(p+noise,0,255));}
  for(auto pair:std::array<std::array<double,2>,5>{{{0,0},{7,9},{12.3,25.5},{20,64},{35,196}}})check(block,x,y,pair[0],pair[1]);
 }
 // Exact displaced match tied against center score 32: previous raster order wins.
 std::fill(ref.begin(),ref.end(),128);
 std::array<uint8_t,64> block{};block.fill(128);
 for(int i=0;i<8;++i)ref[(8+i)*w+15]=130;
 check(block,8,8,7,9);
 // Rate-only paths must never spill into the ordinary quality presets.
 ratePressure=0;
 uint8_t color=0;
 block.fill(128);
 if(pressureFill(block,color))throw std::runtime_error("Pressure fill active in normal mode");
 DctLow candidate{};
 if(pressureDct(block,candidate))throw std::runtime_error("Pressure DCT active in normal mode");
 ratePressure=80;
 for(int i=0;i<64;++i)block[i]=i%2?120:136;
 if(!pressureFill(block,color)||color!=128)throw std::runtime_error("Expected bounded near-flat fill");
 for(int i=0;i<64;++i)block[i]=i%2?0:255;
 if(pressureFill(block,color))throw std::runtime_error("High contrast must not be filled");
 for(int j=0;j<8;j++)for(int i=0;i<8;i++)block[j*8+i]=uint8_t(32+24*i+2*j);
 if(!pressureDct(block,candidate))throw std::runtime_error("Expected compressed gradient");
 auto wide=reconstructAs<int>(candidate);auto pixels=reconstruct(candidate);
 int sq=0;
 for(int i=0;i<64;++i){
  int delta=wide[i]-int(block[i]);
  if(wide[i]<0||wide[i]>255||pixels[i]!=wide[i]||std::abs(delta)>35+ratePressure/2)throw std::runtime_error("Pressure DCT pixel bound");
  sq+=delta*delta;
 }
 if(sq>64*(196+ratePressure*7))throw std::runtime_error("Pressure DCT MSE bound");
 // A shifted exact match is preferred normally; the pressure path can
 // choose a valid co-located match to save vector bits without exceeding
 // the existing temporal error budget.
 for(unsigned j=0;j<h;j++)for(unsigned i=0;i<w;i++)ref[j*w+i]=uint8_t(20+i*4);
 for(int j=0;j<8;j++)for(int i=0;i<8;i++)block[j*8+i]=ref[(8+j)*w+9+i];
 auto normal=findTemporalMatch(block,ref,w,h,8,8,35,64*196);
 auto pressure=findTemporalMatch(block,ref,w,h,8,8,35,64*196,ratePressure);
 if(!normal.found||normal.dx!=1||!pressure.found||pressure.dx!=0||pressure.dy!=0)throw std::runtime_error("Rate-aware center preference");
 block.fill(255);if(findTemporalMatch(block,ref,w,h,8,8,35,64*196,ratePressure).found)throw std::runtime_error("Pressure bypassed temporal error gate");
 ratePressure=0;
 std::cout<<"Rate pressure bounds passed\n";
 std::cout<<checks<<" temporal comparisons passed\n";
}
