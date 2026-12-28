#pragma once
#include "bitstream.hpp"
#include <algorithm>
#include <array>
#include <cstdint>
#include <numeric>
#include <vector>

// BIKi's 16 predefined canonical prefix-code shapes (count of leaves by
// length 1..7), and the explicit permutation header. Format reference:
// https://ffmpeg.org/doxygen/4.4/binkdata_8h_source.html (tree lengths)
// https://ffmpeg.org/doxygen/4.4/libavcodec_2bink_8c_source.html
// (read_tree, read_block_types, read_motion_values).
// Generate little-endian codewords rather than duplicating decoder tables.
namespace bundle {
using Bytes=std::vector<uint8_t>;
using Hist=std::array<uint64_t,16>;
inline constexpr std::array<std::array<unsigned,7>,16> leafCounts={{
 {{0,0,0,16,0,0,0}},{{1,0,0,1,14,0,0}},{{0,2,0,2,12,0,0}},{{0,1,2,3,10,0,0}},
 {{0,0,4,4,8,0,0}},{{0,0,2,10,4,0,0}},{{0,1,0,9,6,0,0}},{{1,0,2,0,3,10,0}},
 {{1,1,0,0,2,12,0}},{{1,0,1,2,4,8,0}},{{0,2,1,2,5,6,0}},{{1,0,0,4,5,6,0}},
 {{0,3,0,0,3,10,0}},{{1,0,3,0,0,4,8}},{{1,0,3,0,1,1,10}},{{0,2,3,0,0,5,6}}
}};
struct Code{unsigned bits=0,len=4;};
inline std::array<Code,16> shape(unsigned tree){
 std::array<Code,16> result{};
 if(!tree){for(unsigned i=0;i<16;++i)result[i]={i,4};return result;}
 unsigned k=0,canonical=0;
 for(unsigned len=1;len<=7;++len){
  canonical<<=1;
  for(unsigned j=0;j<leafCounts[tree][len-1];++j,++canonical){
   unsigned wire=0;for(unsigned b=0;b<len;++b)wire=(wire<<1)|((canonical>>b)&1);
   result[k++]={wire,len};
  }
 }
 return result;
}
struct Plan{
 unsigned tree=0,prefix=0;
 std::array<uint8_t,16> symbol{};
 std::array<Code,16> code{};
 uint64_t cost=0;
 void header(BitWriter& out) const{
  out.put(tree,4);
  if(tree){out.put(1,1);out.put(prefix-1,3);for(unsigned i=0;i<prefix;++i)out.put(symbol[i],4);}
 }
 void emit(BitWriter& out,uint8_t value)const{auto c=code[value];out.put(c.bits,c.len);}
 unsigned length(uint8_t value)const{return code[value].len;}
};
inline Plan identity(){
 Plan p;const auto codes=shape(0);
 for(unsigned i=0;i<16;++i){p.symbol[i]=uint8_t(i);p.code[i]=codes[i];}
 return p;
}
// Exact candidate cost, including the header, not just entropy. Search
// sorted-frequency prefixes 1..8; the decoder supplies unused symbols in
// ascending order. Tree 0 remains a candidate and wins ties.
inline Plan choose(const Hist& hist){
 Plan best=identity();best.cost=4;
 std::array<uint8_t,16> rank=best.symbol;
 uint64_t total=0;for(auto n:hist)total+=n;best.cost+=4*total;
 std::stable_sort(rank.begin(),rank.end(),[&](uint8_t a,uint8_t b){return hist[a]>hist[b];});
 for(unsigned tree=1;tree<16;++tree){
  const auto codes=shape(tree);
  for(unsigned n=1;n<=8;++n){
   Plan p;p.tree=tree;p.prefix=n;p.cost=8+4*n;
   unsigned used=0,k=0;
   for(;k<n;++k){p.symbol[k]=rank[k];used|=1u<<rank[k];}
   for(unsigned s=0;s<16;++s)if(!(used&(1u<<s)))p.symbol[k++]=uint8_t(s);
   for(unsigned i=0;i<16;++i){p.code[p.symbol[i]]=codes[i];p.cost+=hist[p.symbol[i]]*codes[i].len;}
   if(p.cost<best.cost)best=p;
  }
 }
 return best;
}
inline bool uniform(const Bytes& row){return !row.empty()&&std::all_of(row.begin(),row.end(),[&](uint8_t v){return v==row.front();});}
inline uint8_t magnitude(uint8_t v){int n=int(int8_t(v));return uint8_t(n<0?-n:n);}
inline uint64_t signCount(const Bytes& row){return std::count_if(row.begin(),row.end(),[](uint8_t v){return v!=0;});}
inline constexpr std::array<unsigned,4> repeatLengths={4,8,12,32};
inline Bytes typeTokens(const Bytes& row){
 Bytes tokens;tokens.reserve(row.size());
 for(size_t i=0;i<row.size();){
  uint8_t v=row[i];size_t end=i+1;while(end<row.size()&&row[end]==v)++end;
  tokens.push_back(v);size_t repeat=end-i-1;
  // Repeat the last explicit type, using format-defined lengths.
  for(int j=3;j>=0;--j)while(repeat>=repeatLengths[j]){tokens.push_back(uint8_t(12+j));repeat-=repeatLengths[j];}
  while(repeat){tokens.push_back(v);--repeat;}
  i=end;
 }
 return tokens;
}
inline uint64_t tokenCost(const Plan& p,const Bytes& row){uint64_t n=0;for(auto sym:row)n+=p.length(sym);return n;}
struct TypePlan{Plan plan=identity();std::vector<Bytes> tokens;};
inline TypePlan planTypes(const std::vector<Bytes>& rows){
 TypePlan result;Hist literal{},run{};result.tokens.reserve(rows.size());
 for(const auto& row:rows){
  if(uniform(row)){result.tokens.emplace_back();continue;}
  auto tokens=typeTokens(row);for(auto v:row)++literal[v];for(auto v:tokens)++run[v];
  result.tokens.push_back(std::move(tokens));
 }
 auto a=choose(literal),b=choose(run);
 result.plan=a.cost<=b.cost?a:b;return result;
}
inline Plan planMotion(const std::vector<Bytes>& rows){
 Hist hist{};for(const auto& row:rows)if(!uniform(row))for(auto v:row)++hist[magnitude(v)];
 return choose(hist);
}
inline void writeTypes(BitWriter& out,const Bytes& row,const Bytes& tokens,const Plan& plan,bool compact){
 const bool same=uniform(row);
 out.put(same,1);
 if(same){out.put(row.front(),4);return;}
 const auto& chosen=compact&&tokenCost(plan,tokens)<tokenCost(plan,row)?tokens:row;
 for(auto v:chosen)plan.emit(out,v);
}
inline void writeMotion(BitWriter& out,const Bytes& row,unsigned countBits,const Plan& plan,bool compact){
 out.put(row.size(),countBits);const bool same=compact&&uniform(row);out.put(same,1);
 if(same){const auto v=row.front();out.put(magnitude(v),4);if(v)out.put(int8_t(v)<0,1);return;}
 for(auto v:row){plan.emit(out,magnitude(v));if(v)out.put(int8_t(v)<0,1);}
}
} // namespace bundle
