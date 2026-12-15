package br.autopesca
import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.roundToInt
class Detector {
 data class Result(val visual:Visual,val sample:Sample?=null)
 private var width=0;private var height=0
 private val xs=IntArray(2340);private val ys=IntArray(1080)
 private var pixels=IntArray(0)
 fun detect(b:Bitmap,t:Double):Result {
  if(width!=b.width||height!=b.height){width=b.width;height=b.height;for(x in xs.indices)xs[x]=(x*width/2340.0).roundToInt().coerceIn(0,width-1);for(y in ys.indices)ys[y]=(y*height/1080.0).roundToInt().coerceIn(0,height-1)}
  val left=xs[600];val top=ys[188];val rw=xs[1739]-left+1;val rh=ys[709]-top+1
  if(pixels.size<rw*rh)pixels=IntArray(rw*rh)
  b.getPixels(pixels,0,rw,left,top,rw,rh)
  val hsv=FloatArray(3)
  fun pixel(x:Int,y:Int):FloatArray {Color.colorToHSV(pixels[(ys[y]-top)*rw+xs[x]-left],hsv);return hsv}
  fun ratio(x0:Int,x1:Int,y0:Int,y1:Int,p:(FloatArray)->Boolean):Double {var n=0;var k=0;for(y in y0 until y1 step 4)for(x in x0 until x1 step 4){n++;if(p(pixel(x,y)))k++};return k.toDouble()/n}
  if(ratio(600,1700,188,202){it[0] in 24f..80f&&it[1]>70/255f&&it[2]>110/255f}<.15 || ratio(610,1730,490,550){it[0] in 180f..250f&&it[1]>60/255f}<.25)return Result(Visual.UNKNOWN)
  var green=false;var a0=-1;var a1=-1;var c0=-1;var c1=-1
  for(x in 600 until 1740){var ng=0;var na=0;var nc=0;for(y in 490 until 550 step 2){val h=pixel(x,y);if(h[0] in 70f..170f&&h[1]>85/255f&&h[2]>110/255f)ng++;if(h[0]>=30f&&h[0]<70f&&h[1]>100/255f&&h[2]>150/255f)na++;if(h[1]<65/255f&&h[2]>200/255f)nc++};if(ng>19.5)green=true;if(na>19.5){if(a0<0)a0=x;a1=x};if(nc>19.5){if(c0<0)c0=x;c1=x}}
  if(green&&a0>=0&&c0>=0)return Result(Visual.ACTIVE,Sample(t,(c0+c1)/2.0,a0.toDouble(),a1.toDouble()))
  if(ratio(900,1440,646,710){it[0] in 70f..170f&&it[1]>75/255f&&it[2]>65/255f}>.45)return Result(Visual.READY)
  if(ratio(900,1440,646,710){it[1]<65/255f&&it[2]>35/255f&&it[2]<180/255f}>.45)return Result(Visual.WAIT)
  return Result(Visual.TRANSITION)
 }
}
