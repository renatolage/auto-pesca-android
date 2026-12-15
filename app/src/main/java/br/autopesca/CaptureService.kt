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
 private var activeSince=0L;private var activeTotal=0L
 private var fps=0.0;private var recognitionMs=0.0
 private fun activeMillis()=activeTotal+if(activeSince!=0L)SystemClock.elapsedRealtime()-activeSince else 0L
 private fun refresh(){panel?.refresh(!suspended,pulls,casts,latencyMs,caught,perfect,unknown,reason,fps,recognitionMs,activeMillis(),calibration?.progress.orEmpty())}
 private fun recordCalibration(success:Boolean){calibration?.let{it.record(success);latencyMs=it.latency}}
 private fun closePending(){if(pending){unknown++;pending=false;recordCalibration(false)}}
 private fun adjustLatency(delta:Int){if(!suspended)return;calibration=null;latencyMs=(latencyMs+delta).coerceIn(0,150);refresh()}
 private fun toggleCalibration(){if(!suspended)return;calibration=if(calibration==null||calibration?.finished==true)LatencyCalibration(latencyMs) else null;refresh()}
 private fun pauseRun(why:String="Pausa manual"){suspended=true;generation++;if(activeSince!=0L){activeTotal+=SystemClock.elapsedRealtime()-activeSince;activeSince=0L};closePending();reason=why;refresh()}
 private fun resumeRun(){generation++;activeSince=SystemClock.elapsedRealtime();suspended=false;reason="";refresh()}
 override fun onBind(i:Intent?)=null
 override fun onStartCommand(i:Intent?,flags:Int,id:Int):Int {
  if(i?.action=="STOP"){suspended=true;running=false;stopSelf();return START_NOT_STICKY};if(running)return START_NOT_STICKY
  val nm=getSystemService(NotificationManager::class.java);nm.createNotificationChannel(NotificationChannel("capture","Auto Pesca",NotificationManager.IMPORTANCE_LOW))
  val stop=PendingIntent.getService(this,1,Intent(this,CaptureService::class.java).setAction("STOP"),PendingIntent.FLAG_IMMUTABLE)
  startForeground(1,Notification.Builder(this,"capture").setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("Auto Pesca").setContentText("Abra o jogo autorizado • toque em Parar para encerrar").addAction(Notification.Action.Builder(null,"Parar",stop).build()).setOngoing(true).build())
  @Suppress("DEPRECATION") val consent=i?.getParcelableExtra<Intent>("consent");val game=i?.getStringExtra("game")?:""
  if(consent==null||game.isBlank()){stopSelf();return START_NOT_STICKY}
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
   panel=FloatingPanel(this,wm,w,h,{if(suspended)resumeRun() else pauseRun()},{suspended=true;running=false;stopSelf()},{adjustLatency(it)},{toggleCalibration()})
   panel!!.show();refresh()
   reader!!.setOnImageAvailableListener({r->
    val im=try{r.acquireLatestImage()}catch(e:Exception){null}
    if(im!=null){try{if(running&&!suspended){val token=generation;if(token!=seenGeneration){engine=Engine(latencyMs/1000.0);seenGeneration=token;entered=false;boot=SystemClock.elapsedRealtime();frameCount=0;totalNs=0L;windowStart=SystemClock.elapsedRealtimeNanos()};val p=im.planes[0];val b=PixelFrame(im.width,im.height,p.buffer,p.rowStride,p.pixelStride)
      val measureStart=SystemClock.elapsedRealtimeNanos()
      val t=SystemClock.elapsedRealtimeNanos()/1e9;val result=detector.detect(b,t);val catchResult=if(result.visual==Visual.READY)resultDetector.detect(b) else CatchResult.UNKNOWN;if(result.visual!=Visual.UNKNOWN)entered=true;engine.delay=latencyMs/1000.0;val action=if(!entered && SystemClock.elapsedRealtime()-boot<15000) null else engine.step(t,result.visual,result.sample);val now=SystemClock.elapsedRealtimeNanos();frameCount++;totalNs+=now-measureStart;if(now-windowStart>=1_000_000_000L){val rate=frameCount*1e9/(now-windowStart);val ms=totalNs/1e6/frameCount;frameCount=0;totalNs=0;windowStart=now;main.post{if(running&&!suspended&&token==generation){fps=rate;recognitionMs=ms;refresh()}}}
      if(engine.paused){main.post{if(token==generation)pauseRun("Tela desconhecida ou tempo limite")}} else if(action!=null||catchResult!=CatchResult.UNKNOWN){main.post{if(running&&!suspended&&token==generation){if(pending&&catchResult!=CatchResult.UNKNOWN){caught++;if(catchResult==CatchResult.PERFECT)perfect++;pending=false;recordCalibration(catchResult==CatchResult.PERFECT);refresh()};if(action!=null){if(action==Action.CAST)closePending();if(TouchService.instance?.tap(game,w*.5f,h*(678f/1080f))==true){if(action==Action.PULL){closePending();pulls++;pending=true}else casts++;refresh()}else pauseRun("Toque não autorizado ou jogo fora de foco")}}}}
    }}catch(e:Exception){running=false;main.post{stopSelf()}}finally{im.close()}}
   },handler)
   display=projection!!.createVirtualDisplay("AutoPesca",w,h,dm.densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader!!.surface,null,handler)
  }catch(e:Exception){stopSelf()};return START_NOT_STICKY
 }
 override fun onDestroy(){running=false;suspended=true;generation++;panel?.close();panel=null;reader?.setOnImageAvailableListener(null,null);display?.release();reader?.close();projection?.stop();worker?.quitSafely();stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy()}
}
