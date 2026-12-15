package br.autopesca
import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.provider.Settings
import android.widget.*
class MainActivity:Activity(){
 private lateinit var pkg:EditText
 private lateinit var latency:EditText
 override fun onCreate(b:Bundle?){super.onCreate(b);val layout=LinearLayout(this).apply{orientation=1;setPadding(32,32,32,32)};setContentView(layout)
 layout.addView(TextView(this).apply{text="Auto Pesca • protótipo\nAbra a janela de pesca antes de ativar os toques. Use somente no jogo autorizado.";textSize=20f})
 if(android.os.Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),8)
 pkg=EditText(this).apply{hint="Pacote Android do jogo";setSingleLine();setText(getPreferences(0).getString("game", ""))};layout.addView(pkg)
 fun button(label:String,action:()->Unit){layout.addView(Button(this).apply{text=label;setOnClickListener{action()}})}
 latency=EditText(this).apply{hint="Latência (ms)";inputType=2;setText(getPreferences(0).getInt("latency",50).toString())};layout.addView(latency)
 button("Autorizar painel"){startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,android.net.Uri.parse("package:"+packageName)))}
 button("Autorizar acessibilidade"){startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))}
 button("Iniciar captura"){if(!Settings.canDrawOverlays(this)){Toast.makeText(this,"Autorize o painel primeiro",Toast.LENGTH_LONG).show();return@button};val p=pkg.text.toString().trim();if(p.isEmpty()||p==packageName){Toast.makeText(this,"Informe o pacote do jogo",Toast.LENGTH_LONG).show();return@button};getPreferences(0).edit().putString("game",p).putInt("latency",latency.text.toString().toIntOrNull()?.coerceIn(0,150)?:50).apply();startActivityForResult(captureIntent(),7)}
 button("Parar"){stopService(Intent(this,CaptureService::class.java))}
 }
 private fun captureIntent():Intent {val m=getSystemService(MediaProjectionManager::class.java);return if(android.os.Build.VERSION.SDK_INT>=34)m.createScreenCaptureIntent(android.media.projection.MediaProjectionConfig.createConfigForDefaultDisplay()) else m.createScreenCaptureIntent()}
 override fun onActivityResult(r:Int,c:Int,d:Intent?){super.onActivityResult(r,c,d);if(r==7&&c==RESULT_OK&&d!=null){startForegroundService(Intent(this,CaptureService::class.java).putExtra("consent",d).putExtra("game",pkg.text.toString().trim()).putExtra("latency",getPreferences(0).getInt("latency",50)));moveTaskToBack(true)}}
}
