#include <jni.h>
#include <cstdint>
#include <atomic>
#include <cstdlib>
#include <chrono>
#include <cstdio>
#include <mutex>
#include <string>
#include <vector>
#include <stdexcept>
#include "control.hpp"
int bink_video_main(int,char**);
int bink_video_rate_flags();
void bink_video_rate_stats(uint64_t*);
uint64_t bink_video_inter_blocks();
uint64_t bink_video_inter_ac_blocks();
uint64_t bink_video_inter_motion_blocks();
int bink_audio_main(int,char**);
static std::mutex gate;
static std::atomic<bool> cancelled{false};
static std::atomic<int> progress{0};
void bink_checkpoint(unsigned done,unsigned total){if(cancelled.load())throw std::runtime_error("cancelled");progress.store(total?int(100ull*done/total):0);}
extern "C" JNIEXPORT jint JNICALL Java_com_gusndem_binkconverter_NativeBridge_run(JNIEnv* e,jobject,jboolean audio,jobjectArray args){
 std::unique_lock<std::mutex> lock(gate,std::try_to_lock);if(!lock.owns_lock())return 2;
 cancelled=false;progress=0;std::vector<std::string> strings{audio?"audio":"video"};
 if(!args)return 1;for(jsize i=0;i<e->GetArrayLength(args);++i){auto s=(jstring)e->GetObjectArrayElement(args,i);if(!s)return 1;const char* p=e->GetStringUTFChars(s,nullptr);if(!p)return 1;strings.emplace_back(p);e->ReleaseStringUTFChars(s,p);e->DeleteLocalRef(s);}
 std::vector<char*> argv;for(auto& s:strings)argv.push_back(s.data());if(!audio && (setenv("BINK_FAST_DCT","1",1)!=0 || setenv("BINK_PARALLEL_PLANES","1",1)!=0 || setenv("BINK_TEMPORAL","1",1)!=0))return 1;
 auto started=std::chrono::steady_clock::now();
 int rc=audio?bink_audio_main(argv.size(),argv.data()):bink_video_main(argv.size(),argv.data());
 auto elapsed=std::chrono::duration_cast<std::chrono::milliseconds>(std::chrono::steady_clock::now()-started).count();
 std::fprintf(stderr,"Bink %s stage: %lld ms, rc=%d\n",audio?"audio":"video",static_cast<long long>(elapsed),rc);if(rc==0)progress=100;return rc==0?0:cancelled.load()?130:rc;
}
extern "C" JNIEXPORT void JNICALL Java_com_gusndem_binkconverter_NativeBridge_cancel(JNIEnv*,jobject){cancelled=true;}
extern "C" JNIEXPORT jint JNICALL Java_com_gusndem_binkconverter_NativeBridge_progress(JNIEnv*,jobject){return progress.load();}

extern "C" JNIEXPORT jint JNICALL Java_com_gusndem_binkconverter_NativeBridge_rateFlags(JNIEnv*,jobject){return bink_video_rate_flags();}

extern "C" JNIEXPORT jlong JNICALL Java_com_gusndem_binkconverter_NativeBridge_interBlocks(JNIEnv*,jobject){return static_cast<jlong>(bink_video_inter_blocks());}
extern "C" JNIEXPORT jlong JNICALL Java_com_gusndem_binkconverter_NativeBridge_interAcBlocks(JNIEnv*,jobject){return static_cast<jlong>(bink_video_inter_ac_blocks());}

extern "C" JNIEXPORT jlong JNICALL Java_com_gusndem_binkconverter_NativeBridge_interMotionBlocks(JNIEnv*,jobject){return static_cast<jlong>(bink_video_inter_motion_blocks());}

extern "C" JNIEXPORT jlongArray JNICALL Java_com_gusndem_binkconverter_NativeBridge_rateStats(JNIEnv* e,jobject){
 uint64_t native[9]{};bink_video_rate_stats(native);jlong values[9];for(unsigned i=0;i<9;++i)values[i]=static_cast<jlong>(native[i]);
 auto result=e->NewLongArray(9);if(result)e->SetLongArrayRegion(result,0,9,values);return result;
}
