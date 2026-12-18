package com.amen.telegramui
import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.content.ComponentName
import android.os.PowerManager
import android.net.Uri
import android.provider.Settings
import android.widget.*
class MainActivity: Activity() {
 override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState) }
 private var page="home"
 override fun onResume(){ super.onResume(); show(page) }
 override fun onBackPressed(){if(page=="intents")show("diagnostics") else if(page!="home")show("home") else super.onBackPressed()}
 private fun show(target:String){page=target;if(target=="diagnostics")diagnostics() else if(target=="intents")intentTests() else render()}
 private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
 private fun header(parent:LinearLayout,title:String){
 val bar=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=android.view.Gravity.CENTER_VERTICAL;setPadding(dp(8),dp(8),dp(12),dp(8))}
 if(page!="home")bar.addView(Button(this).apply{text="‹";textSize=26f;contentDescription="Назад";setOnClickListener{show(if(page=="intents")"diagnostics" else "home")}},LinearLayout.LayoutParams(dp(52),dp(52)))
 bar.addView(TextView(this).apply{text=title;textSize=21f;setPadding(dp(12),0,0,0)},LinearLayout.LayoutParams(0,dp(52),1f))
 parent.addView(bar)
 }
 private fun open(action:String, data:Uri?=null){
 try { startActivity(Intent(action).apply{if(data!=null)this.data=data}) }
 catch(e:Exception){ startActivity(Intent(Settings.ACTION_SETTINGS)) }
 }
 private val shortcuts=listOf("Деньги" to "tg://ton","Контакты" to "tg://contacts","Настройки" to "tg://settings","Устройства" to "tg://settings/devices","Папки чатов" to "tg://settings/folders","Оформление" to "tg://settings/themes","Конфиденциальность" to "tg://settings/privacy","Звонки" to "tg://calllog")
 private fun launchTelegram(uri:String){
 val p=getSharedPreferences("ui",MODE_PRIVATE)
 p.edit().putBoolean("enabled",false).putString("last_intent_test",uri).apply()
 val intent=Intent(Intent.ACTION_VIEW,Uri.parse(uri)).setComponent(ComponentName("org.telegram.messenger","org.telegram.ui.LaunchActivity"))
 try{startActivity(intent)}catch(e:Exception){Toast.makeText(this,"Не удалось открыть: "+e.javaClass.simpleName,Toast.LENGTH_LONG).show()}
 }
 private fun intentTests(){
 val p=getSharedPreferences("ui",MODE_PRIVATE)
 val layout=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(12),dp(16),dp(16))}
 p.edit().putBoolean("enabled",false).apply()
 header(layout,"Прямые переходы")
 layout.addView(TextView(this).apply{text="Наложение отключено. Для восстановления включите замену вкладки в настройках панели."})
 layout.addView(TextView(this).apply{text="Экспериментальные ссылки. После каждого запуска проверьте, какой экран реально открылся, и вернитесь сюда."})
 for((title,uri) in shortcuts){
 layout.addView(Button(this).apply{text=title;setOnClickListener{
 launchTelegram(uri)
 }})
 }
 layout.addView(TextView(this).apply{text="Последняя команда: "+p.getString("last_intent_test","Нет")})
 setContentView(ScrollView(this).apply{addView(layout)})
 }
 private fun diagnostics(){
 page="diagnostics"
 val p=getSharedPreferences("ui",MODE_PRIVATE)
 val report=TextView(this).apply{text="Сканирование…";setTextIsSelectable(true)}
 val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
 header(box,"Диагностика Telegram")
 box.addView(ScrollView(this).apply{addView(report)},LinearLayout.LayoutParams(-1,0,1f))
 fun action(t:String,f:()->Unit){box.addView(Button(this).apply{text=t;setOnClickListener{f()}})}
 action("Сканировать панель в Telegram (30 секунд)"){
 p.edit().putLong("scan_until",android.os.SystemClock.elapsedRealtime()+30000).remove("scan_result").apply()
 val intent=listOf("org.telegram.messenger","org.telegram.messenger.web").firstNotNullOfOrNull{packageManager.getLaunchIntentForPackage(it)}
 if(intent!=null)startActivity(intent) else Toast.makeText(this,"Telegram не найден",Toast.LENGTH_SHORT).show()
 }
 action("Проверить прямые переходы"){show("intents")}
 action("Копировать отчёт"){getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(android.content.ClipData.newPlainText("Telegram diagnostics",report.text))}
 action("Обновить отчёт"){diagnostics()}
 action("Очистить снимок панели"){p.edit().remove("scan_result").remove("scan_until").apply();diagnostics()}

 setContentView(box)
 Thread{
 val out=StringBuilder()
 for(pkg in listOf("org.telegram.messenger","org.telegram.messenger.web")){
 try{
 val info=packageManager.getPackageInfo(pkg,android.content.pm.PackageManager.GET_ACTIVITIES or android.content.pm.PackageManager.GET_SERVICES or android.content.pm.PackageManager.GET_RECEIVERS or android.content.pm.PackageManager.GET_PROVIDERS or (if(android.os.Build.VERSION.SDK_INT>=28) android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES else android.content.pm.PackageManager.GET_SIGNATURES))
 out.appendLine("Package: "+pkg).appendLine("Version: "+info.versionName+" / "+(if(android.os.Build.VERSION.SDK_INT>=28) info.longVersionCode else info.versionCode.toLong()))
 (if(android.os.Build.VERSION.SDK_INT>=28) info.signingInfo?.apkContentsSigners else info.signatures)?.forEach{sig->out.appendLine("SHA256: "+java.security.MessageDigest.getInstance("SHA-256").digest(sig.toByteArray()).joinToString(""){ "%02x".format(it.toInt() and 255) })}
 val intents=listOf(Intent(Intent.ACTION_VIEW,Uri.parse("tg://settings")),Intent(Intent.ACTION_VIEW,Uri.parse("tg://contacts")))
 intents.forEach{intent->intent.setPackage(pkg);out.appendLine("Intent "+intent.data+": "+(packageManager.resolveActivity(intent,0)?.activityInfo?.name ?: "not resolved"))}
 info.activities?.forEach{a->out.appendLine("Activity: "+a.name+" exported="+a.exported+" permission="+a.permission)}
 info.services?.forEach{a->out.appendLine("Service: "+a.name+" exported="+a.exported+" permission="+a.permission)}
 info.receivers?.forEach{a->out.appendLine("Receiver: "+a.name+" exported="+a.exported+" permission="+a.permission)}
 info.providers?.forEach{a->out.appendLine("Provider: "+a.name+" exported="+a.exported+" readPermission="+a.readPermission+" writePermission="+a.writePermission)}
 val res=packageManager.getResourcesForApplication(pkg)
 out.appendLine("Settings string candidates:")
 for(name in listOf("DebugMenu","SettingsExperimental","HeaderSettings","CompactMode","NewsSettings","HideNewsTab","DisableNews","ShowNewsTab","HideCallsTab")){
 val id=res.getIdentifier(name,"string",pkg)
 if(id!=0)out.appendLine(res.getResourceName(id)+" = "+res.getString(id))
 }
 out.appendLine("Named drawable candidates:")
 for(name in listOf("menu_contacts","menu_wallet","menu_money","menu_calls","menu_saved","tabs_news","tabs_contacts","tab_news","tab_contacts","msg_contacts","msg_wallet","msg_money","msg_calls","msg_saved","menu_news")){
 for(type in listOf("drawable","mipmap","raw")){
 val id=res.getIdentifier(name,type,pkg)
 if(id!=0)out.appendLine(res.getResourceName(id)+" id=0x"+id.toString(16))
 }
 }
 val app=packageManager.getApplicationInfo(pkg,0)
 for(path in listOf(app.sourceDir)+app.splitSourceDirs.orEmpty()){
 java.util.zip.ZipFile(path).use{zip->
 out.appendLine("APK: "+java.io.File(path).name+" bytes="+java.io.File(path).length())
 val digest=java.security.MessageDigest.getInstance("SHA-256")
 java.io.File(path).inputStream().use{stream->val buffer=ByteArray(65536);while(true){val n=stream.read(buffer);if(n<0)break;digest.update(buffer,0,n)}}
 out.appendLine("APK SHA256: "+digest.digest().joinToString(""){"%02x".format(it.toInt() and 255)})
 out.appendLine("ZIP entries: "+zip.size())
 val entries=zip.entries();var count=0
 while(entries.hasMoreElements() && count<300){val n=entries.nextElement().name
 if(n.startsWith("res/") && listOf("news","contact","money","wallet","tab_").any{n.contains(it,true)}){out.appendLine(n);count++}}
 }
 }
 }catch(e:Exception){out.appendLine(pkg+": "+e.javaClass.simpleName)}
 }
 out.appendLine("Device display: "+resources.displayMetrics.widthPixels+"x"+resources.displayMetrics.heightPixels+" density="+resources.displayMetrics.density)
 out.appendLine("UI: "+p.getString("scan_result","Нет снимка. Запустите сканирование панели и вернитесь."))
 runOnUiThread{report.text=out.toString()}
 }.start()
 }
 private fun render(){
 val p=getSharedPreferences("ui",MODE_PRIVATE)
 val layout=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(12),dp(16),dp(16))}
 val scroll=ScrollView(this).apply{addView(layout)}
 fun label(t:String){layout.addView(TextView(this).apply{text=t;textSize=16f})}
 fun button(t:String, action:()->Unit){layout.addView(Button(this).apply{text=t;setOnClickListener{action()}})}
 val component=ComponentName(this,PanelService::class.java)
 val enabled=Settings.Secure.getString(contentResolver,Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty().split(":").any{ComponentName.unflattenFromString(it)==component}
 val battery=getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)
 header(layout,when(page){"panel"->"Настройка панели";"startup"->"Автозапуск и разрешения";"about"->"О приложении";else->"Amen Telegram UI"})
 if(page=="home"){
 label(if(enabled)"Служба подключена" else "Служба отключена")
 if(!p.getBoolean("setup_done",false))label("Для начала настройте разрешения и выберите вкладку.")
 button("Настройка панели  ›"){show("panel")}
 button("Автозапуск и разрешения  ›"){show("startup")}
 val selected=shortcuts.firstOrNull{it.second==p.getString("primary_shortcut",null)}
 if(selected!=null)button(selected.first+" — открыть Telegram"){launchTelegram(selected.second)}
 button("Выбрать основную функцию"){
 val choices=listOf("Не выбрана")+shortcuts.map{it.first}
 android.app.AlertDialog.Builder(this).setTitle("Основная функция").setSingleChoiceItems(choices.toTypedArray(),if(selected==null)0 else shortcuts.indexOf(selected)+1){dialog,index->
 p.edit().apply{if(index==0)remove("primary_shortcut") else putString("primary_shortcut",shortcuts[index-1].second)}.apply()
 dialog.dismiss();render()
 }.setNegativeButton("Отмена",null).show()
 }
 button("Прямое управление Telegram  ›"){show("intents")}
 button("Диагностика Telegram  ›"){show("diagnostics")}
 button("О приложении  ›"){show("about")}
 setContentView(scroll);return
 }
 if(page=="about"){label("Версия "+packageManager.getPackageInfo(packageName,0).versionName);label("Локальная диагностика. Без сетевых разрешений.");setContentView(scroll);return}
 if(page=="startup"){
 label("1. Специальные возможности: "+if(enabled)"Включены" else "Не включены")
 button("Открыть специальные возможности"){open(Settings.ACTION_ACCESSIBILITY_SETTINGS)}
 label("2. Оптимизация батареи: "+if(battery)"Исключено из оптимизации" else "Проверьте ограничения")
 button("Открыть настройки батареи"){open(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)}
 button("Открыть настройки приложения"){open(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+packageName))}
 label("3. Samsung: Батарея → Ограничения фонового использования → Никогда не спящие приложения. Добавьте Amen Telegram UI. Этот список нельзя проверить автоматически.")
 button("Открыть настройки телефона"){open(Settings.ACTION_SETTINGS)}
 layout.addView(CheckBox(this).apply{text="Проверил ограничения фоновой работы";isChecked=p.getBoolean("background_checked",false);setOnCheckedChangeListener{_,v->p.edit().putBoolean("background_checked",v).apply()}})
 }
 if(page=="panel"){
 label("Выберите замену новостей")
 val modes=listOf("money","contacts","original")
 val group=RadioGroup(this)
 listOf("Деньги","Контакты","Оригинал").forEachIndexed{i,t->group.addView(RadioButton(this).apply{id=100+i;text=t})}
 group.check(100+modes.indexOf(p.getString("mode","money")).coerceAtLeast(0))
 group.setOnCheckedChangeListener{_,id->if(id in 100..102)p.edit().putString("mode",modes[id-100]).apply()}
 layout.addView(group)
 layout.addView(Switch(this).apply{text="Включить замену вкладки";isChecked=p.getBoolean("enabled",false);setOnCheckedChangeListener{_,v->p.edit().putBoolean("enabled",v).apply()}})
 }
 if(page=="startup")button("Завершить настройку"){
 if(!enabled){Toast.makeText(this,"Сначала включите службу",Toast.LENGTH_LONG).show();return@button}
 p.edit().putBoolean("setup_done",true).putBoolean("enabled",true).apply();show("panel")
 }
 setContentView(scroll)
 }
}
