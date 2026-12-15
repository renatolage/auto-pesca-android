package br.autopesca
import kotlin.math.abs
import java.util.ArrayDeque

enum class Visual { ACTIVE, READY, WAIT, UNKNOWN, TRANSITION }
enum class Action { CAST, PULL }
data class Sample(val t:Double,val x:Double,val lo:Double,val hi:Double)
class Engine(private val delay:Double=.05) {
 var paused=false; private set
 private var state="INITIAL"; private var candidate=Visual.UNKNOWN; private var count=0; private var start=0.0
 private var fired=false; private val history=ArrayDeque<Sample>()
 fun step(t:Double, visual:Visual, sample:Sample?=null):Action? {
  if(paused)return null
  if(visual==candidate)count++ else {candidate=visual;count=1;history.clear()}
  if(count<3)return null
  when(visual){
   Visual.UNKNOWN -> {paused=true;return null}
   Visual.TRANSITION -> return null
   Visual.WAIT -> {if(state!="WAIT")start=t;state="WAIT";fired=false;history.clear();if(t-start>30)paused=true}
   Visual.READY -> {if(state!="CAST"){state="CAST";start=t;fired=false;history.clear();return Action.CAST};if(t-start>5)paused=true}
   Visual.ACTIVE -> {
    if(state!="ACTIVE"){state="ACTIVE";start=t;fired=false;history.clear()}
    if(t-start>20){paused=true;return null};if(fired||sample==null)return null
    history.addLast(sample);if(history.size>9)history.removeFirst();if(history.size<5)return null
    val mt=history.map{it.t}.average();val mx=history.map{it.x}.average();val den=history.sumOf{(it.t-mt)*(it.t-mt)};if(den<=0)return null
    val v=history.sumOf{(it.t-mt)*(it.x-mx)}/den
    fun median(a:List<Double>):Double {val s=a.sorted();return (s[(s.size-1)/2]+s[s.size/2])/2}
    val lo=median(history.map{it.lo});val hi=median(history.map{it.hi})
    if(abs(v)>=100&&abs(mx+v*(t-mt+delay)-(lo+hi)/2)<=(hi-lo)*.25){fired=true;return Action.PULL}
   }
  };return null
 }
}
