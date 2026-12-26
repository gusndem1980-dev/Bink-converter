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
 private lateinit var fps: EditText
 private lateinit var mode: Spinner
 private lateinit var target: EditText
 private lateinit var targetLabel: TextView
 private lateinit var vq: SeekBar
 private lateinit var aq: SeekBar
 private lateinit var audio: CheckBox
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
  label("Bink Converter — Android preview")
  pick=button("Select MP4") { startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply { type="video/mp4"; addCategory(Intent.CATEGORY_OPENABLE) },101) }
  label("Output FPS (1–60)")
  fps=EditText(this).apply { inputType=2; setText("30"); panel.addView(this) }
  label("Video encoding mode")
  mode=Spinner(this).apply { adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,arrayOf("Quality","Video bitrate (kbps)","Target file size (MB, approximate)","Lossless (very large output)")); panel.addView(this) }
  targetLabel=label("Target video bitrate (kbps)")
  target=EditText(this).apply { inputType=8194; setText("5000"); panel.addView(this) }
  vq=slider("Video quality",50); aq=slider("Audio quality",100)
  audio=CheckBox(this).apply { text="Include audio (44.1 kHz stereo)"; isChecked=true; panel.addView(this) }
  convert=button("Convert to BIK") { startConversion() }
  cancel=button("Cancel") { cancelled.set(true); if(stage in 2..3) runCatching { NativeBridge.cancel() }; status.text="Cancelling…" }
  export=button("Export BIK") { startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply { type="application/octet-stream"; addCategory(Intent.CATEGORY_OPENABLE); putExtra(Intent.EXTRA_TITLE,"converted.bik") },102) }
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
 private fun controls(){ pick.isEnabled=!busy; convert.isEnabled=!busy && input!=null; cancel.isEnabled=busy && stage!=4; export.isEnabled=!busy && ready!=null; fps.isEnabled=!busy; mode.isEnabled=!busy; target.isEnabled=!busy && mode.selectedItemPosition in 1..2; target.visibility=if(mode.selectedItemPosition in 1..2)android.view.View.VISIBLE else android.view.View.GONE; targetLabel.visibility=target.visibility; vq.isEnabled=!busy && mode.selectedItemPosition==0; aq.isEnabled=!busy; audio.isEnabled=!busy }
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
  val q=vq.progress; val a=aq.progress; val withAudio=audio.isChecked
  ready?.parentFile?.deleteRecursively(); ready=null; cancelled.set(false); busy=true; stage=1; controls()
  worker.execute {
   var dir:File?=null; var result:File?=null
   val message=try {
    val work=java.nio.file.Files.createTempDirectory(cacheDir.toPath(),"bink-").toFile(); dir=work
    val source=Mp4Source(this,uri); val info=source.inspect(); val t=info.video
    val w=requireNotNull(t.width); val h=requireNotNull(t.height); val duration=requireNotNull(t.durationUs){"Unknown duration"}
    require(w in 16..1920 && w%16==0 && h in 2..1080 && h%2==0 && duration in 1..3600000000L){"Unsupported dimensions or duration: width must be multiple of 16, height even"}
    val rawBytes=w.toLong()*h*3/2*((duration*rate+999999)/1000000+2)
    require(work.usableSpace>rawBytes*2+64L*1024*1024){"Insufficient temporary storage"}
    val yuv=File(work,"video.yuv"); val pcm=File(work,"audio.pcm"); val video=File(work,"video.bik"); val output=File(work,"output.bik")
    update("Decoding video…",5)
    val decoded=VideoDecoder().decode(source,t,yuv,rate){cancelled.get()}
    val track=info.audio?.takeIf { withAudio }
    if(track!=null){update("Decoding audio…",25); AudioDecoder().decode(source,track,decoded,pcm){cancelled.get()}}
    stage=2; update("Encoding Bink video…",35)
    val seconds=decoded.frames.toDouble()/rate
    val option=when(selectedMode){
     1 -> "kbps=${requireNotNull(requested).toInt()}"
     2 -> {
      val audioReserve=if(track!=null) 1411.2 else 0.0
      val kbps=requireNotNull(requested)*8000/seconds-audioReserve
      require(kbps in 1.0..1000000.0){"Target too small or large for duration and audio reserve"}
      "kbps=${kbps.toInt()}"
     }
     3 -> "q=100"
     else -> "q=${q.coerceAtMost(99)}"
    }
    native(false,arrayOf("encode",yuv.path,video.path,decoded.width.toString(),decoded.height.toString(),rate.toString(),"1","60",option)); yuv.delete()
    if(track!=null){stage=3;update("Encoding Bink audio…",85);native(true,arrayOf(video.path,pcm.path,output.path,"44100","2",a.toString()));pcm.delete();video.delete()}
    else check(video.renameTo(output)){"Cannot finalize video"}
    checkCancel(); check(output.length()>44); result=output; "Conversion complete: ${output.length()} bytes. Export BIK to save."
   } catch(e:CancellationException){"Conversion cancelled"} catch(e:Exception){"Conversion failed: ${e.message}"} catch(e:LinkageError){"Native library unavailable: ${e.message}"}
   finally { if(result==null)dir?.deleteRecursively() }
   val completed=result
   runOnUiThread { if(isDestroyed){completed?.parentFile?.deleteRecursively()} else {ready=completed;busy=false;stage=0;status.text=message;progress.progress=if(completed!=null)100 else 0;controls()} }
  }
 }
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
  super.onActivityResult(requestCode,resultCode,data); if(resultCode!=RESULT_OK)return; val uri=data?.data?:return
  if(requestCode==101){input=uri;status.text="MP4 selected. Set quality and FPS.";controls()}
  if(requestCode==102){val file=ready?:return;busy=true;stage=4;controls();worker.execute {
   val message=runCatching { requireNotNull(contentResolver.openOutputStream(uri,"wt")).use { out->file.inputStream().use { it.copyTo(out) } }; "Export complete" }.getOrElse { "Export failed; destination may be incomplete: ${it.message}" }
   runOnUiThread {if(!isDestroyed){busy=false;stage=0;status.text=message;controls()}}
  }}
 }
 override fun onDestroy(){cancelled.set(true);if(stage in 2..3)runCatching { NativeBridge.cancel() };handler.removeCallbacks(tick);worker.shutdownNow();if(!busy)ready?.parentFile?.deleteRecursively();super.onDestroy()}
}
