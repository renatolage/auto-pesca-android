package br.autopesca
import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.roundToInt
class Detector {
 data class Result(val visual:Visual,val sample:Sample?=null)
 fun detect(b:Bitmap,t:Double):Result {
  val hsv=FloatArray(3)
  fun pixel(x:Int,y:Int):FloatArray {Color.colorToHSV(b.getPixel((x*b.width/2340.0).roundToInt().coerceIn(0,b.width-1),(y*b.height/1080.0).roundToInt().coerceIn(0,b.height-1)),hsv);return hsv}
  fun ratio(x0:Int,x1:Int,y0:Int,y1:Int,p:(FloatArray)->Boolean):Double {var n=0;var k=0;for(y in y0 until y1 step 4)for(x in x0 until x1 step 4){n++;if(p(pixel(x,y)))k++};return k.toDouble()/n}
  if(ratio(600,1700,188,202){it[0] in 24f..80f&&it[1]>70/255f&&it[2]>110/255f}<.15 || ratio(610,1730,490,550){it[0] in 180f..250f&&it[1]>60/255f}<.25)return Result(Visual.UNKNOWN)
  val g=mutableListOf<Int>();val a=mutableListOf<Int>();val c=mutableListOf<Int>()
  for(x in 600 until 1740){var ng=0;var na=0;var nc=0;for(y in 490 until 550 step 2){val h=pixel(x,y);if(h[0] in 70f..170f&&h[1]>85/255f&&h[2]>110/255f)ng++;if(h[0]>=30f&&h[0]<70f&&h[1]>100/255f&&h[2]>150/255f)na++;if(h[1]<65/255f&&h[2]>200/255f)nc++};if(ng>19.5)g.add(x);if(na>19.5)a.add(x);if(nc>19.5)c.add(x)}
  if(g.isNotEmpty()&&a.isNotEmpty()&&c.isNotEmpty())return Result(Visual.ACTIVE,Sample(t,(c.first()+c.last())/2.0,a.first().toDouble(),a.last().toDouble()))
  if(ratio(900,1440,646,710){it[0] in 70f..170f&&it[1]>75/255f&&it[2]>65/255f}>.45)return Result(Visual.READY)
  if(ratio(900,1440,646,710){it[1]<65/255f&&it[2]>35/255f&&it[2]<180/255f}>.45)return Result(Visual.WAIT)
  return Result(Visual.TRANSITION)
 }
}
