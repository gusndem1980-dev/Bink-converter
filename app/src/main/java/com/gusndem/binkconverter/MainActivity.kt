package com.gusndem.binkconverter

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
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
 private val display = ConversionDisplay()
 private lateinit var resultSummary: TextView
 private lateinit var status: TextView
 private lateinit var pick: Button
 private lateinit var convert: Button
 private lateinit var cancel: Button
 private lateinit var export: Button
 private lateinit var exportProfile: Button
 private lateinit var profiling: CheckBox
 private lateinit var compactBundles: CheckBox
 private lateinit var intraRefine: CheckBox
 private lateinit var intraExactOnly: CheckBox
 private lateinit var actualFeedback: CheckBox
 private lateinit var experimentalEarlyStop: CheckBox
 private lateinit var singlePass: CheckBox
 private lateinit var fps: EditText
 private lateinit var mode: Spinner
 private lateinit var target: EditText
 private lateinit var targetLabel: TextView
 private lateinit var vq: SeekBar
 private lateinit var aq: SeekBar
 private lateinit var audio: CheckBox
  private lateinit var experimentalInter: CheckBox
 private lateinit var progress: ProgressBar
 private lateinit var sourceInfo: TextView
 private lateinit var videoQualityLabel: TextView
 private lateinit var audioQualityLabel: TextView
 private lateinit var advancedToggle: TextView
 private lateinit var advancedContainer: LinearLayout
 private var advancedExpanded = false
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
 private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

 private fun rounded(fill: Int, stroke: Int, radiusDp: Float): GradientDrawable =
  GradientDrawable().apply {
   setColor(fill)
   cornerRadius = dp(radiusDp.toInt()).toFloat()
   setStroke(dp(1), stroke)
  }

 private fun makeText(value: String, size: Float, color: Int, bold: Boolean): TextView =
  TextView(this).apply {
   text = value
   textSize = size
   setTextColor(color)
   typeface = if (bold) Typeface.create("sans-serif", Typeface.BOLD) else Typeface.create("sans-serif", Typeface.NORMAL)
   includeFontPadding = true
  }

 private fun fieldLabel(value: String): TextView =
  makeText(value, 13f, Color.parseColor("#B6C4D4"), true).apply {
   setPadding(dp(1), dp(2), 0, 0)
  }

 private fun matchWrap(): LinearLayout.LayoutParams = LinearLayout.LayoutParams(-1, -2)

 private fun addCard(parent: LinearLayout, heading: String, description: String): LinearLayout {
  val card = LinearLayout(this).apply {
   orientation = LinearLayout.VERTICAL
   setPadding(dp(17), dp(16), dp(17), dp(17))
   background = rounded(Color.parseColor("#192330"), Color.parseColor("#2B3B4E"), 16f)
  }
  parent.addView(card, matchWrap().apply { bottomMargin = dp(13) })
  card.addView(makeText(heading, 12f, Color.parseColor("#8CC7FF"), true))
  card.addView(makeText(description, 12f, Color.parseColor("#91A4BB"), false).apply {
   setPadding(0, dp(5), 0, 0)
  })
  return card
 }

 private fun styleButton(button: Button, fill: Int, textColor: Int, stroke: Int) {
  val shape = rounded(fill, stroke, 12f)
  button.background = RippleDrawable(ColorStateList.valueOf(Color.parseColor("#507BA6")), shape, null)
  button.setTextColor(textColor)
  button.textSize = 14f
  button.typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
  button.isAllCaps = false
  button.minHeight = dp(50)
  button.setPadding(dp(16), dp(10), dp(16), dp(10))
  button.stateListAnimator = null
 }

 private fun makeCheck(label: String): CheckBox =
  CheckBox(this).apply {
   text = label
   textSize = 13f
   setTextColor(Color.parseColor("#D7E1EC"))
   buttonTintList = ColorStateList.valueOf(Color.parseColor("#168BFF"))
   isChecked = false
   setPadding(0, dp(5), 0, dp(5))
  }

 private fun makeSlider(initial: Int): SeekBar =
  SeekBar(this).apply {
   max = 100
   progress = initial
   progressTintList = ColorStateList.valueOf(Color.parseColor("#168BFF"))
   progressBackgroundTintList = ColorStateList.valueOf(Color.parseColor("#34465C"))
   thumbTintList = ColorStateList.valueOf(Color.parseColor("#8CC7FF"))
  }

 private fun displayName(uri: Uri): String {
  return runCatching {
   contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
    if (cursor.moveToFirst()) cursor.getString(0) else null
   }
  }.getOrNull() ?: "MP4 selected"
 }

 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  window.statusBarColor = Color.parseColor("#10151D")
  window.navigationBarColor = Color.parseColor("#10151D")
  window.decorView.systemUiVisibility = 0
  window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

  val scroll = ScrollView(this).apply {
   setBackgroundColor(Color.parseColor("#10151D"))
   isFillViewport = true
   clipToPadding = false
  }
  val panel = LinearLayout(this).apply {
   orientation = LinearLayout.VERTICAL
   setPadding(dp(20), dp(22), dp(20), dp(30))
  }
  scroll.addView(panel, ViewGroup.LayoutParams(-1, -2))

  val header = LinearLayout(this).apply {
   orientation = LinearLayout.HORIZONTAL
   gravity = Gravity.CENTER_VERTICAL
   setPadding(0, 0, 0, dp(22))
  }
  val mark = ImageView(this).apply {
   setImageResource(R.drawable.ic_launcher_foreground)
   scaleType = ImageView.ScaleType.FIT_CENTER
   background = rounded(Color.parseColor("#202A38"), Color.parseColor("#34465C"), 14f)
   setPadding(dp(5), dp(5), dp(5), dp(5))
  }
  header.addView(mark, LinearLayout.LayoutParams(dp(54), dp(54)))
  val brand = LinearLayout(this).apply {
   orientation = LinearLayout.VERTICAL
   setPadding(dp(13), 0, 0, 0)
  }
  brand.addView(makeText("BINK CONVERTER", 19f, Color.WHITE, true))
  brand.addView(makeText("MP4  →  BIK  •  GTA V VIDEO TOOL", 10f, Color.parseColor("#91A4BB"), true).apply { letterSpacing = 0.06f })
  header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
  val version = TextView(this).apply {
   text = "UI PREVIEW"
   textSize = 11f
   setTextColor(Color.parseColor("#8CC7FF"))
   typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
   gravity = Gravity.CENTER
   setPadding(dp(10), dp(7), dp(10), dp(7))
   background = rounded(Color.parseColor("#1B3550"), Color.parseColor("#315D85"), 30f)
  }
  header.addView(version)
  panel.addView(header)

  val sourceCard = addCard(panel, "SOURCE VIDEO", "Choose the MP4 file you want to convert.")
  pick = Button(this).apply {
   text = "Select MP4"
   styleButton(this, Color.parseColor("#202D3C"), Color.WHITE, Color.parseColor("#3B526B"))
   setOnClickListener {
    startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
     type = "video/mp4"
     addCategory(Intent.CATEGORY_OPENABLE)
    }, 101)
   }
  }
  sourceCard.addView(pick, matchWrap().apply { topMargin = dp(12) })
  sourceInfo = makeText("No video selected", 12f, Color.parseColor("#91A4BB"), false)
  sourceInfo.setPadding(dp(2), dp(10), dp(2), 0)
  sourceCard.addView(sourceInfo)

  val settings = addCard(panel, "CONVERSION SETTINGS", "Set the output frame rate and encoding mode.")
  settings.addView(fieldLabel("Output FPS"))
  fps = EditText(this).apply {
   inputType = 2
   setText("30")
   setSingleLine(true)
   textSize = 17f
   setTextColor(Color.WHITE)
   setHintTextColor(Color.parseColor("#71849A"))
   setPadding(dp(14), dp(11), dp(14), dp(11))
   background = rounded(Color.parseColor("#111923"), Color.parseColor("#34465C"), 11f)
  }
  settings.addView(fps, matchWrap().apply { topMargin = dp(7); bottomMargin = dp(15) })

  settings.addView(fieldLabel("Video encoding mode"))
  mode = Spinner(this).apply {
   val modes = arrayOf("Quality", "Video bitrate (kbps)", "Target file size (MB)", "Lossless (very large output)")
   adapter = object : ArrayAdapter<String>(this@MainActivity, android.R.layout.simple_spinner_item, modes) {
    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
     return (super.getView(position, convertView, parent) as TextView).apply {
      setTextColor(Color.WHITE)
      textSize = 15f
      setPadding(dp(13), dp(7), dp(13), dp(7))
     }
    }
    override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
     return (super.getDropDownView(position, convertView, parent) as TextView).apply {
      setTextColor(Color.WHITE)
      setBackgroundColor(Color.parseColor("#202D3C"))
      textSize = 15f
      setPadding(dp(14), dp(13), dp(14), dp(13))
     }
    }
    init { setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
   }
   background = rounded(Color.parseColor("#111923"), Color.parseColor("#34465C"), 11f)
   dropDownVerticalOffset = dp(4)
  }
  settings.addView(mode, matchWrap().apply { topMargin = dp(7); bottomMargin = dp(15) })

  targetLabel = fieldLabel("Target video bitrate (kbps)")
  settings.addView(targetLabel)
  target = EditText(this).apply {
   inputType = 8194
   setText("5000")
   setSingleLine(true)
   textSize = 17f
   setTextColor(Color.WHITE)
   setHintTextColor(Color.parseColor("#71849A"))
   setPadding(dp(14), dp(11), dp(14), dp(11))
   background = rounded(Color.parseColor("#111923"), Color.parseColor("#34465C"), 11f)
  }
  settings.addView(target, matchWrap().apply { topMargin = dp(7); bottomMargin = dp(15) })

  videoQualityLabel = fieldLabel("Video quality: 50")
  settings.addView(videoQualityLabel)
  vq = makeSlider(50)
  vq.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
   override fun onProgressChanged(seekBar: SeekBar?, value: Int, fromUser: Boolean) { videoQualityLabel.text = "Video quality: $value" }
   override fun onStartTrackingTouch(seekBar: SeekBar?) {}
   override fun onStopTrackingTouch(seekBar: SeekBar?) {}
  })
  settings.addView(vq, matchWrap().apply { topMargin = dp(1); bottomMargin = dp(14) })

  audio = CheckBox(this).apply {
   text = "Include audio  •  44.1 kHz stereo"
   textSize = 14f
   setTextColor(Color.parseColor("#E2EAF4"))
   buttonTintList = ColorStateList.valueOf(Color.parseColor("#168BFF"))
   isChecked = true
   setPadding(0, dp(4), 0, dp(4))
  }
  settings.addView(audio, matchWrap().apply { topMargin = dp(2) })
  audioQualityLabel = fieldLabel("Audio quality: 100")
  settings.addView(audioQualityLabel)
  aq = makeSlider(100)
  aq.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
   override fun onProgressChanged(seekBar: SeekBar?, value: Int, fromUser: Boolean) { audioQualityLabel.text = "Audio quality: $value" }
   override fun onStartTrackingTouch(seekBar: SeekBar?) {}
   override fun onStopTrackingTouch(seekBar: SeekBar?) {}
  })
  settings.addView(aq, matchWrap().apply { topMargin = dp(1) })

  advancedToggle = makeText("＋   ADVANCED SETTINGS", 13f, Color.parseColor("#8CC7FF"), true).apply {
   setPadding(dp(4), dp(15), dp(4), dp(15))
   isClickable = true
   isFocusable = true
   setOnClickListener {
    advancedExpanded = !advancedExpanded
    text = if (advancedExpanded) "−   ADVANCED SETTINGS" else "＋   ADVANCED SETTINGS"
    advancedContainer.visibility = if (advancedExpanded) View.VISIBLE else View.GONE
   }
  }
  panel.addView(advancedToggle, matchWrap())

  advancedContainer = addCard(panel, "EXPERIMENTAL CONTROLS", "Optional encoder experiments. Keep these off unless a test specifically requires them.")
  advancedContainer.visibility = View.GONE
  experimentalInter = makeCheck("Motion Inter DCT (test)")
  advancedContainer.addView(experimentalInter, matchWrap())
  compactBundles = makeCheck("Bundle compression (test)")
  advancedContainer.addView(compactBundles, matchWrap())
  intraRefine = makeCheck("Intra AC refinement — Exact IDCT + pruning")
  advancedContainer.addView(intraRefine, matchWrap())
  intraExactOnly = makeCheck("Exact IDCT only — no AC pruning")
  advancedContainer.addView(intraExactOnly, matchWrap())
  intraRefine.setOnCheckedChangeListener { _, checked -> if (checked) intraExactOnly.isChecked = false }
  intraExactOnly.setOnCheckedChangeListener { _, checked -> if (checked) intraRefine.isChecked = false }
  actualFeedback = makeCheck("Actual-size rate feedback (test)")
  advancedContainer.addView(actualFeedback, matchWrap())
  experimentalEarlyStop = makeCheck("Early stop at 80% q0 frames / 83% payload (test)")
  advancedContainer.addView(experimentalEarlyStop, matchWrap())
  singlePass = makeCheck("Single pass — disable retry")
  advancedContainer.addView(singlePass, matchWrap())
  profiling = makeCheck("Export compression profiling CSV")
  advancedContainer.addView(profiling, matchWrap())

  val actionCard = addCard(panel, "CONVERT", "Your original MP4 is not modified.")
  convert = Button(this).apply {
   text = "Convert to BIK"
   styleButton(this, Color.parseColor("#168BFF"), Color.WHITE, Color.parseColor("#168BFF"))
   setOnClickListener { startConversion() }
  }
  actionCard.addView(convert, matchWrap().apply { topMargin = dp(12) })
  cancel = Button(this).apply {
   text = "Cancel conversion"
   styleButton(this, Color.parseColor("#202D3C"), Color.parseColor("#AAB8C8"), Color.parseColor("#3B526B"))
   setOnClickListener {
    cancelled.set(true)
    if (stage in 2..3) runCatching { NativeBridge.cancel() }
    showStatus("Cancelling…")
   }
  }
  actionCard.addView(cancel, matchWrap().apply { topMargin = dp(9) })
  export = Button(this).apply {
   text = "Export BIK"
   styleButton(this, Color.parseColor("#202D3C"), Color.WHITE, Color.parseColor("#3B526B"))
   setOnClickListener {
    startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
     type = "application/octet-stream"
     addCategory(Intent.CATEGORY_OPENABLE)
     putExtra(Intent.EXTRA_TITLE, "converted.bik")
    }, 102)
   }
  }
  actionCard.addView(export, matchWrap().apply { topMargin = dp(9) })
  exportProfile = Button(this).apply {
   text = "Export profile CSV"
   styleButton(this, Color.parseColor("#202D3C"), Color.WHITE, Color.parseColor("#3B526B"))
   setOnClickListener {
    startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
     type = "text/csv"
     addCategory(Intent.CATEGORY_OPENABLE)
     putExtra(Intent.EXTRA_TITLE, "compression-profile.csv")
    }, 103)
   }
  }
  actionCard.addView(exportProfile, matchWrap().apply { topMargin = dp(9) })

  val resultCard = addCard(panel, "CONVERSION RESULT", "Progress, diagnostics and the latest completed output.")
  progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
   max = 100
   progressTintList = ColorStateList.valueOf(Color.parseColor("#168BFF"))
   progressBackgroundTintList = ColorStateList.valueOf(Color.parseColor("#34465C"))
  }
  resultCard.addView(progress, matchWrap().apply { topMargin = dp(8); bottomMargin = dp(12) })
  resultSummary = makeText("", 13f, Color.parseColor("#E2EAF4"), false)
  resultSummary.setPadding(0, 0, 0, dp(10))
  resultCard.addView(resultSummary, matchWrap())
  status = makeText("", 12f, Color.parseColor("#91A4BB"), false)
  resultCard.addView(status, matchWrap())

  renderDisplay()
  mode.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
   override fun onNothingSelected(parent: AdapterView<*>?) {}
   override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
    targetLabel.text = if (position == 2) "Approximate total size (decimal MB)" else "Target video bitrate (kbps)"
    target.setText(if (position == 2) "7" else "5000")
    controls()
   }
  }
  compactBundles.setOnCheckedChangeListener { _, _ -> controls() }
  audio.setOnCheckedChangeListener { _, _ -> controls() }
  setContentView(scroll)
  controls()
  handler.post(tick)
 }
 private fun controls() {
  val selectedMode = mode.selectedItemPosition
  pick.isEnabled = !busy
  convert.isEnabled = !busy && input != null
  cancel.visibility = if (busy) View.VISIBLE else View.GONE
  cancel.isEnabled = busy && stage != 4
  export.isEnabled = !busy && ready != null
  exportProfile.isEnabled = !busy && ready?.parentFile?.let { File(it, "profile.csv").isFile } == true
  profiling.isEnabled = !busy
  compactBundles.isEnabled = !busy
  actualFeedback.visibility = if (selectedMode in 1..2 && compactBundles.isChecked) View.VISIBLE else View.GONE
  actualFeedback.isEnabled = !busy && selectedMode in 1..2 && compactBundles.isChecked
  experimentalEarlyStop.visibility = if (selectedMode in 1..2) View.VISIBLE else View.GONE
  experimentalEarlyStop.isEnabled = !busy && selectedMode in 1..2
  singlePass.visibility = if (selectedMode in 1..2) View.VISIBLE else View.GONE
  singlePass.isEnabled = !busy && selectedMode in 1..2
  intraRefine.isEnabled = !busy && selectedMode != 3
  intraExactOnly.isEnabled = !busy && selectedMode != 3
  fps.isEnabled = !busy
  mode.isEnabled = !busy
  target.isEnabled = !busy && selectedMode in 1..2
  target.visibility = if (selectedMode in 1..2) View.VISIBLE else View.GONE
  targetLabel.visibility = target.visibility
  experimentalInter.visibility = target.visibility
  experimentalInter.isEnabled = !busy && selectedMode in 1..2
  videoQualityLabel.visibility = if (selectedMode == 0) View.VISIBLE else View.GONE
  vq.visibility = videoQualityLabel.visibility
  vq.isEnabled = !busy && selectedMode == 0
  audio.isEnabled = !busy
  audioQualityLabel.visibility = if (audio.isChecked) View.VISIBLE else View.GONE
  aq.visibility = audioQualityLabel.visibility
  aq.isEnabled = !busy && audio.isChecked
  advancedToggle.isEnabled = !busy
  advancedContainer.visibility = if (advancedExpanded) View.VISIBLE else View.GONE
 }
 private fun checkCancel(){ if(cancelled.get() || Thread.currentThread().isInterrupted) throw CancellationException() }
 private fun renderDisplay(){
  resultSummary.text=display.summary()
  resultSummary.visibility=if(display.summary().isEmpty())android.view.View.GONE else android.view.View.VISIBLE
  status.text=display.status()
 }
 private fun showStatus(message:String){display.showStatus(message);renderDisplay()}
 private fun clearReady(){ready?.parentFile?.deleteRecursively();ready=null}
 private fun update(s:String,p:Int){runOnUiThread { if(!isDestroyed){showStatus(s); progress.progress=p} }}
 private fun native(isAudio:Boolean,args:Array<String>){checkCancel(); val rc=NativeBridge.run(isAudio,args); checkCancel(); check(rc==0){"Native encoder failed ($rc)"} }
 private fun startConversion(confirmedLossless:Boolean=false){
  val uri=input?:return; val rate=fps.text.toString().toIntOrNull()
  if(rate==null || rate !in 1..60){showStatus("FPS must be 1–60");return}
  val selectedMode=mode.selectedItemPosition; val requested=target.text.toString().toDoubleOrNull()
  if(selectedMode in 1..2 && (requested==null || !requested.isFinite() || requested<=0 || requested>1000000 || (selectedMode==1 && requested<1))){showStatus("Invalid target");return}
  if(selectedMode==3 && !confirmedLossless){
   android.app.AlertDialog.Builder(this).setTitle("Lossless video").setMessage("Output can be several gigabytes, especially at 1080p60. Continue?").setNegativeButton("Cancel",null).setPositiveButton("Convert"){_,_->startConversion(true)}.show()
   return
  }
  if(selectedMode==2 && requireNotNull(requested)*1000000>4294967295.0){showStatus("Target exceeds the Bink 32-bit file limit");return}
  val q=vq.progress; val a=aq.progress; val withAudio=audio.isChecked
  val withProfile=profiling.isChecked
  val withBundles=compactBundles.isChecked
  val withRefine=selectedMode!=3 && (selectedMode!=0 || q<100) && intraRefine.isChecked
  val withExactOnly=selectedMode!=3 && (selectedMode!=0 || q<100) && !withRefine && intraExactOnly.isChecked
  val actualRateFeedback=selectedMode in 1..2 && withBundles && actualFeedback.isChecked
  val earlyFloorStop=selectedMode in 1..2 && experimentalEarlyStop.isChecked
  val singlePassMode=selectedMode in 1..2 && singlePass.isChecked
  val useInter=selectedMode in 1..2 && experimentalInter.isChecked
  clearReady(); display.startConversion(); renderDisplay(); progress.progress=0; cancelled.set(false); busy=true; stage=1; controls()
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
    val maxPasses=RateDiagnostics.passLimit(controlled,singlePassMode)
    val passHistory=mutableListOf<RateDiagnostics.PassRecord>()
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
    var bestStats:RateDiagnostics.Stats?=null
    var bestRequestedKbps=0
    var stopReason=RateDiagnostics.Stop.NOT_CONTROLLED
    var attempts=0
    var bestPass=0; var bestNativeVideoMs=0L; var bestNativeAudioMs=0L
    for(pass in 1..maxPasses){
     checkCancel()
     attempts=pass
     val passStarted=android.os.SystemClock.elapsedRealtime()
     val passKbps=if(controlled)currentKbps else 0
     val trial=File(work,"trial-$pass.bik")
     val trialProfile=File(work,"trial-$pass.csv")
     try {
     val option=when(selectedMode){
      1,2 -> if(useInter) "motion-kbps=$currentKbps" else "kbps=$currentKbps"
      3 -> "q=100"
      else -> "q=${q.coerceAtMost(99)}"
     }
     stage=2; update(if(controlled)"Encoding Bink video — pass $pass/$maxPasses ($currentKbps kbps)…" else "Encoding Bink video…",35)
     val videoArgs=arrayOf("encode",yuv.path,video.path,decoded.width.toString(),decoded.height.toString(),rate.toString(),"1","60",(if(earlyFloorStop)"early83-" else "")+(if(actualRateFeedback)"actual-" else "")+(if(withRefine)"refine-" else if(withExactOnly)"exact-" else "")+(if(withBundles)"bundle-" else "")+option)
     val nativeVideoStarted=android.os.SystemClock.elapsedRealtime()
     native(false,if(withProfile)videoArgs+trialProfile.path else videoArgs)
     val nativeVideoMs=android.os.SystemClock.elapsedRealtime()-nativeVideoStarted
     if(withProfile)check(trialProfile.isFile && trialProfile.length()>0){"Profile not written"}
     val videoBytes=video.length()
     val trialStats=if(controlled) RateDiagnostics.Stats(NativeBridge.rateStats(),earlyFloorStop) else null
     if(trialStats!=null) check(trialStats.frames==decoded.frames.toLong() && trialStats.payloadBytes+44L+4L*(decoded.frames+1L)==videoBytes){"Native rate statistics mismatch"}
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
     val trialBytes=trial.length()
     val actual=if(selectedMode==1)videoBytes else trialBytes
     val error=if(controlled)kotlin.math.abs(actual/bytesRequested-1) else 0.0
     val measuredAudio=trialBytes-videoBytes
     requestedVideoBytes=if(selectedMode==2)bytesRequested-measuredAudio else bytesRequested
     val decision=RateDiagnostics.decide(controlled,singlePassMode,earlyFloorStop,pass,error,requestedVideoBytes,videoBytes,44L+4L*(decoded.frames+1L),currentKbps,trialStats)
     val passRecord=RateDiagnostics.PassRecord.complete(pass,controlled,passKbps,videoBytes,trialBytes,actual,bytesRequested,requestedVideoBytes,nativeVideoMs,nativeAudioMs,android.os.SystemClock.elapsedRealtime()-passStarted,trialStats,decision)
     if(error<bestError){
      java.nio.file.Files.move(trial.toPath(),output.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING)
      bestVideoBytes=videoBytes; bestError=error
      bestPass=pass; bestNativeVideoMs=nativeVideoMs; bestNativeAudioMs=nativeAudioMs
      bestStats=trialStats; bestRequestedKbps=if(controlled)currentKbps else 0
       bestInterBlocks=trialInterBlocks; bestInterAC=trialInterAC; bestInterMotion=trialInterMotion
     } else check(trial.delete()){"Cannot clean trial"}
     passHistory.add(passRecord)
     stopReason=decision.reason
     if(stopReason!=RateDiagnostics.Stop.RETRY)break
     currentKbps=decision.nextKbps
     } catch(e:CancellationException){throw e} catch(e:Exception){
      checkCancel()
      if(pass==1 || !output.exists())throw e
      stopReason=RateDiagnostics.Stop.RETRY_FAILED
      passHistory.add(RateDiagnostics.PassRecord.failed(pass,passKbps,android.os.SystemClock.elapsedRealtime()-passStarted))
      video.delete();File(video.path+".partial").delete();trial.delete();File(trial.path+".partial").delete()
      break
     }
    }
    yuv.delete();pcm.delete()
    checkCancel(); check(output.length()>44)
    val selectedStats=bestStats
    val muxBytes=output.length()-bestVideoBytes
    check(passHistory.size==attempts && passHistory.count { it.completed && it.pass==bestPass }==1){"Pass history mismatch"}
    if(withProfile){
     val report=File(work,"trial-$bestPass.csv")
     report.appendText("\n# source_track_duration_us=${decoded.trackDurationUs}\n# source_fps_metadata=${t.fps ?: -1}\n# requested_output_fps=$rate\n# source_expected_frames_estimate=${decoded.sourceExpectedFrames}\n# output_expected_frames_estimate=${decoded.outputExpectedFrames}\n# extractor_samples_read=${decoded.extractorSamples}\n# mediacodec_output_frames=${decoded.decodedImages}\n# yuv_frames_written=${decoded.frames}\n# native_encoder_frames=${selectedStats?.frames ?: decoded.frames}\n# first_pts_us=${decoded.firstPtsUs}\n# last_pts_us=${decoded.lastPtsUs}\n# selected_pass=$bestPass\n# attempted_passes=$attempts\n# max_passes=$maxPasses\n# single_pass_mode=$singlePassMode\n# video_decode_ms=$videoDecodeMs\n# audio_decode_ms=$audioDecodeMs\n# selected_native_video_ms=$bestNativeVideoMs\n# selected_audio_mux_ms=$bestNativeAudioMs\n# total_elapsed_ms=${android.os.SystemClock.elapsedRealtime()-startedAt}\n# video_bytes=$bestVideoBytes\n# output_bytes=${output.length()}\n# encoding_mode=$selectedMode\n# requested_target=${if(controlled)requested else 0}\n# motion_inter=$useInter\n# compact_bundles=$withBundles\n# intra_refine=$withRefine\n# intra_exact_only=$withExactOnly\n# actual_rate_feedback=$actualRateFeedback\n# retry_stop_reason=${stopReason.name.lowercase(java.util.Locale.US)}\n# mux_overhead_bytes=$muxBytes\n# selected_requested_video_kbps=$bestRequestedKbps\n# audio_quality=$a\n# audio_present=${track!=null}\n# rate_floor_policy=near80_payload85_v1+early83_optin_v1\n# experimental_early_floor83_enabled=$earlyFloorStop\n")
     if(selectedStats!=null)report.appendText("# rate_frames=${selectedStats.frames}\n# rate_floor_frames=${selectedStats.floorFrames}\n# rate_ceiling_frames=${selectedStats.ceilingFrames}\n# rate_payload_bytes=${selectedStats.payloadBytes}\n# rate_floor_payload_bytes=${selectedStats.floorBytes}\n# rate_ceiling_payload_bytes=${selectedStats.ceilingBytes}\n# rate_flags=${selectedStats.flags}\n# rate_q_min=${selectedStats.minQ}\n# rate_q_max=${selectedStats.maxQ}\n")
     for(entry in passHistory)report.appendText(entry.footer(bestPass))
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
     stopReason==RateDiagnostics.Stop.RETRY_FAILED -> "\nRetry failed. Best completed output retained."
     !controlled || bestError<=RateDiagnostics.TOLERANCE -> ""
     stopReason==RateDiagnostics.Stop.SINGLE_PASS_LIMIT -> "\nTarget not reached (8% tolerance). Single pass selected; no retry."
     stopReason==RateDiagnostics.Stop.FLOOR_SATURATED -> "\nTarget not reached; rate floor saturated. Retry skipped. Try a higher target or lower output FPS."
     stopReason==RateDiagnostics.Stop.NEAR_FLOOR_SATURATED -> "\nTarget not reached; encoder is near its observed rate floor. Retry skipped to avoid an unproductive pass. Try a higher target or lower output FPS."
     stopReason==RateDiagnostics.Stop.EXPERIMENTAL_NEAR_FLOOR -> "\nExperimental 83% near-floor early stop triggered. Retry skipped; compare output size and visual quality against the standard policy."
     stopReason==RateDiagnostics.Stop.CEILING_SATURATED -> "\nTarget not reached; rate ceiling saturated. Retry skipped. Try a lower target."
     stopReason==RateDiagnostics.Stop.VIDEO_BUDGET_TOO_SMALL -> "\nTarget not reached; measured audio/mux overhead leaves insufficient video budget. Retry skipped."
     stopReason==RateDiagnostics.Stop.RATE_UNCHANGED -> "\nTarget not reached; corrected bitrate cannot change. Retry skipped."
     else -> "\nTarget not reached (8% tolerance). Best completed output retained."
    }
    val rateInfo=if(selectedStats!=null)String.format(java.util.Locale.US,"\nRate q: %d–%d | q0: %d/%d frames (%.1f%% payload) | q99: %d/%d (%.1f%% payload)\nVideo-only: %.2f MB | Audio/mux overhead: %.2f MB",
      selectedStats.minQ,selectedStats.maxQ,selectedStats.floorFrames,selectedStats.frames,selectedStats.floorPayloadPercent(),selectedStats.ceilingFrames,selectedStats.frames,selectedStats.ceilingPayloadPercent(),bestVideoBytes/1000000.0,muxBytes/1000000.0) else ""
    val measuredLimit=if(controlled && bestError>RateDiagnostics.TOLERANCE && selectedStats!=null && (selectedStats.flags and 13)!=0 && (if(selectedMode==1)bestVideoBytes else output.length())>bytesRequested)
      "\nObserved output at or near the rate floor for this source/configuration (not a guaranteed minimum)." else ""
    val elapsed=(android.os.SystemClock.elapsedRealtime()-startedAt)/1000
    val timing=String.format(java.util.Locale.US,"\nTime: %d:%02d | Passes: %d/%d | Selected: %d",elapsed/60,elapsed%60,attempts,maxPasses,bestPass)
    val frameInfo=String.format(java.util.Locale.US,"\nFrame accounting: samples %d | decoded %d | YUV %d | source estimate ~%d | output estimate ~%d",decoded.extractorSamples,decoded.decodedImages,decoded.frames,decoded.sourceExpectedFrames,decoded.outputExpectedFrames)
    val historyInfo=if(controlled)passHistory.joinToString(separator=""){it.summary(bestPass,seconds)} else ""
    val interInfo=if(useInter) "\nInter DCT (test): $bestInterBlocks blocks | AC: $bestInterAC\nMotion residual: $bestInterMotion blocks" else ""
    val bundleInfo=if(withBundles)"\nBundle compression (test): ON" else ""
    val refineInfo=if(withRefine)"\nIntra AC refinement (Exact IDCT + pruning): ON" else if(withExactOnly)"\nExact IDCT only (no AC pruning): ON" else ""
    val feedbackInfo=if(actualRateFeedback)"\nActual-size rate feedback (test): ON" else ""
    "Conversion complete: $details$targetInfo$warning$rateInfo$measuredLimit$timing$frameInfo$historyInfo$interInfo$bundleInfo$refineInfo$feedbackInfo"
   } catch(e:CancellationException){"Conversion cancelled"} catch(e:Exception){"Conversion failed: ${e.message}"} catch(e:LinkageError){"Native library unavailable: ${e.message}"}
   finally { if(result==null)dir?.deleteRecursively() }
   val completed=result
   runOnUiThread { if(isDestroyed){completed?.parentFile?.deleteRecursively()} else {ready=completed;busy=false;stage=0;display.finishConversion(message,completed!=null,withProfile);renderDisplay();progress.progress=if(completed!=null)100 else 0;controls()} }
  }
 }
 override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){
  super.onActivityResult(requestCode,resultCode,data)
  val uri=data?.data
  if(requestCode==101){
   if(resultCode==RESULT_OK && uri!=null){
    input = uri
    sourceInfo.text = displayName(uri)
    display.inputSelected()
    renderDisplay()
    controls()
   }
   return
  }
  if(requestCode!=102 && requestCode!=103)return
  val kind=if(requestCode==103)ConversionDisplay.ExportKind.PROFILE else ConversionDisplay.ExportKind.BIK
  if(resultCode!=RESULT_OK || uri==null){display.exportCancelled(kind);renderDisplay();return}
  val bik=ready
  val file=if(kind==ConversionDisplay.ExportKind.PROFILE)bik?.parentFile?.let { File(it,"profile.csv") } else bik
  if(file==null || !file.isFile){display.exportUnavailable(kind);renderDisplay();return}
  busy=true;stage=4;display.exportStarted(kind);renderDisplay();controls()
  worker.execute {
   val failure=runCatching { requireNotNull(contentResolver.openOutputStream(uri,"wt")).use { out->file.inputStream().use { it.copyTo(out) } } }.exceptionOrNull()
   runOnUiThread {if(!isDestroyed){
    busy=false;stage=0
    if(failure==null)display.exportComplete(kind) else display.exportFailed(kind,failure.message?:failure.javaClass.simpleName)
    renderDisplay();controls()
   }}
  }
 }
 override fun onDestroy(){cancelled.set(true);if(stage in 2..3)runCatching { NativeBridge.cancel() };handler.removeCallbacks(tick);worker.shutdownNow();if(!busy)ready?.parentFile?.deleteRecursively();super.onDestroy()}
}
