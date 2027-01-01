#include "../control.hpp"
#include "blocks.hpp"
#include "rate_policy.hpp"
#include <iostream>
#include <fstream>
#include <vector>
#include <cstdint>
#include <stdexcept>
#include <algorithm>
#include <string>
#include <filesystem>
#include <cstdlib>
#include <array>
#include <mutex>
using B=std::vector<uint8_t>;
uint32_t get(const B& b,size_t p){if(p>b.size()||b.size()-p<4)throw std::runtime_error("truncated");return uint32_t(b[p])|(uint32_t(b[p+1])<<8)|(uint32_t(b[p+2])<<16)|(uint32_t(b[p+3])<<24);}
void put(B& b,uint32_t x){for(int i=0;i<4;i++)b.push_back(uint8_t(x>>(8*i)));}
B read(const char* p){std::ifstream f(p,std::ios::binary);if(!f)throw std::runtime_error("open failed");return B(std::istreambuf_iterator<char>(f),{});}
void save(const char* p,const B& b){std::ofstream f(p,std::ios::binary);f.write(reinterpret_cast<const char*>(b.data()),b.size());if(!f)throw std::runtime_error("write failed");}
struct Info{uint32_t n,w,h,num,den,flags;std::vector<uint32_t> idx;};
Info inspect(const B& b){if(b.size()<44||std::string(b.begin(),b.begin()+4)!="BIKi")throw std::runtime_error("only BIKi supported");if(uint64_t(get(b,4))+8!=b.size()||get(b,40)!=0)throw std::runtime_error("size mismatch or audio unsupported");Info a{get(b,8),get(b,20),get(b,24),get(b,28),get(b,32),get(b,36),{}};if(!a.n||!a.w||!a.h||!a.num||!a.den||get(b,16)!=a.n||44ull+4ull*(a.n+1ull)>b.size())throw std::runtime_error("invalid header");for(uint32_t i=0;i<a.n;i++){auto x=get(b,44+4ull*i);auto p=x&~1u;if(p<44ull+4ull*(a.n+1ull)||p>=b.size()||(!a.idx.empty()&&p<=(a.idx.back()&~1u)))throw std::runtime_error("invalid offset");a.idx.push_back(x);}if(get(b,44+4ull*a.n)!=b.size())throw std::runtime_error("invalid terminal offset");if((a.idx[0]&~1u)!=44ull+4ull*(a.n+1ull))throw std::runtime_error("invalid first offset");if(!(a.idx[0]&1))throw std::runtime_error("first frame not key");for(size_t i=0;i<a.n;i++){uint64_t end=i+1<a.n?(a.idx[i+1]&~1u):b.size();if(end-(a.idx[i]&~1u)>get(b,12))throw std::runtime_error("frame exceeds maximum");}return a;}
B write(uint32_t w,uint32_t h,uint32_t num,uint32_t den,uint32_t flags,const std::vector<B>& frames,bool delta=false){if(!w||!h||!num||!den||frames.empty()||frames.size()>1000000)throw std::runtime_error("invalid parameters");uint64_t total=44+4ull*(frames.size()+1);uint32_t mx=0;for(auto& f:frames){if(f.empty()||f.size()%4||f.size()>UINT32_MAX)throw std::runtime_error("payload must be nonempty and 4-byte aligned");total+=f.size();mx=std::max(mx,uint32_t(f.size()));}if(total>UINT32_MAX)throw std::runtime_error("too large");B b{'B','I','K','i'};for(uint32_t x:{uint32_t(total-8),uint32_t(frames.size()),mx,uint32_t(frames.size()),w,h,num,den,flags,0u})put(b,x);uint32_t off=44+4*(frames.size()+1);for(auto& f:frames){put(b,off|((!delta||off==44+4*(frames.size()+1))?1u:0u));off+=f.size();}put(b,off);for(auto& f:frames)b.insert(b.end(),f.begin(),f.end());inspect(b);return b;}
uint32_t number(const char* s){std::string t(s);size_t p=0;auto n=std::stoull(t,&p);if(p!=t.size()||!n||n>UINT32_MAX)throw std::runtime_error("invalid number");return uint32_t(n);}
void slider(unsigned q);
static double targetKbps=0;
static bool actualFeedback=false;
static bool earlyFloor83=false;
// Retry decisions are diagnostic only: they do not change encoding choices.
static std::atomic<int> lastRateFlags{0};
int bink_video_rate_flags(){return lastRateFlags.load();}
// Snapshot of the completed video pass: frames, q0 frames, q99 frames,
// payload bytes, q0 payload, q99 payload, flags, min rate q, max rate q.
static std::mutex rateStatsMutex;
static std::array<uint64_t,9> lastRateStats{};
static void publishRateStats(const std::array<uint64_t,9>& stats){
 std::lock_guard<std::mutex> lock(rateStatsMutex);lastRateStats=stats;
 lastRateFlags.store(int(stats[6]));
}
void bink_video_rate_stats(uint64_t* out){
 std::lock_guard<std::mutex> lock(rateStatsMutex);std::copy(lastRateStats.begin(),lastRateStats.end(),out);
}
uint64_t bink_video_inter_blocks(){return interBlocks.load();}
uint64_t bink_video_inter_ac_blocks(){return interACBlocks.load();}
uint64_t bink_video_inter_motion_blocks(){return interMotionBlocks.load();}
void encode(const char* input,const char* output,uint32_t w,uint32_t h,uint32_t num,uint32_t den,uint32_t interval=60,const char* profilePath=nullptr){
 if(w%16||h%2||w>1920||h>1088)throw std::runtime_error("width must be multiple of 16, height even, max 1920x1088");
 std::ifstream f(input,std::ios::binary|std::ios::ate);if(!f)throw std::runtime_error("input open failed");
 size_t n=size_t(w)*h, stride=n+n/2; auto length=f.tellg();
 if(length<=0||uint64_t(length)%stride||uint64_t(length)/stride>1000000)throw std::runtime_error("invalid raw input length");
 uint32_t count=uint64_t(length)/stride; f.seekg(0);
 if(std::string(input)==output)throw std::runtime_error("input and output must differ");
 std::string temp=std::string(output)+".partial";
 if(std::filesystem::exists(temp)||std::filesystem::exists(output))throw std::runtime_error("output or partial already exists");
 const std::string profileTemp=profilePath?std::string(profilePath)+".partial":"";
 if(profilePath){
  namespace fs=std::filesystem;
  const auto dest=fs::weakly_canonical(profilePath),part=fs::weakly_canonical(profileTemp);
  if(dest==fs::weakly_canonical(input)||dest==fs::weakly_canonical(output)||dest==fs::weakly_canonical(temp)||part==fs::weakly_canonical(input)||part==fs::weakly_canonical(output)||part==fs::weakly_canonical(temp)||fs::exists(dest)||fs::exists(part))throw std::runtime_error("profile path must be separate and new");
 }
 bool profilePublished=false;
 try {
 std::ofstream profile; if(profilePath){profile.open(profileTemp);if(!profile)throw std::runtime_error("profile open failed");profileHeader(profile);}
 std::ofstream o(temp,std::ios::binary);if(!o)throw std::runtime_error("output open failed");
 B header{'B','I','K','i'};for(uint32_t x:{0u,count,0u,count,w,h,num,den,0u,0u})put(header,x);
 header.resize(44+4ull*(count+1ull));o.write(reinterpret_cast<const char*>(header.data()),header.size());
 std::ofstream dump; if(const char* path=std::getenv("BINK_RECON_DUMP")){dump.open(path,std::ios::binary);if(!dump)throw std::runtime_error("dump open failed");}
 B y(n),u(n/4),v(n/4),py,pu,pv,ry,ru,rv;std::vector<uint32_t> offsets;uint64_t total=header.size(),legacyTotal=header.size();uint32_t mx=0;
 const bool scene=temporalMode&&std::getenv("BINK_SCENE");
 double threshold=35; if(scene)if(const char* v=std::getenv("BINK_SCENE_THRESHOLD")){size_t pos=0;threshold=std::stod(v,&pos);if(pos!=std::string(v).size()||!std::isfinite(threshold)||threshold<1||threshold>255)throw std::runtime_error("invalid scene threshold");}
 B previous, next(n); uint32_t lastKey=0, cuts=0; bool returningFromFlash=false; const uint32_t minGap=std::min(interval, std::max(1u,uint32_t(std::min(1000000.0, double(num)/den/4))));
 auto difference=[](const B& a,const B& b){double sum=0;size_t samples=0;for(size_t j=0;j<a.size();j+=4){sum+=std::abs(int(a[j])-int(b[j]));++samples;}return sum/samples;};
 double budget=targetKbps*1000.0*den/(8.0*num); int q=std::clamp(int(std::lround(50+65*std::log(std::max(0.001,budget/(double(stride)*0.032))))),0,99); double avg=0; int qmin=99,qmax=0;
 uint32_t floorFrames=0,ceilingFrames=0;uint64_t floorBytes=0,ceilingBytes=0;
 publishRateStats({});
 const int prevFastDctOverride=fastDctOverride;
 struct FastDctGuard{int prev;~FastDctGuard(){fastDctOverride=prev;}} fastDctGuard{prevFastDctOverride};
 fastDctOverride=std::getenv("BINK_FAST_DCT")?1:0;
 for(uint32_t i=0;i<count;i++){
 bink_checkpoint(i,count);
 if(targetKbps){slider(q);qmin=std::min(qmin,q);qmax=std::max(qmax,q);}
 for(auto* p:{&y,&u,&v}){f.read(reinterpret_cast<char*>(p->data()),p->size());if(!f)throw std::runtime_error("partial frame");}
 bool key=(dctMode&&!temporalMode)||(scene?i-lastKey>=interval:i%interval==0)||i==0;
 bool suppress=returningFromFlash; returningFromFlash=false;
 if(scene&&i&&!key&&!suppress&&i-lastKey>=minGap&&difference(y,previous)>=threshold){
  bool flash=false;
  if(i+1<count){auto pos=f.tellg();f.read(reinterpret_cast<char*>(next.data()),next.size());if(!f)throw std::runtime_error("scene lookahead failed");f.seekg(pos);if(!f)throw std::runtime_error("scene seek failed");flash=difference(previous,next)<threshold*0.5;}
  returningFromFlash=flash;
  if(!flash){key=true;++cuts;std::cout<<"scene_cut="<<i<<"\n";}
 }
 if(scene){previous=y;if(key)lastKey=i;}
 FrameProfile stats; auto* metrics=(profilePath||compactBundles)?&stats:nullptr;
 const auto frameStarted=metrics?ProfileClock::now():ProfileClock::time_point{};
 auto b=key?frame(y,u,v,w,h,&py,&pu,&pv,metrics):deltaframe(y,u,v,w,h,py,pu,pv,&ry,&ru,&rv,metrics);
 if(profilePath){const auto elapsed=profileUs(frameStarted);profileRows(profile,stats,i,key,w,h,num,den,targetKbps,targetKbps?q:-1,maxQuant,maxError,maxMse,b.size(),elapsed);if(!profile)throw std::runtime_error("profile write failed");}
 if(!key){py.swap(ry);pu.swap(ru);pv.swap(rv); }if(dump.is_open()){for(auto* p:{&py,&pu,&pv})dump.write(reinterpret_cast<const char*>(p->data()),p->size());if(!dump)throw std::runtime_error("dump write failed");}
 if(total+b.size()>UINT32_MAX)throw std::runtime_error("Bink 32-bit file limit");
 const uint64_t feedbackSize=compactBundles?4+stats.planes[0].legacyBytes+stats.planes[1].legacyBytes+stats.planes[2].legacyBytes:b.size();
 if(compactBundles&&feedbackSize<b.size())throw std::runtime_error("compact bundle exceeded legacy size");
 legacyTotal+=feedbackSize;
 offsets.push_back(uint32_t(total)|(key?1u:0u));total+=b.size();mx=std::max(mx,uint32_t(b.size()));
 o.write(reinterpret_cast<const char*>(b.data()),b.size());if(!o)throw std::runtime_error("write failed");
 if((i+1)%30==0||i+1==count)std::cerr<<"progress="<<(i+1)<<"/"<<count<<"\n";
 if(targetKbps){if(q==0){++floorFrames;floorBytes+=b.size();}if(q==99){++ceilingFrames;ceilingBytes+=b.size();}const uint64_t feedbackBytes=actualFeedback?b.size():feedbackSize;const uint64_t feedbackTotal=actualFeedback?total:legacyTotal;avg=i?0.8*avg+0.2*feedbackBytes:feedbackBytes;double remaining=std::max(1.0,(budget*count-feedbackTotal)/std::max(1u,count-i-1));double desired=std::clamp(remaining,budget*0.25,budget*4);double ratio=avg/desired;int step=int(std::lround(-18*std::log(std::max(0.01,ratio))));q=std::clamp(q+std::clamp(step,-8,8),0,99);}
 }
 if(scene)std::cout<<"scene_cuts="<<cuts<<"\n";
 if(compactBundles)std::cout<<"bundle_saved_bytes="<<(legacyTotal-total)<<" legacy_bytes="<<legacyTotal<<"\n";
 auto patch=[&](size_t pos,uint32_t value){B b;put(b,value);o.seekp(pos);o.write(reinterpret_cast<const char*>(b.data()),4);};
 patch(4,uint32_t(total-8));patch(12,mx);o.seekp(44);B index;for(auto x:offsets)put(index,x);put(index,uint32_t(total));o.write(reinterpret_cast<const char*>(index.data()),index.size());o.close();if(!o)throw std::runtime_error("finalize failed");
 std::array<uint64_t,9> completedRateStats{};
 if(targetKbps){double actual=total*8.0*num/(1000.0*den*count);const uint64_t payload=total-header.size();
 // Confirmed floor: >=90% of frames and payload. Near-floor heuristic: >=80% of frames and >=85% of payload.
 // Near-floor is a conservative retry stop signal, not a mathematical minimum guarantee.
 int flags=0;
 const bool floorSaturated=floorFrames*10ull>=9ull*count&&floorBytes*10ull>=9ull*payload;
 if(floorSaturated)flags|=1;
 else if(floorFrames*5ull>=4ull*count&&floorBytes*100ull>=85ull*payload)flags|=4;
 if(earlyFloor83 && !(flags&5) && bink_rate_policy::earlyFloor83Candidate(count,floorFrames,payload,floorBytes))flags|=8;
 if(ceilingFrames*10ull>=9ull*count&&ceilingBytes*10ull>=9ull*payload)flags|=2;
 completedRateStats={count,floorFrames,ceilingFrames,payload,floorBytes,ceilingBytes,uint64_t(flags),uint64_t(qmin),uint64_t(qmax)};
 std::cout<<"rate_flags="<<flags<<" floor_frames="<<floorFrames<<"/"<<count<<" ceiling_frames="<<ceilingFrames<<"/"<<count<<" payload_bytes="<<payload<<" floor_bytes="<<floorBytes<<" ceiling_bytes="<<ceilingBytes<<" actual_feedback="<<(actualFeedback?1:0)<<"\n";std::cout<<"target_kbps="<<targetKbps<<" actual_kbps="<<actual<<" deviation_pct="<<100*(actual/targetKbps-1)<<" quality_range="<<qmin<<".."<<qmax<<"\n";if(std::abs(actual/targetKbps-1)>0.05)std::cerr<<"warning: bitrate outside 5% tolerance\n";}
 if(profilePath){profile.close();if(!profile)throw std::runtime_error("profile finalize failed");std::filesystem::rename(profileTemp,profilePath);profilePublished=true;}
 std::filesystem::rename(temp,output);publishRateStats(completedRateStats);std::cout<<count<<" frames encoded, "<<total<<" bytes\n";
 }catch(...){std::filesystem::remove(temp);if(profilePath){std::filesystem::remove(profileTemp);if(profilePublished)std::filesystem::remove(profilePath);}throw;}
}
// Size control: retry complete encodes with corrected bitrate, retain closest result.
void sizeEncode(const char* input,const char* output,uint32_t w,uint32_t h,uint32_t num,uint32_t den,uint32_t interval,uint32_t bytes,bool precise,bool hard=false){
 namespace fs=std::filesystem;
 if(!w||!h||w%16||h%2||w>1920||h>1088)throw std::runtime_error("invalid dimensions");
 uint64_t stride=uint64_t(w)*h*3/2,length=fs::file_size(input);
 if(!length||length%stride||length/stride>1000000)throw std::runtime_error("invalid raw input length");
 uint64_t count=length/stride;
 if(bytes<44+4*(count+1))throw std::runtime_error("target below container overhead");
 if(fs::exists(output))throw std::runtime_error("output exists");
 std::string trial=std::string(output)+".trial",best=std::string(output)+".best";
 if(fs::exists(trial)||fs::exists(best)||fs::exists(trial+".partial"))throw std::runtime_error("temporary output exists");
 if(std::getenv("BINK_RECON_DUMP"))throw std::runtime_error("reconstruction dump unsupported in size mode");
 double requested=bytes*8.0*num/(1000.0*den*count);targetKbps=requested;
 uint64_t bestSize=0; double bestError=1e100; double lo=0,hi=0;
 try{for(int pass=0;pass<(precise?4:1);++pass){
  encode(input,trial.c_str(),w,h,num,den,interval);
  uint64_t actual=fs::file_size(trial);double error=std::abs(double(actual)/bytes-1);
  std::cout<<"size_pass="<<pass+1<<" bytes="<<actual<<" error_pct="<<100*error<<std::endl;
  if((!hard||actual<=bytes)&&error<bestError){fs::rename(trial,best);bestError=error;bestSize=actual;}else fs::remove(trial);
  if(error<=0.02&&(!hard||actual<=bytes))break;
  if(actual<bytes)lo=std::max(lo,targetKbps);else hi=hi?std::min(hi,targetKbps):targetKbps;
  double next=(lo&&hi&&lo<hi)?(lo+hi)/2:targetKbps*std::clamp(std::pow(double(bytes)/actual,2.5),0.25,4.0);
  if(std::abs(next-targetKbps)<0.001)break;
  targetKbps=std::clamp(next,0.001,1000000.0);
 }
 if(!bestSize)throw std::runtime_error("no output within hard size limit");
 fs::rename(best,output);std::cout<<"target_bytes="<<bytes<<" actual_bytes="<<bestSize<<" deviation_pct="<<100*(double(bestSize)/bytes-1)<<"\n";
 if(bestError>(precise?0.02:0.05))std::cerr<<"warning: size tolerance not achieved\n";
 }catch(...){fs::remove(trial);fs::remove(best);throw;}
}
// Quality anchors preserve the existing presets exactly.
void slider(unsigned q){
 if(q>100)throw std::runtime_error("quality must be 0..100");
 if(q==100){maxQuant=0;maxError=0;maxMse=0;return;}
 struct Anchor{unsigned q,k;double e,m;};
 constexpr Anchor a[]={{0,15,35,196},{50,11,20,64},{75,7,12,25},{90,3,7,9},{99,0,7,9}};
 for(unsigned i=1;i<5;i++)if(q<=a[i].q){double t=double(q-a[i-1].q)/(a[i].q-a[i-1].q);maxQuant=unsigned(std::lround(a[i-1].k+t*(double(a[i].k)-a[i-1].k)));maxError=a[i-1].e+t*(a[i].e-a[i-1].e);maxMse=a[i-1].m+t*(a[i].m-a[i-1].m);return;}
}
int bink_video_main(int argc,char** argv){try{targetKbps=0; actualFeedback=false; earlyFloor83=false; publishRateStats({}); qualityMode=true; compactBundles=false; intraRefineMode=false; intraExactOnlyMode=false; dctMode=false; interMode=false; interPreviewMode=false; interMotionPreviewMode=false; interMotionBlocks.store(0); interBlocks.store(0); interACBlocks.store(0); temporalBlocks.store(0); for(auto& n:interQuantUsed)n.store(0); for(auto& n:quantUsed)n.store(0); temporalMode=false; maxQuant=0; maxError=7; maxMse=9;if(argc==11&&std::string(argv[1])=="size"){std::string mode=argv[10];if(mode!="fast"&&mode!="precise"&&mode!="hard")throw std::runtime_error("size mode must be fast, precise or hard");slider(50);dctMode=true;qualityMode=true;interMode=std::getenv("BINK_INTER")!=nullptr;temporalMode=std::getenv("BINK_TEMPORAL")!=nullptr;sizeEncode(argv[2],argv[3],number(argv[4]),number(argv[5]),number(argv[6]),number(argv[7]),number(argv[8]),number(argv[9]),mode!="fast",mode=="hard");}else if((argc==8||argc==9||argc==10||argc==11)&&std::string(argv[1])=="encode"){if(argc>=10){std::string mode=argv[9];if(mode.rfind("early83-",0)==0){earlyFloor83=true;mode=mode.substr(8);}if(mode.rfind("actual-",0)==0){actualFeedback=true;mode=mode.substr(7);}if(mode.rfind("refine-",0)==0){intraRefineMode=true;mode=mode.substr(7);}else if(mode.rfind("exact-",0)==0){intraExactOnlyMode=true;mode=mode.substr(6);}if(mode.rfind("bundle-",0)==0){compactBundles=true;mode=mode.substr(7);}if(mode.rfind("kbps=",0)==0||mode.rfind("inter-kbps=",0)==0||mode.rfind("motion-kbps=",0)==0){interMotionPreviewMode=mode.rfind("motion-kbps=",0)==0;interPreviewMode=interMotionPreviewMode||mode.rfind("inter-kbps=",0)==0;auto v=mode.substr(interMotionPreviewMode?12:interPreviewMode?11:5);if(v.empty()||v.size()>7||v.find_first_not_of("0123456789")!=std::string::npos)throw std::runtime_error("invalid bitrate");targetKbps=std::stoul(v);if(targetKbps<1||targetKbps>1000000)throw std::runtime_error("bitrate must be 1..1000000 kbps");slider(50);mode="dct";}else if(mode.rfind("q=",0)==0){auto v=mode.substr(2);if(v.empty()||v.size()>3||v.find_first_not_of("0123456789")!=std::string::npos)throw std::runtime_error("quality must be 0..100");unsigned q=std::stoul(v);slider(q);mode=q==100?"lossless":"dct";std::cout<<"quality="<<q<<" maxQuant="<<maxQuant<<" maxError="<<maxError<<" maxMse="<<maxMse<<"\n";}else if(mode=="ultra"){maxQuant=3;}else if(mode=="high"){maxQuant=7;maxError=12;maxMse=25;}else if(mode=="balanced"){maxQuant=11;maxError=20;maxMse=64;}else if(mode=="low"){maxQuant=15;maxError=35;maxMse=196;}else if(mode!="fast"&&mode!="quality"&&mode!="dct"&&mode!="lossless")throw std::runtime_error("mode must be fast, quality, lossless, dct, ultra, high, balanced, low or q=0..100");if(actualFeedback&&(!targetKbps||!compactBundles))throw std::runtime_error("actual feedback requires bundle and bitrate mode");qualityMode=mode!="fast";dctMode=mode=="dct"||maxQuant>0;if(intraExactOnlyMode&&!dctMode)throw std::runtime_error("exact-only requires intra DCT mode");}interMode=interPreviewMode||std::getenv("BINK_INTER")!=nullptr;temporalMode=interPreviewMode||std::getenv("BINK_TEMPORAL")!=nullptr;encode(argv[2],argv[3],number(argv[4]),number(argv[5]),number(argv[6]),number(argv[7]),argc>=9?number(argv[8]):60,argc==11?argv[10]:nullptr);if(interMode)std::cout<<"inter blocks="<<interBlocks<<" AC blocks="<<interACBlocks<<" motion blocks="<<interMotionBlocks<<"\n";if(interMode){for(unsigned i=0;i<16;i++)std::cout<<"iq"<<i<<"="<<interQuantUsed[i]<<" ";std::cout<<"\n";}if(temporalMode)std::cout<<"temporal blocks="<<temporalBlocks<<"\n";if(dctMode){for(unsigned i=0;i<16;i++)std::cout<<"q"<<i<<"="<<quantUsed[i]<<" ";std::cout<<"\n";}}else if(argc==3&&std::string(argv[1])=="inspect"){auto a=inspect(read(argv[2]));std::cout<<a.w<<"x"<<a.h<<" frames="<<a.n<<" fps="<<a.num<<"/"<<a.den<<" structural validation OK\n";}else if(argc==3&&std::string(argv[1])=="demo"){std::vector<B> frames;B expected;for(unsigned t=0;t<90;t++){B y(4096),u(1024),v(1024);for(unsigned j=0;j<64;j++)for(unsigned i=0;i<64;i++)y[j*64+i]=i<32?uint8_t(32+t):uint8_t(16+(i*3+j+t)%220);std::fill(u.begin(),u.end(),uint8_t(80+t));std::fill(v.begin(),v.end(),uint8_t(170-t));frames.push_back(frame(y,u,v,64,64));for(auto* p:{&y,&u,&v})expected.insert(expected.end(),p->begin(),p->end());}save(argv[2],write(64,64,30,1,0,frames));save((std::string(argv[2])+".yuv").c_str(),expected);}else if(argc==3&&std::string(argv[1])=="fixture"){save(argv[2],write(64,64,30,1,0,std::vector<B>(90,B(16,0))));}else throw std::runtime_error("usage: binktool inspect|fixture file");return 0;}catch(const std::exception& e){std::cerr<<e.what()<<'\n';return 1;}}

