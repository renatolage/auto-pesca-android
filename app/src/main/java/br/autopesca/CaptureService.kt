package br.autopesca
import android.app.*
import android.content.Intent
import android.graphics.Bitmap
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
 override fun onBind(i:Intent?)=null
 override fun onStartCommand(i:Intent?,flags:Int,id:Int):Int {
  if(i?.action=="STOP"){stopSelf();return START_NOT_STICKY};if(running)return START_NOT_STICKY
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
   reader=ImageReader.newInstance(w,h,PixelFormat.RGBA_8888,2);val detector=Detector();val engine=Engine();val boot=SystemClock.elapsedRealtime();var entered=false;running=true
   reader!!.setOnImageAvailableListener({r->
    val im=try{r.acquireLatestImage()}catch(e:Exception){null}
    if(im!=null){try{if(running){val p=im.planes[0];val padded=p.rowStride/p.pixelStride;val raw=Bitmap.createBitmap(padded,h,Bitmap.Config.ARGB_8888);raw.copyPixelsFromBuffer(p.buffer);val b=Bitmap.createBitmap(raw,0,0,w,h)
      val t=SystemClock.elapsedRealtimeNanos()/1e9;val result=detector.detect(b,t);if(result.visual!=Visual.UNKNOWN)entered=true;val action=if(!entered && SystemClock.elapsedRealtime()-boot<15000) null else engine.step(t,result.visual,result.sample);if(b!==raw)b.recycle();raw.recycle()
      if(engine.paused){running=false;main.post{stopSelf()}} else if(action!=null){main.post{if(running&&TouchService.instance?.tap(game,w*.5f,h*(678f/1080f))!=true){running=false;stopSelf()}}}
    }}catch(e:Exception){running=false;main.post{stopSelf()}}finally{im.close()}}
   },handler)
   display=projection!!.createVirtualDisplay("AutoPesca",w,h,dm.densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader!!.surface,null,handler)
  }catch(e:Exception){stopSelf()};return START_NOT_STICKY
 }
 override fun onDestroy(){running=false;reader?.setOnImageAvailableListener(null,null);display?.release();reader?.close();projection?.stop();worker?.quitSafely();stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy()}
}
