#!/usr/bin/env python3
import argparse, json, os, subprocess, tempfile, shutil, struct, signal, time, re
from pathlib import Path
from fractions import Fraction
p=argparse.ArgumentParser(); p.add_argument('input',type=Path); p.add_argument('output',type=Path); p.add_argument('--video-quality',type=int,default=50); p.add_argument('--audio-quality',type=int,default=100); p.add_argument('--no-audio',action='store_true'); p.add_argument('--fps',type=Fraction); p.add_argument('--video-engine',default=str(Path(__file__).resolve().parent/'binkvideo')); p.add_argument('--audio-engine',default=str(Path(__file__).resolve().parent/'binkaudio')); g=p.add_mutually_exclusive_group(); g.add_argument("--video-bitrate",type=int,metavar="KBPS"); g.add_argument("--target-bytes",type=int); p.add_argument("--size-mode",choices=["fast","precise","hard"],default="precise"); a=p.parse_args()
if not all(0<=q<=100 for q in (a.video_quality,a.audio_quality)): p.error('quality 0..100')
if a.video_bitrate is not None and not 1<=a.video_bitrate<=1000000: p.error("bitrate 1..1000000")
if a.target_bytes is not None and not 1<=a.target_bytes<=2147483647: p.error("invalid target bytes")
if a.output.exists(): p.error('output exists')
meta=json.loads(subprocess.check_output(['ffprobe','-v','error','-show_streams','-of','json',str(a.input.resolve())])); v=next(s for s in meta['streams'] if s['codec_type']=='video'); audio=any(s['codec_type']=='audio' for s in meta['streams']) and not a.no_audio
origin=Fraction(v.get("start_time", "0")) if v.get("start_time", "N/A") != "N/A" else Fraction(0)
# Preserve common input timeline, shifted to first video timestamp.
input_args=["-copyts","-itsoffset",format(-float(origin),".9f"),"-i",a.input.resolve()]
fps=a.fps or Fraction(v['avg_frame_rate']); w,h=v['width'],v['height']; w=w//16*16; h=h//2*2
if not (16<=w<=1920 and 2<=h<=1080 and 0<fps<=60): p.error('unsupported dimensions or fps')
a.output.parent.mkdir(parents=True,exist_ok=True)
env=dict(os.environ); env.update({k:'1' for k in ['BINK_TEMPORAL','BINK_INTER','BINK_INTER_AC','BINK_INTER_MOTION','BINK_FAST_DCT','BINK_PARALLEL_PLANES']}); env.pop('BINK_RECON_DUMP',None)
class Cancelled(Exception): pass

def cancel(signum, frame): raise Cancelled()
signal.signal(signal.SIGINT,cancel)
signal.signal(signal.SIGTERM,cancel)
started=time.monotonic()
last=0.0
def report(percent,stage,**extra):
 global last
 last=max(last,min(99.0,percent))
 print(json.dumps(dict(progress=round(last,2),stage=stage,**extra)),flush=True)
def run(args,stage="decode",lo=0,hi=10,passes=1):
 report(lo,stage)
 begin=time.monotonic(); attempt=0
 child=subprocess.Popen(list(map(str,args)),env=env,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True,start_new_session=True)
 try:
  for line in child.stdout:
   print(line.rstrip(),flush=True)
   m=re.search(r'progress=(\d+)/(\d+)',line)
   if m:
    n,total=map(int,m.groups()); elapsed=max(time.monotonic()-begin,0.001); speed=(attempt*total+n)/elapsed
    report(lo+(hi-lo)*(attempt+n/total)/passes,stage,encoding_fps=round(speed,2),eta_seconds=round((passes*total-attempt*total-n)/speed,1))
   if line.startswith('size_pass='): attempt+=1
  if child.wait(): raise subprocess.CalledProcessError(child.returncode,args)
 finally:
  if child.poll() is None:
   os.killpg(child.pid,signal.SIGTERM)
   try: child.wait(timeout=2)
   except subprocess.TimeoutExpired: os.killpg(child.pid,signal.SIGKILL); child.wait()
  child.stdout.close()
 report(hi,stage)

try:
 with tempfile.TemporaryDirectory(prefix='bink-',dir=a.output.parent) as tmp:
  t=Path(tmp); raw=t/'video.yuv'; pcm=t/'audio.pcm'; silent=t/'silent.bik'; result=t/'result.bik'
  print('1/3 Decode MP4',flush=True); run(['ffmpeg','-v','error','-nostdin',*input_args,'-map','0:v:0','-an','-vf',f'scale={w}:{h},fps={fps.numerator}/{fps.denominator}:start_time=0','-pix_fmt','yuv420p','-f','rawvideo',raw], 'video_decode',0,12)
  if audio: run(['ffmpeg','-v','error','-nostdin',*input_args,'-map','0:a:0','-vn','-af','aresample=44100:async=1:first_pts=0','-ac','2','-ar','44100','-f','s16le',pcm], 'audio_decode',12,20)
  print('2/3 Native video encode',flush=True)
  args=[w,h,fps.numerator,fps.denominator,60]
  if a.target_bytes is not None:
   # Audio overhead is independent of video content for a fixed frame count.
   overhead=0
   if audio:
    probe=t/'probe.bik'; mux=t/'probe-audio.bik'
    # Structural placeholder: mux never decodes video payloads.
    stride=w*h*3//2
    frames,remainder=divmod(raw.stat().st_size,stride)
    if remainder or not 0<frames<=1000000: raise RuntimeError('invalid raw frame count')
    base=44+4*(frames+1); total=base+4*frames
    with probe.open('wb') as f:
     f.write(struct.pack('<4s10I',b'BIKi',total-8,frames,4,frames,w,h,fps.numerator,fps.denominator,0,0))
     for i in range(frames+1): f.write(struct.pack('<I',base+4*i+(1 if i==0 else 0)))
     f.write(bytes(4*frames))
    run([a.audio_engine,probe,pcm,mux,44100,2,a.audio_quality], "audio_budget",20,25)
    overhead=mux.stat().st_size-probe.stat().st_size
    probe.unlink(); mux.unlink()
   budget=a.target_bytes-overhead
   if budget<=0: p.error('target smaller than audio overhead')
   run([a.video_engine,'size',raw,silent,*args,budget,a.size_mode], "video_encode",25,90,1 if a.size_mode=="fast" else 4)
  else:
   mode=f'kbps={a.video_bitrate}' if a.video_bitrate is not None else f'q={a.video_quality}'
   run([a.video_engine,'encode',raw,silent,*args,mode], "video_encode",20,90)
  print('3/3 Native audio mux' if audio else '3/3 Silent output',flush=True)
  if audio: run([a.audio_engine,silent,pcm,result,44100,2,a.audio_quality], "audio_mux",90,99)
  else: result=silent
  actual=result.stat().st_size
  if a.target_bytes is not None:
   print(f'final_bytes={actual} target_bytes={a.target_bytes} deviation_pct={100*(actual/a.target_bytes-1):.2f}',flush=True)
   if a.size_mode=='hard' and actual>a.target_bytes: raise RuntimeError('final size exceeds hard limit')
  os.link(result,a.output)
  print(json.dumps(dict(progress=100,stage="complete",elapsed_seconds=round(time.monotonic()-started,2))),flush=True)
except Cancelled:
 print(json.dumps(dict(stage="cancelled",progress=round(last,2))),flush=True)
 raise SystemExit(130)
