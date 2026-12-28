#pragma once
#include <array>
#include <chrono>
#include <cstdint>
#include <ostream>

using ProfileClock=std::chrono::steady_clock;
inline uint64_t profileUs(ProfileClock::time_point start){
 return std::chrono::duration_cast<std::chrono::microseconds>(ProfileClock::now()-start).count();
}
enum ProfileBits { Trees, Types, Colors, Patterns, Motion, IntraDC, InterDC, Runs, IntraAC, InterAC, RunFlags, Padding, BitKinds };
inline constexpr std::array<const char*,BitKinds> profileNames={"tree_bits","type_bits","color_bits","pattern_bits","motion_bits","intra_dc_bits","inter_dc_bits","run_bits","intra_payload_bits","inter_payload_bits","run_flag_bits","padding_bits"};
struct PlaneProfile {
 uint64_t bytes=0, encodeUs=0, legacyBytes=0;
 unsigned typeTree=0,xTree=0,yTree=0;
 uint64_t intraPrunedBlocks=0,intraRemovedAC=0,intraSavedBitCount=0;
 std::array<uint64_t,10> blocks{};
 std::array<uint64_t,16> intraQ{}, interQ{};
 std::array<uint64_t,BitKinds> bits{};
};
struct FrameProfile {
 // Stats are indexed Y,U,V; BIK serializes Y,V,U.
 std::array<PlaneProfile,3> planes{};
};
inline void profileHeader(std::ostream& o){
 o<<"frame,keyframe,width,height,fps_num,fps_den,target_kbps,rate_q,max_quant,max_error,max_mse,frame_bytes,frame_encode_us,plane,plane_bytes,plane_encode_us";
 for(auto n:profileNames)o<<','<<n;
 for(unsigned i=0;i<10;i++)o<<",block_"<<i;
 for(unsigned i=0;i<16;i++)o<<",intra_q"<<i;
 for(unsigned i=0;i<16;i++)o<<",inter_q"<<i;
 o<<",legacy_frame_bytes,legacy_plane_bytes,type_tree,x_tree,y_tree,intra_pruned_blocks,intra_removed_ac,intra_saved_bit_count\n";
}
inline void profileRows(std::ostream& o,const FrameProfile& f,uint32_t frame,bool key,uint32_t w,uint32_t h,uint32_t num,uint32_t den,double target,int rateQ,unsigned maxQ,double error,double mse,uint64_t bytes,uint64_t us){
 for(unsigned i=0;i<3;i++){
  const auto& p=f.planes[i];
  o<<frame<<','<<key<<','<<w<<','<<h<<','<<num<<','<<den<<','<<target<<','<<rateQ<<','<<maxQ<<','<<error<<','<<mse<<','<<bytes<<','<<us<<','<<"YUV"[i]<<','<<p.bytes<<','<<p.encodeUs;
  for(auto n:p.bits)o<<','<<n;
  for(auto n:p.blocks)o<<','<<n;
  for(auto n:p.intraQ)o<<','<<n;
  for(auto n:p.interQ)o<<','<<n;
  o<<','<<(4+f.planes[0].legacyBytes+f.planes[1].legacyBytes+f.planes[2].legacyBytes)<<','<<p.legacyBytes<<','<<p.typeTree<<','<<p.xTree<<','<<p.yTree<<','<<p.intraPrunedBlocks<<','<<p.intraRemovedAC<<','<<p.intraSavedBitCount<<'\n';
 }
}
