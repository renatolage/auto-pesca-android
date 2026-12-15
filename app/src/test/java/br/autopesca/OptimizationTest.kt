package br.autopesca
import java.nio.ByteBuffer
import org.junit.Test
import org.junit.Assert.*
class OptimizationTest {
 @Test fun rgbaWithRowPadding(){
  val b=ByteBuffer.allocate(20)
  b.put(12,0x12.toByte());b.put(13,0x34.toByte());b.put(14,0x56.toByte())
  val f=PixelFrame(2,2,b,12,4)
  assertEquals(0xff123456.toInt(),f.getPixel(0,1))
 }
 @Test fun rgbaWithOffset(){
  val b=ByteBuffer.allocate(12);b.position(4)
  b.put(4,0x77.toByte());b.put(5,0x88.toByte());b.put(6,0x99.toByte())
  assertEquals(0xff778899.toInt(),PixelFrame(1,1,b,4,4).getPixel(0,0))
 }
 @Test fun calibrationSelectsBest(){
  val c=LatencyCalibration(140,2)
  assertEquals(140,c.latency);c.record(false);c.record(true)
  assertEquals(130,c.latency);c.record(true);c.record(true)
  assertEquals(150,c.latency);c.record(false);c.record(false)
  assertEquals(120,c.latency);c.record(true);c.record(false)
  assertTrue(c.finished);assertEquals(130,c.latency)
 }
 @Test fun calibrationKeepsInitialOnTie(){
  val c=LatencyCalibration(130,1)
  repeat(5){c.record(true)}
  assertTrue(c.finished);assertEquals(130,c.latency)
 }
}
