#pragma once
#include <future>
#include <atomic>
#include "bitstream.hpp"
#include "profile.hpp"
#include "bundle.hpp"
#include "intra_refine.hpp"
#include <algorithm>
#include <array>
#include <cstring>
#include "inter.hpp"
#include "motion_simd.hpp"
inline bool qualityMode=true;
inline bool compactBundles=false;
inline bool temporalMode=false;
inline std::atomic<uint64_t> temporalBlocks=0;
using Pixels=std::vector<uint8_t>;
// Pixel residuals and squared-error sums are integers. Searching the center
// first tightens the bound early, while the original raster order breaks ties.
struct TemporalMatch { int dx=0,dy=0; bool found=false; };
inline TemporalMatch findTemporalMatch(const std::array<uint8_t,64>& block,const Pixels& reference,unsigned w,unsigned h,unsigned x,unsigned y,int maxDiff,int maxSq){
 constexpr int noScore=1<<30;
 int best=noScore,bestRank=81;
 TemporalMatch match;
 auto evaluate=[&](int dx,int dy){
  const int sx=int(x)+dx,sy=int(y)+dy;
  if(sx<0||sy<0||sx+8>int(w)||sy+8>int(h))return;
  const int rank=(dy+4)*9+dx+4,penalty=(dx||dy)?32:0;
  const int limit=std::min(maxSq,best-penalty-(rank<bestRank?0:1));
  if(limit<0)return;
  const uint8_t* ref=reference.data()+size_t(sy)*w+sx;
  int err=0;
  for(int j=0;j<8;++j){
   for(int i=0;i<8;++i){
    int delta=int(block[j*8+i])-int(ref[i]);
    if(std::abs(delta)>maxDiff)return;
    err+=delta*delta;
    if(err>limit)return;
   }
   if(j<7)ref+=w;
  }
  best=err+penalty;bestRank=rank;match={dx,dy,true};
 };
 evaluate(0,0);
 // No displaced candidate can beat a center match with score below 32.
 if(best<32)return match;
 for(int dy=-4;dy<=4;++dy)for(int dx=-4;dx<=4;++dx){
  if(!dx&&!dy)continue;
  evaluate(dx,dy);
  // All displaced candidates cost at least 32. Raster order preserves ties.
  if(best==32&&bestRank<40)return match;
 }
 return match;
}
// Rank corrected motion candidates by residual variance, not by uncorrected
// pixel error. A DC offset may be cheap to transmit; a stale match is not.
// The final transform candidate still has to pass the same reconstruction
// bounds and cost gate as the co-located Inter DCT preview.
inline TemporalMatch findResidualMotion(const std::array<uint8_t,64>& block,const Pixels& reference,unsigned w,unsigned h,unsigned x,unsigned y){
 if(x+8>w||y+8>h)return {};
 const long center=motionScore(block.data(),reference.data()+size_t(y)*w+x,w,true);
 // A nearly constant residual needs no displaced search.
 if(center<=4096)return {};
 // Screen every legal vector using four rows, then compare the three
 // strongest candidates using the complete block. No sampled candidate
 // is ever emitted without the full residual reconstruction checks.
 struct Ranked{long score;int dx,dy;};
 std::array<Ranked,3> shortlist{{{1L<<30,0,0},{1L<<30,0,0},{1L<<30,0,0}}};
 for(int dy=-4;dy<=4;++dy)for(int dx=-4;dx<=4;++dx){
  if(!dx&&!dy)continue;
  int sx=int(x)+dx,sy=int(y)+dy;
  if(sx<0||sy<0||sx+8>int(w)||sy+8>int(h))continue;
  const long score=motionScoreSample(block.data(),reference.data()+size_t(sy)*w+sx,w,true)
    +256*(std::abs(dx)+std::abs(dy));
  for(unsigned i=0;i<shortlist.size();i++)if(score<shortlist[i].score){
   for(unsigned j=shortlist.size()-1;j>i;j--)shortlist[j]=shortlist[j-1];
   shortlist[i]={score,dx,dy};break;
  }
 }
 TemporalMatch best;long bestScore=center;
 for(auto candidate:shortlist){
  if(candidate.score==(1L<<30))continue;
  int dx=candidate.dx,dy=candidate.dy;
  long score=motionScore(block.data(),reference.data()+size_t(int(y)+dy)*w+int(x)+dx,w,true)
    +256*(std::abs(dx)+std::abs(dy));
  if(score<bestScore){bestScore=score;best={dx,dy,true};}
 }
 // Transform only a materially better candidate, not minor noise fluctuations.
 if(int64_t(bestScore)*10>=int64_t(center)*9)return {};
 return best;
}
inline unsigned countbits(unsigned n){unsigned b=0;while(n){++b;n>>=1;}return b;}
inline void plane(BitWriter& out,const Pixels& p,unsigned w,unsigned h,const Pixels* prev=nullptr,Pixels* recon=nullptr,PlaneProfile* profile=nullptr){
 const auto started=profile?ProfileClock::now():ProfileClock::time_point{};
 const size_t startBits=profile?out.size_bits():0;
 size_t mark=startBits;
 auto record=[&](ProfileBits type){if(profile){const auto end=out.size_bits();profile->bits[type]+=end-mark;mark=end;}};
 if(!w||!h||w%8||p.size()!=size_t(w)*h)throw std::invalid_argument("plane dimensions");
 if(recon)*recon=p;
 unsigned bw=w/8, n=countbits(bw+511), c=countbits(bw*64+511);
 const int maxDiff=int(maxError),maxSq=int(64*maxMse);
 const bool envInterAC=std::getenv("BINK_INTER_AC")!=nullptr;
 const int envInterRadius=std::getenv("BINK_INTER_MOTION")?4:0;
 const bool envFastMotion=std::getenv("BINK_FAST_MOTION")!=nullptr;
 const bool envSimd=std::getenv("BINK_NEON")!=nullptr || std::getenv("BINK_SIMD")!=nullptr;
 // Bundle headers are emitted after block collection; block selection is unchanged.
 std::vector<Pixels> rowTypes,rowColors,rowPatterns,rowX,rowY,rowRuns,rowFlags;
 std::vector<std::vector<DctLow>> rowDct,rowInter;
 for(unsigned y=0;y<h;y+=8){
  std::vector<DctLow> dc,inter;
  Pixels types,colors,patterns,mx,my,runs,flags;
  for(unsigned x=0;x<w;x+=8){std::array<uint8_t,64> block{};for(unsigned j=0;j<8;j++)std::memcpy(block.data()+j*8,p.data()+size_t(std::min(y+j,h-1))*w+x,8);
   // Lossy temporal prediction against reconstructed reference, bounded by preset.
   const bool checkedTemporal=temporalMode && dctMode && prev && recon && y+8<=h;
   if(checkedTemporal){
    // Exact co-located match has score zero; no other candidate can beat it.
    bool exact=true;for(unsigned j=0;j<8&&exact;++j)exact=std::memcmp(block.data()+j*8,prev->data()+size_t(y+j)*w+x,8)==0;
    if(exact){types.push_back(0);++temporalBlocks;continue;}
    const auto match=findTemporalMatch(block,*prev,w,h,x,y,maxDiff,maxSq);
    if(match.found){const int bestX=match.dx,bestY=match.dy;types.push_back((bestX||bestY)?2:0);if(bestX||bestY){mx.push_back(uint8_t(int8_t(bestX)));my.push_back(uint8_t(int8_t(bestY)));}for(int j=0;j<8;++j)std::memcpy(recon->data()+size_t(y+j)*w+x,prev->data()+size_t(int(y)+bestY+j)*w+int(x)+bestX,8);++temporalBlocks;continue;}
   }
   if(interMode && !interPreviewMode && temporalMode && dctMode && prev && recon && y+8<=h){
    std::array<uint8_t,64> ref{},r{};for(unsigned j=0;j<8;j++)std::memcpy(ref.data()+j*8,prev->data()+size_t(y+j)*w+x,8);
    DctLow d{};if(interDC(block,ref,d,r)){if(std::any_of(d.ac.begin(),d.ac.end(),[](int v){return v!=0;}))++interACBlocks;types.push_back(7);inter.push_back(d);mx.push_back(0);my.push_back(0);for(unsigned j=0;j<8;j++)std::memcpy(recon->data()+size_t(y+j)*w+x,r.data()+j*8,8);++interBlocks;continue;}
   }
   // A rejected exhaustive temporal search also rules out exact matches.
   bool same=prev!=nullptr && !checkedTemporal; if(same)for(unsigned j=0;j<8&&same;j++)same=std::memcmp(block.data()+j*8,prev->data()+size_t(std::min(y+j,h-1))*w+x,8)==0; if(same){types.push_back(0);continue;}
   bool flat=std::all_of(block.begin(),block.end(),[&](uint8_t v){return v==block[0];});if(flat){types.push_back(6);colors.push_back(block[0]);}else{
    auto other=*std::find_if(block.begin(),block.end(),[&](uint8_t v){return v!=block[0];});
    bool two=std::all_of(block.begin(),block.end(),[&](uint8_t v){return v==block[0]||v==other;});
     bool found=false;
     if(prev && !checkedTemporal && y+8<=h && (qualityMode || !two)){
      int radius=qualityMode?4:2;
      for(int dy=-radius;dy<=radius&&!found;++dy)for(int dx=-radius;dx<=radius&&!found;++dx){
       int sx=int(x)+dx,sy=int(y)+dy;
       if((!dx&&!dy)||sx<0||sy<0||sx+8>int(w)||sy+8>int(h))continue;
       bool match=true;for(int j=0;j<8&&match;++j)match=std::memcmp(block.data()+j*8,prev->data()+size_t(sy+j)*w+sx,8)==0;
       if(match){types.push_back(2);mx.push_back(uint8_t(int8_t(dx)));my.push_back(uint8_t(int8_t(dy)));found=true;}
      }
     }
     if(!found){if(two){types.push_back(8);colors.push_back(block[0]);colors.push_back(other);for(unsigned j=0;j<8;j++){unsigned mask=0;for(unsigned i=0;i<8;i++)if(block[j*8+i]==other)mask|=1u<<i;patterns.push_back(mask);}}else{
      // Scan 0: alternating vertical columns. Dynamic programming chooses literal or repeated spans.
      std::array<uint8_t,64> scan{};for(unsigned i=0;i<64;++i){unsigned x0=i/8,j=i%8;scan[i]=block[(x0%2?7-j:j)*8+x0];}
      std::array<unsigned,65> cost{},len{};std::array<bool,65> repeat{};cost[64]=0;cost[63]=8;
      for(int i=62;i>=0;--i){cost[i]=10000;bool eq=true;for(unsigned k=1;k<=16&&i+k<=64;++k){eq=eq&&scan[i+k-1]==scan[i];unsigned v=5+8*(eq?1:k)+cost[i+k];if(v<cost[i]){cost[i]=v;len[i]=k;repeat[i]=eq;}}}
      // Compare AC against actual available intra/run/raw alternatives.
      DctLow candidate{}; const bool intraOK=dctMode && lowDct(block,candidate,(intraRefineMode||intraExactOnlyMode)?exactIntraCandidate:nullptr);
      if(interPreviewMode && checkedTemporal){
       std::array<uint8_t,64> ref{},r{};DctLow d{};
       for(unsigned j=0;j<8;j++)std::memcpy(ref.data()+j*8,prev->data()+size_t(y+j)*w+x,8);
       unsigned limit=std::min(512u,cost[0]+4);if(intraOK)limit=std::min(limit,dctCost(candidate));
       bool hasAC=false;
       bool selected=previewResidual(block,ref,limit,d,r,hasAC);
       int bx=0,by=0;
       if(interMotionPreviewMode && limit>120 && (!selected||dctCost(d)>48)){
        const auto motion=findResidualMotion(block,*prev,w,h,x,y);
        if(motion.found){
         for(unsigned j=0;j<8;j++)std::memcpy(ref.data()+j*8,prev->data()+size_t(int(y)+motion.dy+j)*w+int(x)+motion.dx,8);
         DctLow md{};std::array<uint8_t,64> mr{};bool mac=false;
         // Keep the co-located candidate unless displaced residual saves at
         // least eight additional estimated bits, and passes exact checks.
         // Require an 80-bit total margin over intra/run/raw for motion to
         // account for vector bundles and changing future references.
         const unsigned motionLimit=selected?std::min(limit-40,dctCost(d)+32):limit-40;
         if(previewResidual(block,ref,motionLimit,md,mr,mac)){
          d=md;r=mr;hasAC=mac;selected=true;bx=motion.dx;by=motion.dy;
         }
        }
       }
       if(selected){
        types.push_back(7);inter.push_back(d);mx.push_back(uint8_t(int8_t(bx)));my.push_back(uint8_t(int8_t(by)));
        for(unsigned j=0;j<8;j++)std::memcpy(recon->data()+size_t(y+j)*w+x,r.data()+j*8,8);
        ++interBlocks;if(hasAC)++interACBlocks;if(bx||by)++interMotionBlocks;++interQuantUsed[d.quant];continue;
       }
      }
      if(interMode && !interPreviewMode && temporalMode && dctMode && prev && recon && y+8<=h && envInterAC){
       std::array<uint8_t,64> ref{},r{},bestR{};
       DctLow d{},bestD{};unsigned limit=std::min(512u,cost[0]+4);if(intraOK)limit=std::min(limit,dctCost(candidate));
       int bx=0,by=0;bool selected=false;
       int radius=envInterRadius;
       int sxBest=0,syBest=0;long bestSad=1000000000;
       const bool fastMotion=envFastMotion;
       bool visited[9][9]{};
       const bool simd=envSimd;
       auto evaluate=[&](int dx,int dy){
        if(std::abs(dx)>radius||std::abs(dy)>radius||visited[dy+4][dx+4])return;
        visited[dy+4][dx+4]=true;
        int sx=int(x)+dx,sy=int(y)+dy;if(sx<0||sy<0||sx+8>int(w)||sy+8>int(h))return;
        long score=motionScore(block.data(),prev->data()+size_t(sy)*w+sx,w,simd)+((dx||dy)?64:0);if(score<bestSad){bestSad=score;sxBest=dx;syBest=dy;}
       };
       if(!fastMotion){for(int dy=-radius;dy<=radius;dy++)for(int dx=-radius;dx<=radius;dx++)evaluate(dx,dy);}
       else {evaluate(0,0);for(int step=radius;step>=1;step/=2){for(int iteration=0;iteration<9;++iteration){int cx=sxBest,cy=syBest;evaluate(cx-step,cy);evaluate(cx+step,cy);evaluate(cx,cy-step);evaluate(cx,cy+step);if(cx==sxBest&&cy==syBest)break;}}int cx=sxBest,cy=syBest;for(int dy=-1;dy<=1;++dy)for(int dx=-1;dx<=1;++dx)evaluate(cx+dx,cy+dy);}
       for(int trial=0;trial<2;trial++){int dx=trial?sxBest:0,dy=trial?syBest:0;if(trial&&(!dx&&!dy))continue;
        for(int j=0;j<8;j++)std::memcpy(ref.data()+j*8,prev->data()+size_t(int(y)+dy+j)*w+int(x)+dx,8);
        if(interAC(block,ref,d,r)&&dctCost(d)+40<limit){limit=dctCost(d)+40;bestD=d;bestR=r;bx=dx;by=dy;selected=true;}
       }
       if(selected){types.push_back(7);inter.push_back(bestD);mx.push_back(uint8_t(int8_t(bx)));my.push_back(uint8_t(int8_t(by)));for(unsigned j=0;j<8;j++)std::memcpy(recon->data()+size_t(y+j)*w+x,bestR.data()+j*8,8);++interBlocks;++interACBlocks;++interQuantUsed[bestD.quant];continue;}
      }
      if(intraOK && cost[0]+4>dctCost(candidate) && dctCost(candidate)<512){
       if(intraRefineMode){const auto change=refineIntra(block,candidate);if(profile&&change.removed){++profile->intraPrunedBlocks;profile->intraRemovedAC+=change.removed;profile->intraSavedBitCount+=change.saved;}}
       types.push_back(5);dc.push_back(candidate);++quantUsed[candidate.quant];if(recon){auto r=reconstruct(candidate);for(unsigned j=0;j<8&&y+j<h;j++)std::memcpy(recon->data()+size_t(y+j)*w+x,r.data()+j*8,8);}}
      else if(cost[0]+4<512){types.push_back(3);for(unsigned i=0;i<63;){unsigned k=len[i];runs.push_back(k-1);flags.push_back(repeat[i]);if(repeat[i])colors.push_back(scan[i]);else colors.insert(colors.end(),scan.begin()+i,scan.begin()+i+k);i+=k;if(i==63)colors.push_back(scan[63]);}}
      else{types.push_back(9);colors.insert(colors.end(),block.begin(),block.end());}
     }}
    }}

  rowInter.push_back(std::move(inter));rowDct.push_back(std::move(dc));rowTypes.push_back(std::move(types));rowColors.push_back(std::move(colors));rowPatterns.push_back(std::move(patterns));rowX.push_back(std::move(mx));rowY.push_back(std::move(my));rowRuns.push_back(std::move(runs));rowFlags.push_back(std::move(flags));
 }
 // Choose entropy syntax only after all block and vector decisions are final.
 bundle::TypePlan typePlan; auto xPlan=bundle::identity(),yPlan=bundle::identity();
 if(compactBundles){typePlan=bundle::planTypes(rowTypes);xPlan=bundle::planMotion(rowX);yPlan=bundle::planMotion(rowY);}
 const auto treeStart=out.size_bits();
 for(unsigned i=0;i<23;++i){
  if(i==0)typePlan.plan.header(out);
  else if(i==20)xPlan.header(out);
  else if(i==21)yPlan.header(out);
  else out.put(0,4);
 }
 int64_t savedBits=92-int64_t(out.size_bits()-treeStart);
 record(Trees);
 size_t dcEnd=0,interEnd=0;bool dcDone=false,interDone=false;
 size_t colorEnd=0;bool colorDone=false; size_t patternEnd=0;bool patternDone=false;
 size_t runEnd=0;bool runDone=false; size_t motionEnd=0;bool motionDone=false;
 auto vectors=[&](const Pixels& vs,const bundle::Plan& plan){
  const auto start=out.size_bits();
  bundle::writeMotion(out,vs,n,plan,compactBundles);
  if(compactBundles)savedBits+=int64_t(n+1+4*vs.size()+bundle::signCount(vs))-int64_t(out.size_bits()-start);
 };
 for(size_t r=0;r<rowTypes.size();++r){
  const auto& types=rowTypes[r];unsigned y=unsigned(r)*8;
  out.put(bw,n);
  const auto typeStart=out.size_bits();
  if(compactBundles){
   bundle::writeTypes(out,types,typePlan.tokens[r],typePlan.plan,true);
   savedBits+=int64_t(1+(bundle::uniform(types)?4:4*types.size()))-int64_t(out.size_bits()-typeStart);
  }else{
   const bool uniform=bundle::uniform(types);out.put(uniform,1);if(uniform)out.put(types[0],4);else for(auto t:types)out.put(t,4);
  }
  if(y==0)out.put(0,countbits(w/16+511));
  record(Types);
  if(!colorDone && r>=colorEnd){
   size_t next=r;while(next<rowColors.size() && rowColors[next].empty())++next;
   if(next==rowColors.size()){out.put(0,c);colorDone=true;}
   else{const auto& colors=rowColors[next];out.put(colors.size(),c);out.put(0,1);for(auto v:colors){out.put(v>>4,4);out.put(v&15,4);}colorEnd=next+1;}
  }
  record(Colors);
  if(!patternDone && r>=patternEnd){size_t next=r;while(next<rowPatterns.size()&&rowPatterns[next].empty())++next;unsigned bits=countbits(bw*8+511);if(next==rowPatterns.size()){out.put(0,bits);patternDone=true;}else{const auto& ps=rowPatterns[next];out.put(ps.size(),bits);for(auto v:ps){out.put(v&15,4);out.put(v>>4,4);}patternEnd=next+1;}}
  record(Patterns);
  if(!motionDone && r>=motionEnd){size_t next=r;while(next<rowX.size()&&rowX[next].empty())++next;if(next==rowX.size()){out.put(0,n);out.put(0,n);motionDone=true;}else{vectors(rowX[next],xPlan);vectors(rowY[next],yPlan);motionEnd=next+1;}}
  record(Motion);
  if(!dcDone&&r>=dcEnd){size_t next=r;while(next<rowDct.size()&&rowDct[next].empty())++next;if(next==rowDct.size()){out.put(0,n);dcDone=true;}else{const auto& ds=rowDct[next];out.put(ds.size(),n);out.put(ds[0].dc,11);for(size_t i=1;i<ds.size();i+=8){unsigned bits=0;for(size_t j=i;j<std::min(i+8,ds.size());j++)bits=std::max(bits,countbits(unsigned(std::abs(int(ds[j].dc)-int(ds[j-1].dc)))));out.put(bits,4);if(bits)for(size_t j=i;j<std::min(i+8,ds.size());j++){int delta=int(ds[j].dc)-int(ds[j-1].dc);out.put(std::abs(delta),bits);if(delta)out.put(delta<0,1);}}dcEnd=next+1;}}
  record(IntraDC);
  if(!interDone&&r>=interEnd){size_t next=r;while(next<rowInter.size()&&rowInter[next].empty())++next;if(next==rowInter.size()){out.put(0,n);interDone=true;}else{const auto& ds=rowInter[next];out.put(ds.size(),n);int first=ds[0].dc;out.put(std::abs(first),10);if(first)out.put(first<0,1);for(size_t i=1;i<ds.size();i+=8){unsigned bits=0;for(size_t j=i;j<std::min(i+8,ds.size());j++)bits=std::max(bits,countbits(unsigned(std::abs(ds[j].dc-ds[j-1].dc))));out.put(bits,4);if(bits)for(size_t j=i;j<std::min(i+8,ds.size());j++){int delta=ds[j].dc-ds[j-1].dc;out.put(std::abs(delta),bits);if(delta)out.put(delta<0,1);}}interEnd=next+1;}}
  record(InterDC);
  if(!runDone&&r>=runEnd){size_t next=r;while(next<rowRuns.size()&&rowRuns[next].empty())++next;unsigned bits=countbits(bw*48+511);if(next==rowRuns.size()){out.put(0,bits);runDone=true;}else{const auto& rs=rowRuns[next];out.put(rs.size(),bits);out.put(0,1);for(auto v:rs)out.put(v,4);runEnd=next+1;}}
  record(Runs);
  size_t ri=0,di=0,ii=0;for(auto t:types){if(profile)++profile->blocks[t];if(t==5){const auto& d=rowDct[r][di++];writeLowDct(out,d);if(profile)++profile->intraQ[d.quant];record(IntraAC);}else if(t==7){const auto& d=rowInter[r][ii++];writeLowDct(out,d);if(profile)++profile->interQ[d.quant];record(InterAC);}else if(t==3){out.put(0,4);unsigned pos=0;while(pos<63){out.put(rowFlags[r][ri],1);pos+=rowRuns[r][ri++]+1;}record(RunFlags);}}
 }
 // Compute what this same plane would have occupied with legacy syntax,
 // including its original alignment. Keep the rate-controller feedback
 // isolated from the representation experiment.
 const int64_t oldBits=compactBundles?int64_t(out.size_bits()-startBits)+savedBits:0;
 out.align32();
 record(Padding);
 if(profile){
  profile->bytes=(out.size_bits()-startBits)/8;
  profile->legacyBytes=compactBundles?uint64_t((oldBits+31)/32*4):profile->bytes;
  profile->typeTree=typePlan.plan.tree;profile->xTree=xPlan.tree;profile->yTree=yPlan.tree;
  profile->encodeUs=profileUs(started);
 }
}
// Planes are independently 32-bit aligned. Preserve Y,V,U stream order.
inline Pixels parallelFrame(const Pixels& y,const Pixels& u,const Pixels& v,unsigned w,unsigned h,const Pixels* py,const Pixels* pu,const Pixels* pv,Pixels* ry,Pixels* ru,Pixels* rv,FrameProfile* profile=nullptr){
 auto work=[&](const Pixels& p,unsigned pw,unsigned ph,const Pixels* prev,Pixels* rec,PlaneProfile* stats){BitWriter b;plane(b,p,pw,ph,prev,rec,stats);return Pixels(b.bytes());};
 auto fv=std::async(std::launch::async,[&]{return work(v,w/2,h/2,pv,rv,profile?&profile->planes[2]:nullptr);});
 auto fu=std::async(std::launch::async,[&]{return work(u,w/2,h/2,pu,ru,profile?&profile->planes[1]:nullptr);});
 auto yy=work(y,w,h,py,ry,profile?&profile->planes[0]:nullptr);auto vv=fv.get();auto uu=fu.get();
 Pixels out(4,0);for(auto* p:{&yy,&vv,&uu})out.insert(out.end(),p->begin(),p->end());return out;
}
inline Pixels frame(const Pixels& y,const Pixels& u,const Pixels& v,unsigned w,unsigned h,Pixels* ry=nullptr,Pixels* ru=nullptr,Pixels* rv=nullptr,FrameProfile* profile=nullptr){if(std::getenv("BINK_PARALLEL_PLANES"))return parallelFrame(y,u,v,w,h,nullptr,nullptr,nullptr,ry,ru,rv,profile);BitWriter b;b.put(0,32);plane(b,y,w,h,nullptr,ry,profile?&profile->planes[0]:nullptr);plane(b,v,w/2,h/2,nullptr,rv,profile?&profile->planes[2]:nullptr);plane(b,u,w/2,h/2,nullptr,ru,profile?&profile->planes[1]:nullptr);return b.bytes();}

inline Pixels deltaframe(const Pixels& y,const Pixels& u,const Pixels& v,unsigned w,unsigned h,const Pixels& py,const Pixels& pu,const Pixels& pv,Pixels* ry=nullptr,Pixels* ru=nullptr,Pixels* rv=nullptr,FrameProfile* profile=nullptr){if(std::getenv("BINK_PARALLEL_PLANES"))return parallelFrame(y,u,v,w,h,&py,&pu,&pv,ry,ru,rv,profile);BitWriter b;b.put(0,32);plane(b,y,w,h,&py,ry,profile?&profile->planes[0]:nullptr);plane(b,v,w/2,h/2,&pv,rv,profile?&profile->planes[2]:nullptr);plane(b,u,w/2,h/2,&pu,ru,profile?&profile->planes[1]:nullptr);return b.bytes();}

