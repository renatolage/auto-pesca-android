package br.autopesca
import org.junit.Test
import org.junit.Assert.*
class EngineTest {
 @Test fun castOnlyOnce(){
  val e=Engine()
  assertNull(e.step(0.0,Visual.READY));assertNull(e.step(.02,Visual.READY))
  assertEquals(Action.CAST,e.step(.04,Visual.READY))
  assertNull(e.step(.06,Visual.READY))
 }
 @Test fun unknownPauses(){
  val e=Engine()
  repeat(3){assertNull(e.step(it*.02,Visual.UNKNOWN))}
  assertTrue(e.paused)
  repeat(5){assertNull(e.step(1.0+it*.02,Visual.READY))}
 }
 @Test fun waitingTimeout(){
  val e=Engine()
  repeat(3){e.step(it*.02,Visual.WAIT)}
  assertNull(e.step(31.0,Visual.WAIT));assertTrue(e.paused)
 }
 @Test fun predictivePullOnlyOnce(){
  val e=Engine(.05)
  val actions=(0..30).map{ i -> val t=i*.02;e.step(t,Visual.ACTIVE,Sample(t,700+500*t,850.0,950.0)) }.filterNotNull()
  assertEquals(listOf(Action.PULL),actions)
 }
 @Test fun stationaryDoesNotPull(){
  val e=Engine()
  repeat(20){val t=it*.02;assertNull(e.step(t,Visual.ACTIVE,Sample(t,900.0,850.0,950.0)))}
 }
 @Test fun readyAfterWaiting(){
  val e=Engine()
  repeat(3){e.step(it*.02,Visual.READY)}
  repeat(3){e.step(1+it*.02,Visual.WAIT)}
  assertNull(e.step(2.0,Visual.READY));assertNull(e.step(2.02,Visual.READY));assertEquals(Action.CAST,e.step(2.04,Visual.READY))
 }
}
