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
 // Regression for M2.3.7: a valid center is not enough to skip a much
 // better displaced match. The reference ramp moves by one pixel.
 for(unsigned j=0;j<h;j++)for(unsigned i=0;i<w;i++)ref[j*w+i]=uint8_t(20+i*4);
 for(int j=0;j<8;j++)for(int i=0;i<8;i++)block[j*8+i]=ref[(8+j)*w+9+i];
 auto motion=findTemporalMatch(block,ref,w,h,8,8,35,64*196);
 if(!motion.found||motion.dx!=1)throw std::runtime_error("Moving block must not be replaced by a stale center");
 std::cout<<"Moving-block regression passed\n";
 std::cout<<checks<<" temporal comparisons passed\n";
 // Preview residuals must be independently bounded even at the bitrate floor.
 maxQuant=15; maxError=35; maxMse=196;
 std::array<uint8_t,64> base{},target{},decoded{};
 DctLow d{}; bool ac=false;
 auto bounded=[&](){int sq=0;for(int i=0;i<64;i++){int diff=int(decoded[i])-target[i];if(std::abs(diff)>20)throw std::runtime_error("Preview peak error");sq+=diff*diff;}if(sq>64*64)throw std::runtime_error("Preview squared error");};
 for(int i=0;i<64;i++){base[i]=uint8_t(75+(i*37)%98);target[i]=base[i]+25;}
 if(!previewResidual(target,base,512,d,decoded,ac)||ac)throw std::runtime_error("Expected DC residual");
 bounded();
 for(int i=0;i<64;i++)target[i]=uint8_t(base[i]+int(std::lround(31*std::cos((2*(i%8)+1)*3.141592653589793/16))));
 if(!previewResidual(target,base,512,d,decoded,ac)||!ac)throw std::runtime_error("Expected AC residual");
 bounded();
 if(previewResidual(target,base,50,d,decoded,ac))throw std::runtime_error("Residual too expensive for baseline");
 maxError=0;maxMse=0;maxQuant=0;
 // A changed textured block is never accepted unless it reconstructs exactly.
 if(previewResidual(target,base,512,d,decoded,ac)&&target!=decoded)throw std::runtime_error("Preview ignored lossless bound");
 std::cout<<"Preview DC/AC, peak/MSE and cost gates passed\n";
 // A translated block with a brightness shift requires a corrected motion
 // prediction, not an uncorrected copy of either the old or displaced block.
 maxQuant=15;maxError=35;maxMse=196;
 for(auto &v:ref)v=uint8_t(60+rng()%120);
 for(auto test:std::array<std::array<int,4>,5>{{{8,8,3,-2},{8,8,-3,2},{0,0,4,3},{24,16,-4,-4},{8,8,-1,-1}}}){
  const int x=test[0],y=test[1],dx=test[2],dy=test[3];
  for(int j=0;j<8;j++)for(int i=0;i<8;i++){base[j*8+i]=ref[size_t(y+dy+j)*w+x+dx+i];target[j*8+i]=base[j*8+i]+25;}
  if(findTemporalMatch(target,ref,w,h,x,y,35,64*196).found)throw std::runtime_error("Expected uncorrected motion rejection");
  const auto match=findResidualMotion(target,ref,w,h,x,y);
  if(!match.found||match.dx!=dx||match.dy!=dy)throw std::runtime_error("Corrected motion vector mismatch");
  if(!previewResidual(target,base,512,d,decoded,ac)||ac)throw std::runtime_error("Expected corrected DC motion residual");
  bounded();
 }
 std::fill(ref.begin(),ref.end(),128);target.fill(150);
 if(findResidualMotion(target,ref,w,h,0,0).found)throw std::runtime_error("Constant residual should not need motion search");
 if(findResidualMotion(target,ref,w,h,0,h-4).found)throw std::runtime_error("Motion search should reject a partial block");
 std::cout<<"Corrected motion vectors, edges and reconstruction bounds passed\n";
 // The sampled ranking must be architecture-independent.
 for(unsigned n=0;n<1000;n++){
  for(auto &v:target)v=uint8_t(rng()%256);
  for(auto &v:ref)v=uint8_t(rng()%256);
  const unsigned x=rng()%(w-7),y=rng()%(h-7);
  const uint8_t* r=ref.data()+size_t(y)*w+x;
  if(motionScoreSample(target.data(),r,w,true)!=motionScoreSample(target.data(),r,w,false))throw std::runtime_error("Sampled SIMD motion score mismatch");
 }
 std::cout<<"1000 sampled motion-score comparisons passed\n";
}

