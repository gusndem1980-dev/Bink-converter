#include "bundle.hpp"
#include <cassert>
#include <iostream>
#include <random>
using namespace bundle;

static Plan readHeader(BitReader& in){
 unsigned tree=in.get(4);if(!tree)return identity();
 assert(in.get(1)==1);unsigned n=in.get(3)+1;
 Plan p;p.tree=tree;p.prefix=n;unsigned used=0,k=0;
 for(;k<n;++k){auto v=in.get(4);assert(!(used&(1u<<v)));used|=1u<<v;p.symbol[k]=v;}
 for(unsigned v=0;v<16;++v)if(!(used&(1u<<v)))p.symbol[k++]=v;
 auto codes=shape(tree);
 for(unsigned i=0;i<16;++i)p.code[p.symbol[i]]=codes[i];
 return p;
}
static uint8_t readSymbol(BitReader& in,const Plan& plan){
 unsigned bits=0;
 for(unsigned l=1;l<=7;++l){
  bits|=in.get(1)<<(l-1);
  for(unsigned v=0;v<16;++v)if(plan.code[v].len==l&&plan.code[v].bits==bits)return v;
 }
 throw std::runtime_error("invalid prefix");
}
int main(){
 // A complete prefix tree, with no collision, for every format shape.
 for(unsigned t=0;t<16;++t){
  auto c=shape(t);unsigned kraft=0;
  for(unsigned i=0;i<16;++i){
   assert(c[i].len&&c[i].len<=7&&c[i].bits<(1u<<c[i].len));
   kraft+=1u<<(7-c[i].len);
   for(unsigned j=0;j<16;++j)if(i!=j&&c[i].len<=c[j].len)
    assert((c[j].bits&((1u<<c[i].len)-1))!=c[i].bits);
  }
  assert(kraft==128);
 }
 std::mt19937 rng(241);
 std::vector<Bytes> types,motion;
 for(unsigned i=0;i<400;++i){
  Bytes a,b;const unsigned len=1+rng()%240;
  while(a.size()<len){
   unsigned n=std::min<unsigned>(len-a.size(),1+rng()%70);
   a.insert(a.end(),n,uint8_t(rng()%10));
  }
  for(unsigned j=0;j<len;++j)b.push_back(uint8_t(int8_t(i%3==0?-4:int(rng()%31)-15)));
  types.push_back(a);motion.push_back(b);
 }
 auto tp=planTypes(types);auto mp=planMotion(motion);
 BitWriter out;tp.plan.header(out);mp.header(out);
 for(unsigned i=0;i<types.size();++i){writeTypes(out,types[i],tp.tokens[i],tp.plan,true);writeMotion(out,motion[i],10,mp,true);}
 BitReader in(out.bytes());auto tr=readHeader(in),mr=readHeader(in);
 for(unsigned i=0;i<types.size();++i){
  Bytes a,b;
  if(in.get(1))a.assign(types[i].size(),in.get(4));
  else{
   uint8_t last=0;
   while(a.size()<types[i].size()){
    auto s=readSymbol(in,tr);
    if(s<12){last=s;a.push_back(s);}else a.insert(a.end(),repeatLengths[s-12],last);
   }
  }
  assert(a==types[i]);unsigned n=in.get(10);assert(n==motion[i].size());
  auto signedValue=[&](unsigned m){return uint8_t(int8_t(m&&in.get(1)?-int(m):int(m)));};
  if(in.get(1)){auto v=signedValue(in.get(4));b.assign(n,v);}
  else while(b.size()<n)b.push_back(signedValue(readSymbol(in,mr)));
  assert(b==motion[i]);
 }
 std::cout<<"16 BIKi tree shapes, 400 type/RLE and signed motion rows passed\n";
}
