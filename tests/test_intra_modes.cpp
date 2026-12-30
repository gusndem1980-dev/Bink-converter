// Exercise three intra modes and reset behavior through the public encoder CLI.
#include "../app/src/main/cpp/video/intra_refine.hpp"
#include <cassert>
#include <filesystem>
#include <fstream>
#include <iostream>
#include <iterator>
#include <random>
#include <string>
#include <vector>
void bink_checkpoint(unsigned,unsigned){}
int bink_video_main(int,char**);
static int run(std::vector<std::string> args){
 std::vector<char*> argv;for(auto& s:args)argv.push_back(s.data());
 return bink_video_main(int(argv.size()),argv.data());
}
static std::string readAll(const std::filesystem::path& p){
 std::ifstream in(p,std::ios::binary);assert(in);return {std::istreambuf_iterator<char>(in),{}};
}
int main(int argc,char** argv){
 if(argc!=2){std::cerr<<"usage: test_intra_modes output-dir\n";return 1;}
 namespace fs=std::filesystem;
 const fs::path dir=argv[1];fs::create_directories(dir);
 const auto input=dir/"fixture.yuv";
 std::ofstream raw(input,std::ios::binary);
 std::mt19937 rng(245);
 for(unsigned f=0;f<6;++f)for(unsigned plane=0;plane<3;++plane){
  const unsigned w=plane?32:64,h=plane?24:48;
  for(unsigned y=0;y<h;++y)for(unsigned x=0;x<w;++x){
   const int v=64+int((x*3+y*2+f*7+plane*37)%127)+int(rng()%11)-5;
   raw.put(char(v));
  }
 }
 raw.close();assert(raw);
 auto encode=[&](const std::string& mode,const std::string& name){
  return run({"test","encode",input.string(),(dir/(name+".bik")).string(),"64","48","30","1","60",mode,(dir/(name+".csv")).string()});
 };
 assert(encode("actual-bundle-kbps=1000","legacy")==0);
 assert(!intraRefineMode&&!intraExactOnlyMode);
 const unsigned firstLegacyQ0=quantUsed[0].load();
 assert(firstLegacyQ0>0);
 assert(encode("actual-refine-bundle-kbps=1000","combined")==0);
 assert(intraRefineMode&&!intraExactOnlyMode);
 assert(encode("actual-exact-bundle-kbps=1000","exact")==0);
 assert(!intraRefineMode&&intraExactOnlyMode);
 assert(encode("actual-bundle-kbps=1000","legacy-reset")==0);
 assert(!intraRefineMode&&!intraExactOnlyMode);
 assert(quantUsed[0].load()==firstLegacyQ0);
 assert(readAll(dir/"legacy.bik")==readAll(dir/"legacy-reset.bik"));
 assert(encode("actual-refine-bundle-kbps=1000","combined-reset")==0);
 assert(intraRefineMode&&!intraExactOnlyMode);
 assert(readAll(dir/"combined.bik")==readAll(dir/"combined-reset.bik"));
 assert(encode("actual-exact-bundle-kbps=1000","exact-reset")==0);
 assert(!intraRefineMode&&intraExactOnlyMode);
 assert(readAll(dir/"exact.bik")==readAll(dir/"exact-reset.bik"));
 assert(encode("refine-exact-bundle-kbps=1000","invalid-combination")!=0);
 assert(!fs::exists(dir/"invalid-combination.bik"));
 assert(encode("exact-refine-bundle-kbps=1000","invalid-combination-2")!=0);
 assert(!fs::exists(dir/"invalid-combination-2.bik"));
 assert(encode("exact-q=100","invalid-lossless")!=0);
 assert(!fs::exists(dir/"invalid-lossless.bik"));
 assert(encode("exact-q=50","exact-quality")==0);
 assert(!intraRefineMode&&intraExactOnlyMode);
 assert(encode("q=50","legacy-quality")==0);
 assert(!intraRefineMode&&!intraExactOnlyMode);
 std::cout<<"PASS: mode isolation, invalid combinations, reset and repeated bitstreams\n";
}
