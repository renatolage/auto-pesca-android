package br.autopesca
import android.app.*
import android.content.Intent
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import android.view.WindowManager
class CaptureService:Service(){
 private var projection:MediaProjection?=null;private var display:VirtualDisplay?=null;private var reader:ImageReader?=null;private var worker:HandlerThread?=null
 private val main=Handler(Looper.getMainLooper());@Volatile private var running=false
 @Volatile private var suspended=true; @Volatile private var generation=0
 @Volatile private var latencyMs=50;private var calibration:LatencyCalibration?=null;private var panel:FloatingPanel?=null;private var pulls=0;private var casts=0
 private var caught=0;private var perfect=0;private var unknown=0
 private var pending=false;private var reason=""
 private lateinit var store:SessionStore;private var gameId="";private var startedAt=0L
 private var calPulls=0;private var calCaught=0;private var calPerfect=0;private var calUnknown=0;private var calMillis=0L;private var calStart=0L;private var pendingCal=false
 private var diagnostics=false;private var saved=false
 private fun log(event:String,detail:String=""){if(diagnostics&&::store.isInitialized)store.diagnostic("${System.currentTimeMillis()},$event,$latencyMs,$fps,$recognitionMs,${detail.replace(',', ';').replace('\n', ' ')}")}
 private fun thermal():String=if(Build.VERSION.SDK_INT>=29){when(getSystemService(PowerManager::class.java).currentThermalStatus){0->"Normal";1->"Leve";2->"Moderado";3->"Severo";4->"Crítico";5->"Emergência";6->"Desligamento";else->"Indisponível"}}else "Indisponível"
 private fun calTime()=calMillis+if(calStart!=0L)SystemClock.elapsedRealtime()-calStart else 0L
 private fun endCalTime(){if(calStart!=0L){calMillis+=SystemClock.elapsedRealtime()-calStart;calStart=0L}}
 private fun persist(){if(saved||!::store.isInitialized||startedAt==0L)return;saved=true;closePending();endCalTime();store.append(org.json.JSONObject().put("start",startedAt).put("game",gameId).put("latency",latencyMs).put("pulls",pulls).put("caught",caught).put("perfect",perfect).put("unknown",unknown).put("active_ms",(activeMillis()-calTime()).coerceAtLeast(0)).put("cal_pulls",calPulls).put("cal_caught",calCaught).put("cal_perfect",calPerfect).put("cal_unknown",calUnknown).put("cal_ms",calTime()).put("reason",reason));log("stop",reason)}
 private var activeSince=0L;private var activeTotal=0L
 private var fps=0.0;private var recognitionMs=0.0
 private fun activeMillis()=activeTotal+if(activeSince!=0L)SystemClock.elapsedRealtime()-activeSince else 0L
 private fun refresh(){panel?.refresh(!suspended,pulls,casts,latencyMs,caught,perfect,unknown,reason,fps,recognitionMs,(activeMillis()-calTime()).coerceAtLeast(0),calibration?.progress.orEmpty(),calPulls,calCaught,calPerfect,calUnknown,thermal(),diagnostics)}
 private fun recordCalibration(success:Boolean){calibration?.let{if(!it.finished){val before=it.latency;it.record(success);latencyMs=it.latency;if(it.finished){endCalTime();store.saveLatency(gameId,latencyMs);log("calibrated",latencyMs.toString())}else if(before!=latencyMs)log("calibration_batch",before.toString())}}}
 private fun closePending(){if(pending){pending=false;if(pendingCal){calUnknown++;recordCalibration(false)}else unknown++}}
 private fun adjustLatency(delta:Int){if(!suspended)return;calibration=null;latencyMs=(latencyMs+delta).coerceIn(0,150);store.saveLatency(gameId,latencyMs);log("manual_latency");refresh()}
 private fun toggleCalibration(){if(!suspended)return;calibration=if(calibration==null||calibration?.finished==true)LatencyCalibration(latencyMs) else null;log("calibration_toggle");refresh()}
 private fun pauseRun(why:String="Pausa manual"){suspended=true;generation++;if(activeSince!=0L){activeTotal+=SystemClock.elapsedRealtime()-activeSince;activeSince=0L};endCalTime();closePending();reason=why;log("pause",why);refresh()}
 private fun resumeRun(){generation++;activeSince=SystemClock.elapsedRealtime();if(calibration?.finished==false)calStart=activeSince;suspended=false;reason="";log("resume");refresh()}
 override fun onBind(i:Intent?)=null
 override fun onStartCommand(i:Intent?,flags:Int,id:Int):Int {
  if(i?.action=="STOP"){suspended=true;running=false;stopSelf();return START_NOT_STICKY};if(running)return START_NOT_STICKY
  val nm=getSystemService(NotificationManager::class.java);nm.createNotificationChannel(NotificationChannel("capture","Auto Pesca",NotificationManager.IMPORTANCE_LOW))
  val stop=PendingIntent.getService(this,1,Intent(this,CaptureService::class.java).setAction("STOP"),PendingIntent.FLAG_IMMUTABLE)
  startForeground(1,Notification.Builder(this,"capture").setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("Auto Pesca").setContentText("Abra o jogo autorizado • toque em Parar para encerrar").addAction(Notification.Action.Builder(null,"Parar",stop).build()).setOngoing(true).build())
  @Suppress("DEPRECATION") val consent=i?.getParcelableExtra<Intent>("consent");val game=i?.getStringExtra("game")?:""
  if(consent==null||game.isBlank()){stopSelf();return START_NOT_STICKY}
  store=SessionStore(this);gameId=game;startedAt=System.currentTimeMillis();diagnostics=i?.getBooleanExtra("diagnostics",false)?:false
  try {
   val wm=getSystemService(WindowManager::class.java);val dm=android.util.DisplayMetrics();@Suppress("DEPRECATION") wm.defaultDisplay.getRealMetrics(dm)
   if(dm.widthPixels<=dm.heightPixels || kotlin.math.abs(dm.widthPixels.toDouble()/dm.heightPixels-2340.0/1080)>.08){stopSelf();return START_NOT_STICKY}
   val w=dm.widthPixels;val h=dm.heightPixels
   projection=getSystemService(MediaProjectionManager::class.java).getMediaProjection(Activity.RESULT_OK,consent)
   projection!!.registerCallback(object:MediaProjection.Callback(){override fun onStop(){stopSelf()}},main)
   worker=HandlerThread("fish-vision").apply{start()};val handler=Handler(worker!!.looper)
   reader=ImageReader.newInstance(w,h,PixelFormat.RGBA_8888,2);val detector=Detector();val resultDetector=ResultDetector();var engine=Engine();var seenGeneration=-1;var entered=false;var boot=SystemClock.elapsedRealtime();running=true
   var frameCount=0;var totalNs=0L;var windowStart=SystemClock.elapsedRealtimeNanos()
   latencyMs=i?.getIntExtra("latency",50)?.coerceIn(0,150)?:50
   panel=FloatingPanel(this,wm,w,h,{if(suspended)resumeRun() else pauseRun()},{suspended=true;running=false;stopSelf()},{adjustLatency(it)},{toggleCalibration()},{diagnostics=!diagnostics;log("diagnostics_on");refresh()})
   panel!!.show();refresh()
   reader!!.setOnImageAvailableListener({r->
    val im=try{r.acquireLatestImage()}catch(e:Exception){null}
    if(im!=null){try{if(running&&!suspended){val token=generation;if(token!=seenGeneration){engine=Engine(latencyMs/1000.0);seenGeneration=token;entered=false;boot=SystemClock.elapsedRealtime();frameCount=0;totalNs=0L;windowStart=SystemClock.elapsedRealtimeNanos()};val p=im.planes[0];val b=PixelFrame(im.width,im.height,p.buffer,p.rowStride,p.pixelStride)
      val measureStart=SystemClock.elapsedRealtimeNanos()
      val t=SystemClock.elapsedRealtimeNanos()/1e9;val result=detector.detect(b,t);val catchResult=if(result.visual==Visual.READY)resultDetector.detect(b) else CatchResult.UNKNOWN;if(result.visual!=Visual.UNKNOWN)entered=true;engine.delay=latencyMs/1000.0;val action=if(!entered && SystemClock.elapsedRealtime()-boot<15000) null else engine.step(t,result.visual,result.sample);val now=SystemClock.elapsedRealtimeNanos();frameCount++;totalNs+=now-measureStart;if(now-windowStart>=1_000_000_000L){val rate=frameCount*1e9/(now-windowStart);val ms=totalNs/1e6/frameCount;frameCount=0;totalNs=0;windowStart=now;main.post{if(running&&!suspended&&token==generation){fps=rate;recognitionMs=ms;log("metrics",thermal());refresh()}}}
      if(engine.paused){main.post{if(token==generation)pauseRun("Tela desconhecida ou tempo limite")}} else if(action!=null||catchResult!=CatchResult.UNKNOWN){main.post{if(running&&!suspended&&token==generation){if(pending&&catchResult!=CatchResult.UNKNOWN){pending=false;if(pendingCal){calCaught++;if(catchResult==CatchResult.PERFECT)calPerfect++;recordCalibration(catchResult==CatchResult.PERFECT)}else{caught++;if(catchResult==CatchResult.PERFECT)perfect++};log("result",catchResult.name);refresh()};if(action!=null){if(action==Action.CAST)closePending();if(TouchService.instance?.tap(game,w*.5f,h*(678f/1080f))==true){if(action==Action.PULL){closePending();pendingCal=calibration?.finished==false;if(pendingCal)calPulls++ else pulls++;pending=true}else if(calibration?.finished!=false)casts++;refresh()}else pauseRun("Toque não autorizado ou jogo fora de foco")}}}}
    }}catch(e:Exception){running=false;main.post{stopSelf()}}finally{im.close()}}
   },handler)
   display=projection!!.createVirtualDisplay("AutoPesca",w,h,dm.densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader!!.surface,null,handler)
  }catch(e:Exception){stopSelf()};return START_NOT_STICKY
 }
 override fun onDestroy(){running=false;persist();suspended=true;generation++;panel?.close();panel=null;reader?.setOnImageAvailableListener(null,null);display?.release();reader?.close();projection?.stop();worker?.quitSafely();stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy()}
}
