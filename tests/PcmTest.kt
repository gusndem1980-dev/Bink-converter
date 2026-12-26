import com.gusndem.binkconverter.PcmTimeline
import java.io.ByteArrayOutputStream
fun main() {
 val b=ByteArrayOutputStream(); val t=PcmTimeline(b,0,88200)
 t.append(ShortArray(48000){1000},48000,1,1000000); t.finish()
 val a=b.toByteArray(); check(a.size==352800); check(a.take(176400).all{it==0.toByte()}); check(a[176400]==(-24).toByte()); check(a[176402]==(-24).toByte())
 val c=ByteArrayOutputStream(); val u=PcmTimeline(c,1000000,44100); u.append(ShortArray(88200){123},44100,1,0); u.finish(); check(c.size()==176400); check(c.toByteArray()[0]==123.toByte())
 println("PASS delay, negative offset, mono duplication, 48k resampling, exact length")
}
