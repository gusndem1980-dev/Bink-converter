// Build with video/main.cpp and run against a video-only YUV420P fixture.
#include <cassert>
#include <cstdint>
#include <iostream>
#include <string>
#include <vector>
#include <filesystem>
void bink_checkpoint(unsigned,unsigned){}
int bink_video_main(int,char**);
int bink_video_rate_flags();
void bink_video_rate_stats(uint64_t*);
static int run(std::vector<std::string> args){std::vector<char*> argv;for(auto& s:args)argv.push_back(s.data());return bink_video_main(int(argv.size()),argv.data());}
static void zero(){uint64_t stats[9];bink_video_rate_stats(stats);for(auto x:stats)assert(x==0);assert(!bink_video_rate_flags());}
int main(int argc,char** argv){
 if(argc!=7){std::cerr<<"usage: test_rate_reset input.yuv dir width height fps target_kbps\n";return 1;}
 std::filesystem::path dir=argv[2];
 std::filesystem::create_directories(dir);
 const auto first=(dir/"controlled.bik").string(),second=(dir/"quality.bik").string();
 const std::string target="actual-bundle-kbps="+std::string(argv[6]);
 assert(run({"test","encode",argv[1],first,argv[3],argv[4],argv[5],"1","60",target})==0);
 uint64_t stats[9];bink_video_rate_stats(stats);
 assert(stats[0]>0&&stats[3]>0&&int(stats[6])==bink_video_rate_flags());
 assert(run({"test","encode",argv[1],second,argv[3],argv[4],argv[5],"1","60","q=50"})==0);
 zero();
 assert(run({"test","encode",argv[1],(dir/"invalid.bik").string(),argv[3],argv[4],argv[5],"1","60","actual-kbps=5000"})!=0);
 zero();assert(!std::filesystem::exists(dir/"invalid.bik"));
 assert(run({"test","encode",argv[1],(dir/"bad-quality.bik").string(),argv[3],argv[4],argv[5],"1","60","actual-bundle-q=50"})!=0);zero();
 std::filesystem::remove(first);std::filesystem::remove(second);
 std::cout<<"Native rate snapshot/reset tests PASS\n";
}
