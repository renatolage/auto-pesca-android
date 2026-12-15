package br.autopesca
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.*
class FloatingPanel(private val ctx:Context,private val wm:WindowManager,private val w:Int,private val h:Int,private val toggle:()->Unit,private val stop:()->Unit,private val adjust:(Int)->Unit,private val calibrate:()->Unit){
 private fun dp(n:Int)=(n*ctx.resources.displayMetrics.density).toInt()
 private val root=LinearLayout(ctx).apply{orientation=1;setBackgroundColor(0xff20252a.toInt());setPadding(dp(6),dp(4),dp(6),dp(4))}
 private val params=WindowManager.LayoutParams(dp(170),-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT).apply{gravity=Gravity.TOP or Gravity.LEFT}
 private val header=TextView(ctx).apply{text="Auto Pesca";setTextColor(Color.WHITE)}
 private val details=TextView(ctx).apply{setTextColor(Color.WHITE);textSize=11f}
 private val control=Button(ctx).apply{text="Iniciar";setOnClickListener{toggle()}}
 private val controls=LinearLayout(ctx).apply{orientation=0}
 private val calibrationButton=Button(ctx).apply{text="Auto calibrar";textSize=10f;setOnClickListener{calibrate()}}
 private var attached=false
 fun show(){
  root.addView(header);root.addView(details);root.addView(control)
  for(delta in listOf(-5,5)){controls.addView(Button(ctx).apply{text=if(delta<0)"−5" else "+5";setOnClickListener{adjust(delta)}},LinearLayout.LayoutParams(0,-2,1f))};root.addView(controls);root.addView(calibrationButton)
  root.addView(Button(ctx).apply{text="Minimizar / expandir";textSize=10f;setOnClickListener{val v=if(details.visibility==0)8 else 0;details.visibility=v;controls.visibility=v;calibrationButton.visibility=v}})
  root.addView(Button(ctx).apply{text="Parar";setOnClickListener{stop()}})
  var sx=0f;var sy=0f;var ox=0;var oy=0
  header.setOnTouchListener{_,e->when(e.actionMasked){MotionEvent.ACTION_DOWN->{sx=e.rawX;sy=e.rawY;ox=params.x;oy=params.y;true};MotionEvent.ACTION_MOVE->{params.x=(ox+(e.rawX-sx).toInt()).coerceIn(0,(w-root.width).coerceAtLeast(0));params.y=(oy+(e.rawY-sy).toInt()).coerceIn(0,(h-root.height).coerceAtLeast(0));if(attached)wm.updateViewLayout(root,params);true};MotionEvent.ACTION_UP->true;else->false}}
  wm.addView(root,params);attached=true
 }
 fun refresh(active:Boolean,pulls:Int,casts:Int,latency:Int,caught:Int=0,perfect:Int=0,unknown:Int=0,reason:String="",fps:Double=0.0,recognitionMs:Double=0.0,activeMs:Long=0L,calibration:String=""){controls.isEnabled=!active;for(i in 0 until controls.childCount)controls.getChildAt(i).isEnabled=!active;calibrationButton.isEnabled=!active;header.text=if(active)"Auto Pesca • ativo" else "Auto Pesca • pausa";control.text=if(active)"Pausar" else "Iniciar";val rate=if(activeMs>=60000)String.format(java.util.Locale.US,"%.1f",caught*3600000.0/activeMs) else "—";val confirmed=if(pulls>0)String.format(java.util.Locale.US,"%.1f%%",caught*100.0/pulls) else "—";val perfectRate=if(pulls>0)String.format(java.util.Locale.US,"%.1f%%",perfect*100.0/pulls) else "—";val perfectHour=if(activeMs>=60000)String.format(java.util.Locale.US,"%.1f",perfect*3600000.0/activeMs) else "—";details.text="Puxadas: $pulls | Lanç.: $casts\nLatência: $latency ms\nCapturas: $caught | Perfeitas: $perfect\nSem confirmação: $unknown\nConfirmadas/puxadas: $confirmed\nCapturas/h: $rate\nPerfeitas/puxadas: $perfectRate\nPerfeitas/h: $perfectHour\nFPS: ${String.format(java.util.Locale.US,"%.1f",fps)} | Visão: ${String.format(java.util.Locale.US,"%.1f",recognitionMs)} ms\n$calibration\n$reason"}
 fun close(){if(attached){attached=false;try{wm.removeView(root)}catch(_:Exception){}}}
}
