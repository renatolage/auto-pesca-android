package br.autopesca
import android.content.Context
import org.json.JSONObject
import org.json.JSONArray
import java.io.File

class SessionStore(private val ctx:Context){
 private val prefs=ctx.getSharedPreferences("pesca_sessions",Context.MODE_PRIVATE)
 fun latency(game:String,fallback:Int)=prefs.getInt("latency:"+game,fallback)
 fun saveLatency(game:String,ms:Int){prefs.edit().putInt("latency:"+game,ms.coerceIn(0,150)).apply()}
 fun history():JSONArray=try{JSONArray(prefs.getString("history","[]"))}catch(_:Exception){JSONArray()}
 fun append(row:JSONObject){
  val old=history();val next=JSONArray();next.put(row)
  for(i in 0 until minOf(old.length(),99))next.put(old.getJSONObject(i))
  prefs.edit().putString("history",next.toString()).apply()
 }
 fun diagnostic(line:String){
  try{
   val f=File(ctx.filesDir,"diagnostico.csv")
   if(f.length()>512000)f.delete()
   if(!f.exists())f.appendText("epoch_ms,event,latency_ms,fps,vision_ms,detail\n")
   f.appendText(line+"\n")
  }catch(_:Exception){}
 }
 fun diagnosticText()=try{File(ctx.filesDir,"diagnostico.csv").readText()}catch(_:Exception){""}
}
