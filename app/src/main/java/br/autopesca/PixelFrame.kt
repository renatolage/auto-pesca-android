package br.autopesca
import java.nio.ByteBuffer
class PixelFrame(val width:Int,val height:Int,private val buffer:ByteBuffer,private val rowStride:Int,private val pixelStride:Int){
 private val base=buffer.position()
 init { require(width>0&&height>0&&pixelStride>=4&&rowStride.toLong()>=(width-1L)*pixelStride+4);require(base+(height-1L)*rowStride+(width-1L)*pixelStride+4<=buffer.limit()) }
 fun getPixel(x:Int,y:Int):Int {
  val i=base+y*rowStride+x*pixelStride
  return (0xff shl 24) or ((buffer.get(i).toInt() and 255) shl 16) or ((buffer.get(i+1).toInt() and 255) shl 8) or (buffer.get(i+2).toInt() and 255)
 }
}
