package br.autopesca

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.ViewGroup
import android.widget.*

class MainActivity: Activity() {
 private data class Game(val label:String,val pkg:String)
 private lateinit var chosen:TextView
 private lateinit var latency:EditText
 private lateinit var permissions:TextView
 private var selected=""
 private var requestedGame=""
 private var requestedLatency=50
 private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
 private fun notice(s:String){Toast.makeText(this,s,Toast.LENGTH_LONG).show()}
 private fun games():List<Game>{
  val intent=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
  return packageManager.queryIntentActivities(intent,0)
   .map { Game(it.loadLabel(packageManager).toString(),it.activityInfo.packageName) }
   .filter { it.pkg!=packageName }.distinctBy { it.pkg }
   .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER){it.label})
 }
 private fun updateSelection(){
  val game=games().firstOrNull{it.pkg==selected}
  chosen.text=if(game!=null) "${game.label}\n${game.pkg}" else "Selecionar jogo instalado"
 }
 private fun choose(){
  val all=games()
  val body=LinearLayout(this).apply{orientation=1;setPadding(dp(16),dp(8),dp(16),0)}
  val search=EditText(this).apply{hint="Buscar pelo nome do jogo";setSingleLine()}
  val list=ListView(this)
  body.addView(search);body.addView(list,LinearLayout.LayoutParams(-1,dp(180)))
  var filtered=all
  val adapter=ArrayAdapter<String>(this,android.R.layout.simple_list_item_1,mutableListOf<String>())
  list.adapter=adapter
  fun filter(q:String){
   filtered=all.filter{it.label.contains(q,true)||it.pkg.contains(q,true)}
   adapter.clear();adapter.addAll(filtered.map{"${it.label}\n${it.pkg}"});adapter.notifyDataSetChanged()
  }
  filter("")
  val dialog=AlertDialog.Builder(this).setTitle("Selecione o jogo").setView(body).setNegativeButton("Cancelar",null).create()
  list.setOnItemClickListener{_,_,position,_->filtered.getOrNull(position)?.let{selected=it.pkg;getPreferences(0).edit().putString("game",selected).apply();updateSelection();if(::latency.isInitialized)latency.setText(SessionStore(this).latency(selected,50).toString());dialog.dismiss()}}
  search.addTextChangedListener(object:TextWatcher{
   override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){}
   override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){filter(s.toString())}
   override fun afterTextChanged(s:Editable?){}
  })
  dialog.show()
 }
 override fun onCreate(b:Bundle?){
  super.onCreate(b)
  selected=getPreferences(0).getString("game","").orEmpty()
  requestedGame=b?.getString("requestedGame").orEmpty()
  requestedLatency=b?.getInt("requestedLatency",50)?:50
  val scroll=ScrollView(this).apply{isFillViewport=true}
  val layout=LinearLayout(this).apply{orientation=1;setPadding(dp(20),dp(16),dp(20),dp(16))}
  scroll.addView(layout);setContentView(scroll)
  fun label(s:String,size:Float=14f){layout.addView(TextView(this).apply{text=s;textSize=size;setPadding(0,dp(6),0,dp(6))})}
  fun button(s:String,action:()->Unit):Button=Button(this).apply{text=s;isAllCaps=false;setOnClickListener{action()};layout.addView(this,ViewGroup.LayoutParams(-1,-2))}
  label("Auto Pesca  •  v0.8",24f)
  label("Selecione o jogo autorizado. A captura começa pausada.")
  chosen=button("Selecionar jogo instalado"){choose()}
  updateSelection()
  label("Compensação de latência (0–150 ms)")
  latency=EditText(this).apply{inputType=2;setSingleLine();setText(SessionStore(this@MainActivity).latency(selected,getPreferences(0).getInt("latency",50)).toString())}
  layout.addView(latency)
  permissions=TextView(this).apply{textSize=13f;setPadding(0,dp(8),0,dp(8))}
  layout.addView(permissions)
  button("Autorizar painel"){startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,android.net.Uri.parse("package:"+packageName)))}
  button("Autorizar acessibilidade"){startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))}
  button("Iniciar captura"){
   if(!Settings.canDrawOverlays(this)){notice("Autorize o painel primeiro");return@button}
   if(TouchService.instance==null){notice("Autorize o serviço Auto Pesca em Acessibilidade");return@button}
   if(games().none{it.pkg==selected}){notice("Selecione um jogo instalado");return@button}
   val ms=latency.text.toString().toIntOrNull()
   if(ms==null||ms !in 0..150){latency.error="Informe de 0 a 150 ms";return@button}
   requestedGame=selected;requestedLatency=ms
   getPreferences(0).edit().putString("game",selected).putInt("latency",ms).apply()
   startActivityForResult(captureIntent(),7)
  }.setTextColor(Color.rgb(110,220,150))
  button("Histórico local"){
   val rows=SessionStore(this).history();val sb=StringBuilder();for(i in 0 until rows.length()){val r=rows.getJSONObject(i);sb.append(java.text.DateFormat.getDateTimeInstance().format(java.util.Date(r.optLong("start")))).append("\n").append("Latência: ").append(r.optInt("latency")).append(" ms | Produção: ").append(r.optInt("perfect")).append("/").append(r.optInt("pulls")).append(" perfeitas | Calibração: ").append(r.optInt("cal_perfect")).append("/").append(r.optInt("cal_pulls")).append("\n\n")};AlertDialog.Builder(this).setTitle("Histórico das sessões").setMessage(sb.toString().ifBlank{"Sem sessões encerradas"}).setPositiveButton("Fechar",null).show()
  }
  button("Diagnóstico local"){val content=SessionStore(this).diagnosticText();AlertDialog.Builder(this).setTitle("Diagnóstico").setMessage(content.takeLast(12000).ifBlank{"Ative o diagnóstico pelo painel."}).setPositiveButton("Fechar",null).setNeutralButton("Copiar"){_,_->getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(android.content.ClipData.newPlainText("Diagnóstico Auto Pesca",content))}.show()}
  button("Parar"){stopService(Intent(this,CaptureService::class.java))}
  if(android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),8)
 }
 override fun onResume(){super.onResume();if(::permissions.isInitialized)permissions.text="Painel: "+(if(Settings.canDrawOverlays(this))"autorizado" else "pendente")+"  |  Acessibilidade: "+(if(TouchService.instance!=null)"ativa" else "pendente");if(::chosen.isInitialized)updateSelection()}
 override fun onSaveInstanceState(outState:Bundle){outState.putString("requestedGame",requestedGame);outState.putInt("requestedLatency",requestedLatency);super.onSaveInstanceState(outState)}
 private fun captureIntent():Intent{
  val m=getSystemService(MediaProjectionManager::class.java)
  return if(android.os.Build.VERSION.SDK_INT>=34)m.createScreenCaptureIntent(android.media.projection.MediaProjectionConfig.createConfigForDefaultDisplay()) else m.createScreenCaptureIntent()
 }
 override fun onActivityResult(r:Int,c:Int,d:Intent?){
  super.onActivityResult(r,c,d)
  if(r==7&&c==RESULT_OK&&d!=null&&requestedGame.isNotBlank()&&games().any{it.pkg==requestedGame}&&Settings.canDrawOverlays(this)&&TouchService.instance!=null){
   startForegroundService(Intent(this,CaptureService::class.java).putExtra("consent",d).putExtra("game",requestedGame).putExtra("latency",requestedLatency))
   val launch=packageManager.getLaunchIntentForPackage(requestedGame)
   if(launch!=null){try{startActivity(launch)}catch(_:Exception){moveTaskToBack(true)}}else moveTaskToBack(true)
  }
 }
}
