package br.autopesca
/** Compares equal-sized batches of completed attempts; unknown results count as non-perfect. */
class LatencyCalibration(initial:Int,private val batch:Int=30){
 private val candidates=listOf(initial,initial-10,initial+10,initial-20,initial+20).map{it.coerceIn(0,150)}.distinct()
 private var index=0
 private var attempts=0
 private var perfect=0
 private var bestScore=-1
 private var best=candidates.first()
 var finished=false; private set
 val latency:Int get()=if(finished)best else candidates[index]
 val progress:String get()=if(finished)"Calibrado: $best ms" else "Calibração: ${index+1}/${candidates.size} • $attempts/$batch"
 fun record(success:Boolean){
  if(finished)return
  attempts++;if(success)perfect++
  if(attempts<batch)return
  if(perfect>bestScore){bestScore=perfect;best=candidates[index]}
  attempts=0;perfect=0
  if(index+1==candidates.size)finished=true else index++
 }
}
