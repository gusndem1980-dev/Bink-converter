package com.gusndem.binkconverter

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.*
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.CancellationException
import kotlin.math.pow

class MainActivity : Activity() {
 private val worker = Executors.newSingleThreadExecutor()
 private val cancelled = AtomicBoolean(false)
 private val handler = Handler(Looper.getMainLooper())
 @Volatile private var stage = 0
 private var busy = false
 private var input: Uri? = null
 private var ready: File? = null
 private lateinit var status: TextView
 private lateinit var pick: Button
 private lateinit var convert: Button
 private lateinit var cancel: Button
 private lateinit var export: Button
 private lateinit var exportProfile: Button
 private lateinit var profiling: CheckBox
 private lateinit var compactBundles: CheckBox
 private lateinit var intraRefine: CheckBox
 private lateinit var fps: EditText
 private lateinit var mode: Spinner
 private lateinit var target: EditText
 private lateinit var targetLabel: TextView
 private lateinit var vq: SeekBar
 private lateinit var aq: SeekBar
 private lateinit var audio: CheckBox
  private lateinit var experimentalInter: CheckBox
 private lateinit var progress: ProgressBar
 private val tick = object : Runnable {
  override fun run() {
   if (busy && stage in 2..3) {
    val p = runCatching { NativeBridge.progress() }.getOrDefault(0).coerceIn(0,100)
    progress.progress = if(stage==2) 35+p*50/100 else 85+p*14/100
    if(cancelled.get()) runCatching { NativeBridge.cancel() }
   }
   handler.postDelayed(this,200)
  }
 }
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  val panel = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(32,48,32,32) }
  fun label(s:String)=TextView(this).apply { text=s; panel.addView(this) }
  fun button(s:String, action:()->Unit)=Button(this).apply { text=s; setOnClickListener { action() }; panel.addView(this) }
  fun slider(s:String, initial:Int):SeekBar {
   val l=label("$s: $initial")
   return SeekBar(this).apply { max=100; progress=initial; panel.addView(this); setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener {
    override fun onProgressChanged(b:SeekBar?, p:Int, user:Boolean){l.text="$s: $p"}
    override fun onStartTrackingTouch(b:SeekBar?){}; override fun onStopTrackingTouch(b:SeekBar?){}
   }) }
  }
  label("Bink Converter — M2.4.2 preview")
  pick=button("Select MP4") { startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply { type="video/mp4"; addCategory(Intent.CATEGORY_OPENABLE) },101) }
  label("Output FPS (1–60)")
  fps=EditText(this).apply { inputType=2; setText("30"); panel.addView(this) }
  label("Video encoding mode")
  mode=Spinner(this).apply { adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,arrayOf("Quality","Video bitrate (kbps)","Target file size (MB, approximate)","Lossless (very large output)")); panel.addView(this) }
  targetLabel=label("Target video bitrate (kbps)")
  target=EditText(this).apply { inputType=8194; setText("5000"); panel.addView(this) }
  vq=slider("Video quality",50); aq=slider("Audio quality",100)
  experimentalInter=CheckBox(this).apply { text="Experimental Motion Inter DCT (test)"; isChecked=false; panel.addView(this) }
  compactBundles=CheckBox(this).apply { text="Experimental Bundle Compression (test)"; isChecked=false; panel.addView(this) }
  intraRefine=CheckBox(this).apply { text="Experimental Intra AC Refinement (test)"; isChecked=false; panel.addView(this) }
  profiling=CheckBox(this).apply { text="Compression profiling (CSV)"; isChecked=false; panel.addView(this) }
   audio=CheckBox(this).apply { text="Include audio (44.1 kHz stereo)"; isChecked=true; panel.addView(this) }
  convert=button("Convert to BIK") { startConversion() }
  cancel=button("Cancel") { cancelled.set(true); if(stage in 2..3) runCatching { NativeBridge.cancel() }; status.text="Cancelling…" }
  export=button("Export BIK") { startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply { type="application/octet-stream"; addCategory(Intent.CATEGORY_OPENABLE); putExtra(Intent.EXTRA_TITLE,"converted.bik") },102) }
  exportProfile=button("Export profile CSV") { startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply { type="text/csv"; addCategory(Intent.CATEGORY_OPENABLE); putExtra(Intent.EXTRA_TITLE,"compression-profile.csv") },103) }
  progress=ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply { max=100; panel.addView(this) }
  status=label("Select an MP4 to begin.")
  mode.onItemSelectedListener=object:AdapterView.OnItemSelectedListener {
   override fun onNothingSelected(parent:AdapterView<*>?){}
   override fun onItemSelected(parent:AdapterView<*>?,view:android.view.View?,position:Int,id:Long){
    targetLabel.text=if(position==2)"Approximate total size (decimal MB)" else "Target video bitrate (kbps)"
    target.setText(if(position==2)"7" else "5000")
    controls()
   }
  }
  setContentView(ScrollView(this).apply { addView(panel) }); controls(); handler.post(tick)
 }
 private fun controls(){ pick.isEnabled=!busy; convert.isEnabled=!busy && input!=null; cancel.isEnabled=busy && stage!=4; export.isEnabled=!busy && ready!=null; exportProfile.isEnabled=!busy && ready?.parentFile?.let { File(it,"profile.csv").isFile }==true; profiling.isEnabled=!busy; compactBundles.isEnabled=!busy; intraRefine.isEnabled=!busy && mode.selectedItemPosition!=3; fps.isEnabled=!busy; mode.isEnabled=!busy; target.isEnabled=!busy && mode.selectedItemPosition in 1..2; target.visibility=if(mode.selectedItemPosition in 1..2)android.view.View.VISIBLE else android.view.View.GONE; targetLabel.visibility=target.visibility; experimentalInter.visibility=target.visibility; experimentalInter.isEnabled=!busy && mode.selectedItemPosition in 1..2; vq.isEnabled=!busy && mode.selectedItemPosition==0; aq.isEnabled=!busy; audio.isEnabled=!busy }
 private fun checkCancel(){ if(cancelled.get() || Thread.currentThread().isInterrupted) throw CancellationException() }
 private fun update(s:String,p:Int){runOnUiThread { if(!isDestroyed){status.text=s; progress.progress=p} }}
 private fun native(isAudio:Boolean,args:Array<String>){checkCancel(); val rc=NativeBridge.run(isAudio,args); checkCancel(); check(rc==0){"Native encoder failed ($rc)"} }
 private fun startConversion(confirmedLossless:Boolean=false){
  val uri=input?:return; val rate=fps.text.toString().toIntOrNull()
  if(rate==null || rate !in 1..60){status.text="FPS must be 1–60";return}
  val selectedMode=mode.selectedItemPosition; val requested=target.text.toString().toDoubleOrNull()
  if(selectedMode in 1..2 && (requested==null || !requested.isFinite() || requested<=0 || requested>1000000 || (selectedMode==1 && requested<1))){status.text="Invalid target";return}
  if(selectedMode==3 && !confirmedLossless){
   android.app.AlertDialog.Builder(this).setTitle("Lossless video").setMessage("Output can be several gigabytes, especially at 1080p60. Continue?").setNegativeButton("Cancel",null).setPositiveButton("Convert"){_,_->startConversion(true)}.show()
   return
  }
  if(selectedMode==2 && requireNotNull(requested)*1000000>4294967295.0){status.text="Target exceeds the Bink 32-bit file limit";return}
  val q=vq.progress; val a=aq.progress; val withAudio=audio.isChecked
  val withProfile=profiling.isChecked
  val withBundles=compactBundles.isChecked
  val withRefine=selectedMode!=3 && (selectedMode!=0 || q<100) && intraRefine.isChecked
  val useInter=selectedMode in 1..2 && experimentalInter.isChecked
  ready?.parentFile?.deleteRecursively(); ready=null; cancelled.set(false); busy=true; stage=1; controls()
  worker.execute {
   val startedAt=android.os.SystemClock.elapsedRealtime()
   var dir:File?=null; var result:File?=null
   val message=try {
    val work=java.nio.file.Files.createTempDirectory(cacheDir.toPath(),"bink-").toFile(); dir=work
    val source=Mp4Source(this,uri); val info=source.inspect(); val t=info.video
    val w=requireNotNull(t.width); val h=requireNotNull(t.height); val duration=requireNotNull(t.durationUs){"Unknown duration"}
    require(w in 16..1920 && w%16==0 && h in 2..1080 && h%2==0 && duration in 1..3600000000L){"Unsupported dimensions or duration: width must be multiple of 16, height even"}
    val rawBytes=w.toLong()*h*3/2*((duration*rate+999999)/1000000+2)
    require(work.usableSpace>rawBytes*2+64L*1024*1024){"Insufficient temporary storage"}
    val yuv=File(work,"video.yuv"); val pcm=File(work,"audio.pcm"); val video=File(work,"video.bik"); val output=File(work,"output.bik")
    val videoDecodeStarted=android.os.SystemClock.elapsedRealtime()
    update("Decoding video…",5)
    val decoded=VideoDecoder().decode(source,t,yuv,rate){cancelled.get()}
    val videoDecodeMs=android.os.SystemClock.elapsedRealtime()-videoDecodeStarted
    val track=info.audio?.takeIf { withAudio }
    val audioDecodeStarted=android.os.SystemClock.elapsedRealtime()
    if(track!=null){update("Decoding audio…",25); AudioDecoder().decode(source,track,decoded,pcm){cancelled.get()}}
    val audioDecodeMs=if(track!=null)android.os.SystemClock.elapsedRealtime()-audioDecodeStarted else 0L
    val seconds=decoded.frames.toDouble()/rate
    val controlled=selectedMode in 1..2
    val bytesRequested=when(selectedMode){
     1 -> requireNotNull(requested)*1000*seconds/8
     2 -> requireNotNull(requested)*1000000
     else -> 0.0
    }
    if(controlled) require(bytesRequested in (44.0+4.0*(decoded.frames+1))..4294967295.0){"Target outside Bink container limits"}
    // The first pass estimates audio overhead; the retry uses the measured mux overhead.
    val estimatedAudio=if(track!=null) minOf(1411.2*1000*seconds/8,bytesRequested*0.5) else 0.0
    var requestedVideoBytes=if(selectedMode==2) bytesRequested-estimatedAudio else bytesRequested
    fun kbps(bytes:Double)=(bytes*8/seconds/1000).coerceIn(1.0,1000000.0).toInt()
    var currentKbps=kbps(requestedVideoBytes)
    var bestError=Double.POSITIVE_INFINITY
    var bestVideoBytes=0L
     var bestInterBlocks=0L
     var bestInterAC=0L
     var bestInterMotion=0L
    var retryFailed=false
    var retryLimited=false
    var attempts=0
    var bestPass=0; var bestNativeVideoMs=0L; var bestNativeAudioMs=0L
    for(pass in 1..(if(controlled) 2 else 1)){
     checkCancel()
     attempts=pass
     val trial=File(work,"trial-$pass.bik")
     val trialProfile=File(work,"trial-$pass.csv")
     try {
     val option=when(selectedMode){
      1,2 -> if(useInter) "motion-kbps=$currentKbps" else "kbps=$currentKbps"
      3 -> "q=100"
      else -> "q=${q.coerceAtMost(99)}"
     }
     stage=2; update(if(controlled)"Encoding Bink video — pass $pass/2 ($currentKbps kbps)…" else "Encoding Bink video…",35)
     val videoArgs=arrayOf("encode",yuv.path,video.path,decoded.width.toString(),decoded.height.toString(),rate.toString(),"1","60",(if(withRefine)"refine-" else "")+(if(withBundles)"bundle-" else "")+option)
     val nativeVideoStarted=android.os.SystemClock.elapsedRealtime()
     native(false,if(withProfile)videoArgs+trialProfile.path else videoArgs)
     val nativeVideoMs=android.os.SystemClock.elapsedRealtime()-nativeVideoStarted
     if(withProfile)check(trialProfile.isFile && trialProfile.length()>0){"Profile not written"}
     val videoBytes=video.length()
     val rateFlags=if(controlled)NativeBridge.rateFlags() else 0
      val trialInterBlocks=if(useInter)NativeBridge.interBlocks() else 0L
      val trialInterAC=if(useInter)NativeBridge.interAcBlocks() else 0L
      val trialInterMotion=if(useInter)NativeBridge.interMotionBlocks() else 0L
     if(!controlled)yuv.delete()
     val nativeAudioStarted=android.os.SystemClock.elapsedRealtime()
     if(track!=null){
      stage=3;update(if(controlled)"Encoding Bink audio — pass $pass…" else "Encoding Bink audio…",85)
      native(true,arrayOf(video.path,pcm.path,trial.path,"44100","2",a.toString()))
      check(video.delete()){"Cannot clean temporary video"}
     } else check(video.renameTo(trial)){"Cannot finalize video"}
     val nativeAudioMs=if(track!=null)android.os.SystemClock.elapsedRealtime()-nativeAudioStarted else 0L
     checkCancel(); check(trial.length()>44)
     val actual=if(selectedMode==1)videoBytes else trial.length()
     val error=if(controlled)kotlin.math.abs(actual/bytesRequested-1) else 0.0
     val measuredAudio=trial.length()-videoBytes
     if(error<bestError){
      java.nio.file.Files.move(trial.toPath(),output.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING)
      bestVideoBytes=videoBytes; bestError=error
      bestPass=pass; bestNativeVideoMs=nativeVideoMs; bestNativeAudioMs=nativeAudioMs
       bestInterBlocks=trialInterBlocks; bestInterAC=trialInterAC; bestInterMotion=trialInterMotion
     } else check(trial.delete()){"Cannot clean trial"}
     if(!controlled || error<=0.08 || pass==2)break
     requestedVideoBytes=if(selectedMode==2)bytesRequested-measuredAudio else bytesRequested
     if(requestedVideoBytes<=44.0+4.0*(decoded.frames+1))break
     // A pass spent at least 90% of its frames AND payload at a bound.
     // Retrying farther in the same direction is unlikely to improve enough.
     if(((rateFlags and 1)!=0 && requestedVideoBytes<videoBytes) || ((rateFlags and 2)!=0 && requestedVideoBytes>videoBytes)){
      retryLimited=true; break
     }
     // Correct the rate using measured video size, bounded to avoid extreme jumps.
     val factor=(requestedVideoBytes/videoBytes).coerceIn(0.25,4.0).pow(1.5).coerceIn(0.5,2.0)
     val next=(currentKbps*factor).coerceIn(1.0,1000000.0).toInt()
     if(next==currentKbps)break
     currentKbps=next
     } catch(e:CancellationException){throw e} catch(e:Exception){
      checkCancel()
      if(pass==1 || !output.exists())throw e
      retryFailed=true
      video.delete();File(video.path+".partial").delete();trial.delete();File(trial.path+".partial").delete()
      break
     }
    }
    yuv.delete();pcm.delete()
    checkCancel(); check(output.length()>44)
    if(withProfile){
     val report=File(work,"trial-$bestPass.csv")
     report.appendText("\n# selected_pass=$bestPass\n# attempted_passes=$attempts\n# video_decode_ms=$videoDecodeMs\n# audio_decode_ms=$audioDecodeMs\n# selected_native_video_ms=$bestNativeVideoMs\n# selected_audio_mux_ms=$bestNativeAudioMs\n# total_elapsed_ms=${android.os.SystemClock.elapsedRealtime()-startedAt}\n# video_bytes=$bestVideoBytes\n# output_bytes=${output.length()}\n# encoding_mode=$selectedMode\n# requested_target=${if(controlled)requested else 0}\n# motion_inter=$useInter\n# compact_bundles=$withBundles\n# intra_refine=$withRefine\n# audio_quality=$a\n# audio_present=${track!=null}\n")
     check(report.renameTo(File(work,"profile.csv"))){"Cannot finalize profile"}
     for(i in 1..attempts){File(work,"trial-$i.csv").delete();File(work,"trial-$i.csv.partial").delete()}
    }
    checkCancel(); result=output
    val videoKbps=bestVideoBytes*8.0/seconds/1000
    val totalMB=output.length()/1000000.0
    val details=String.format(java.util.Locale.US,"%.2f MB | Video %.0f kbps | %d fps",totalMB,videoKbps,rate)
    val targetInfo=when(selectedMode){
     1 -> String.format(java.util.Locale.US,"\nTarget: %.0f kbps | Deviation: %+.1f%%",requested,100*(bestVideoBytes/bytesRequested-1))
     2 -> String.format(java.util.Locale.US,"\nTarget: %.2f MB | Deviation: %+.1f%%",requested,100*(output.length()/bytesRequested-1))
     else -> ""
    }
    val warning=when {
     retryFailed -> "\nRetry failed. Best completed output retained."
     retryLimited -> if(useInter) "\nTarget not reached; experimental rate limit saturated. Retry skipped." else "\nTarget not reached; stable rate limit saturated. Retry skipped."
     controlled && bestError>0.08 -> "\nTarget not reached (8% tolerance). Try another bitrate/size."
     else -> ""
    }
    val elapsed=(android.os.SystemClock.elapsedRealtime()-startedAt)/1000
    val timing=String.format(java.util.Locale.US,"\nTime: %d:%02d | Passes: %d",elapsed/60,elapsed%60,attempts)
    val interInfo=if(useInter) "\nInter DCT (test): $bestInterBlocks blocks | AC: $bestInterAC\nMotion residual: $bestInterMotion blocks" else ""
    val bundleInfo=if(withBundles)"\nBundle compression (test): ON" else ""
    val refineInfo=if(withRefine)"\nIntra AC refinement (test): ON" else ""
    "Conversion complete: $details$targetInfo$warning$timing$interInfo$bundleInfo$refineInfo\nExport BIK to save.${if(withProfile)"\nExport profile CSV to inspect compression." else ""}"
   } catch(e:CancellationException){"Conversion cancelled"} catch(e:Exception){"Conversion failed: ${e.message}"} catch(e:LinkageError){"Native library unavailable: ${e.message}"}
   finally { if(result==null)dir?.deleteRecursively() }
   val completed=result
   runOnUiThread { if(isDestroyed){completed?.parentFile?.deleteRecursively()} else {ready=completed;busy=false;stage=0;status.text=message;progress.progress=if(completed!=null)100 else 0;controls()} }
  }
 }
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
  super.onActivityResult(requestCode,resultCode,data); if(resultCode!=RESULT_OK)return; val uri=data?.data?:return
  if(requestCode==101){input=uri;status.text="MP4 selected. Set quality and FPS.";controls()}
  if(requestCode==102 || requestCode==103){val bik=ready?:return;val file=if(requestCode==103)File(bik.parentFile,"profile.csv") else bik;if(!file.isFile)return;busy=true;stage=4;controls();worker.execute {
   val message=runCatching { requireNotNull(contentResolver.openOutputStream(uri,"wt")).use { out->file.inputStream().use { it.copyTo(out) } }; "Export complete" }.getOrElse { "Export failed; destination may be incomplete: ${it.message}" }
   runOnUiThread {if(!isDestroyed){busy=false;stage=0;status.text=message;controls()}}
  }}
 }
 override fun onDestroy(){cancelled.set(true);if(stage in 2..3)runCatching { NativeBridge.cancel() };handler.removeCallbacks(tick);worker.shutdownNow();if(!busy)ready?.parentFile?.deleteRecursively();super.onDestroy()}
}
