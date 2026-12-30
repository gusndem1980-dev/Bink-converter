#pragma once
#include <cstdint>
#include <vector>
#include <stdexcept>
#include <cstddef>
class BitWriter {
 std::vector<uint8_t> data_; size_t bits_=0;
public:
 void put(uint32_t value,unsigned n){
  if(n>32 || (n<32 && (value>>n))) throw std::invalid_argument("invalid bit field");
  while(n>0){
   const unsigned offset=unsigned(bits_&7);
   if(offset==0)data_.push_back(0);
   const unsigned chunk=n<(8-offset)?n:(8-offset);
   const uint32_t mask=(1u<<chunk)-1u;
   data_.back()|=uint8_t((value&mask)<<offset);
   value>>=chunk;
   bits_+=chunk;
   n-=chunk;
  }
 }
 void align32(){put(0,unsigned((32-bits_%32)%32));}
 size_t size_bits() const{return bits_;}
 const std::vector<uint8_t>& bytes() const{return data_;}
};
class BitReader {
 const std::vector<uint8_t>& data_; size_t pos_=0;
public:
 explicit BitReader(const std::vector<uint8_t>& d):data_(d){}
 uint32_t get(unsigned n){if(n>32||n>data_.size()*8-pos_)throw std::out_of_range("bitstream exhausted");uint32_t v=0;for(unsigned i=0;i<n;++i,++pos_)v|=uint32_t((data_[pos_/8]>>(pos_%8))&1u)<<i;return v;}
};
