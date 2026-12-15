package br.autopesca
import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
class TouchService:AccessibilityService(){
 companion object {@Volatile var instance:TouchService?=null}
 override fun onServiceConnected(){instance=this}
 override fun onAccessibilityEvent(e:AccessibilityEvent?){}
 override fun onInterrupt(){instance=null}
 override fun onDestroy(){instance=null;super.onDestroy()}
 fun tap(game:String,x:Float,y:Float):Boolean {
  if(rootInActiveWindow?.packageName?.toString()!=game)return false
  val path=Path().apply{moveTo(x,y)}
  return dispatchGesture(GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path,0,20)).build(),null,null)
 }
}
