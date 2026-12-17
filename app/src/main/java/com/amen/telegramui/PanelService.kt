package com.amen.telegramui
import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.graphics.Rect
import android.graphics.PixelFormat
import android.view.*
import android.widget.*
import android.content.Context
import android.os.Handler
import android.os.Looper
class PanelService: AccessibilityService() {
 private val handler=Handler(Looper.getMainLooper())
 private var panel: LinearLayout?=null
 private var lastBounds: Rect?=null
 private var lastMode=""
 private var quickMenu:PopupMenu?=null
 private var pendingUntil=0L
 private var pending=""
 private val wm get()=getSystemService(Context.WINDOW_SERVICE) as WindowManager
 private val packages=setOf("org.telegram.messenger","org.telegram.messenger.web")
 private val names=listOf(setOf("Новости","News"),setOf("Чаты","Chats"),setOf("Настройки","Settings"),setOf("Профиль","Profile"))
 private val tick=object:Runnable { override fun run(){ refresh(); handler.postDelayed(this,1000) } }
 private val immediate=Runnable { refresh() }
 override fun onServiceConnected(){ handler.removeCallbacks(tick); handler.post(tick) }
 override fun onAccessibilityEvent(event:AccessibilityEvent?){
 val pkg=event?.packageName?.toString()
 if(event?.eventType==AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && pkg !in packages && pkg!=packageName) clear()
 if(pkg in packages || event?.eventType==AccessibilityEvent.TYPE_WINDOWS_CHANGED){
 if(!handler.hasCallbacksCompat(immediate)){handler.post(immediate)}
 }
 }
 private fun Handler.hasCallbacksCompat(r:Runnable):Boolean = if(android.os.Build.VERSION.SDK_INT>=29) hasCallbacks(r) else false
 override fun onInterrupt(){ clear() }
 override fun onDestroy(){ handler.removeCallbacks(tick); handler.removeCallbacks(immediate); clear(); super.onDestroy() }
 private fun clear(){ quickMenu?.dismiss();quickMenu=null;panel?.let { runCatching { wm.removeViewImmediate(it) } }; panel=null; lastBounds=null }
 private fun find(root:AccessibilityNodeInfo, labels:Set<String>, bottomOnly:Boolean=false):AccessibilityNodeInfo? {
 val screen=Rect().apply{root.getBoundsInScreen(this)}
 val q=java.util.ArrayDeque<AccessibilityNodeInfo>(); q.add(root); var count=0
 while(q.isNotEmpty() && count++<1500){ val n=q.removeFirst()
 if(n.isVisibleToUser && (n.text?.toString() in labels || n.contentDescription?.toString() in labels)) {
 val b=Rect().apply{n.getBoundsInScreen(this)}
 if(!b.isEmpty && screen.contains(b) && (!bottomOnly || b.centerY()>screen.top+screen.height()*0.7))return n
 }
 for(i in 0 until n.childCount) n.getChild(i)?.let{q.add(it)}
 }; return null
 }
 private fun click(n:AccessibilityNodeInfo?):Boolean { var t=n; while(t!=null && !t.isClickable)t=t.parent; return t?.performAction(AccessibilityNodeInfo.ACTION_CLICK)==true }
 private fun refresh(){
 val prefs=getSharedPreferences("ui",MODE_PRIVATE)
 if(prefs.getLong("scan_until",0)>android.os.SystemClock.elapsedRealtime()){
 val root=rootInActiveWindow
 if(root?.packageName?.toString() in packages){
 val nodes=names.map{find(root!!,it,true)}
 if(nodes.all{it!=null}){
 val screen=Rect().apply{root!!.getBoundsInScreen(this)}
 val result=buildString{
 appendLine("Screen: "+screen+" density="+resources.displayMetrics.density)
 nodes.forEachIndexed{i,n->
 appendLine(names[i].first())
 var t=n
 repeat(4){val v=t ?: return@repeat;val b=Rect();v.getBoundsInScreen(b);appendLine("  "+v.className+" "+b+" id="+v.viewIdResourceName+" clickable="+v.isClickable);t=v.parent}
 }
 }
 prefs.edit().putString("scan_result",result).putLong("scan_until",0).apply()
 }
 }
 clear();return
 }
 if(!prefs.getBoolean("enabled",false)){clear();return}
 val root=rootInActiveWindow ?: run {clear();return}
 if(root.packageName?.toString() !in packages){clear();return}
 if(pending.isNotEmpty()){
 if(android.os.SystemClock.uptimeMillis()>pendingUntil){pending=""; Toast.makeText(this,"Раздел не найден",Toast.LENGTH_SHORT).show()}
 else { val labels=if(pending=="money")setOf("Деньги","Money") else setOf("Контакты","Contacts"); if(click(find(root,labels)))pending=""; clear(); return }
 }
 val mode=getSharedPreferences("ui",MODE_PRIVATE).getString("mode","money") ?: "money"
 if(mode=="original"){clear();return}
 val nodes=names.map { find(root,it,true) }
 if(nodes.any{it==null}){clear();return}
 val rects=nodes.map { Rect().apply{it!!.getBoundsInScreen(this)} }
 val screen=Rect().apply{root.getBoundsInScreen(this)}
 if(rects.any{it.isEmpty || it.centerY()<screen.top+screen.height()*0.7} || rects.zipWithNext().any{(a,b)->a.centerX()>=b.centerX()} || rects.any{kotlin.math.abs(it.centerY()-rects[0].centerY())>48}){clear();return}
 val density=resources.displayMetrics.density
 val bounds=Rect(rects.first())
 var candidate:AccessibilityNodeInfo?=nodes[0]
 var found=false
 while(candidate!=null){
 val node=candidate
 val box=Rect().apply{node.getBoundsInScreen(this)}
 if(node.isClickable && box.contains(rects[0]) && box.right<=rects[1].left+2 && box.height() in (36*density).toInt()..(90*density).toInt() && screen.contains(box)){
 bounds.set(box);found=true;break
 }
 candidate=node.parent
 }
 if(!found){clear();return}
 if(panel!=null && lastBounds==bounds && lastMode==mode)return
 clear()
 val dark=(resources.configuration.uiMode and 48)==32
 val view=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER; background=android.graphics.drawable.GradientDrawable().apply{setColor(if(dark) 0xff202124.toInt() else 0xffffffff.toInt());val radius=22*density;cornerRadii=floatArrayOf(radius,radius,0f,0f,0f,0f,radius,radius)}}
 val label=if(mode=="money")"Деньги" else "Контакты"
 view.addView(TextView(this).apply{text=label; gravity=Gravity.CENTER; textSize=12f; includeFontPadding=false; val pkg=root.packageName.toString(); val iconName=if(mode=="money")"settings_wallet" else "msg_contacts"; runCatching{val res=packageManager.getResourcesForApplication(pkg);val id=res.getIdentifier(iconName,"drawable",pkg);if(id!=0){val icon=res.getDrawable(id,null).mutate();val size=(24*density).toInt();icon.setBounds(0,0,size,size);icon.setTint(if(dark) 0xffeeeeee.toInt() else 0xff333333.toInt());setCompoundDrawables(null,icon,null,null);compoundDrawablePadding=(3*density).toInt()}}; setTextColor(if(dark) 0xffeeeeee.toInt() else 0xff333333.toInt()); setOnClickListener{
 val current=rootInActiveWindow
 if(current?.packageName?.toString() in packages){
 val target=if(mode=="money")setOf("Деньги","Money") else setOf("Контакты","Contacts")
 if(!click(find(current!!,target))){
 if(click(find(current,names[2],true))){pending=mode;pendingUntil=android.os.SystemClock.uptimeMillis()+3500;clear()}
 else Toast.makeText(this@PanelService,"Раздел не найден",Toast.LENGTH_SHORT).show()
 }
 }
 };setOnLongClickListener{anchor->
 quickMenu?.dismiss()
 val popup=PopupMenu(this@PanelService,anchor)
 listOf("Деньги","Контакты","Оригинальные новости","Настройки").forEachIndexed{i,t->popup.menu.add(0,i,i,t)}
 popup.setOnMenuItemClickListener{item->
 if(item.itemId==3){startActivity(android.content.Intent(this@PanelService,MainActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))}
 else {getSharedPreferences("ui",MODE_PRIVATE).edit().putString("mode",listOf("money","contacts","original")[item.itemId]).apply();handler.post{refresh()}}
 true
 }
 popup.setOnDismissListener{if(quickMenu===popup)quickMenu=null}
 quickMenu=popup
 runCatching{popup.show()}.onFailure{quickMenu=null;startActivity(android.content.Intent(this@PanelService,MainActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))}
 true
 }},LinearLayout.LayoutParams(-1,-1))
 val params=WindowManager.LayoutParams(bounds.width(),bounds.height(),WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT).apply{gravity=Gravity.TOP or Gravity.LEFT; flags=flags or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN; x=bounds.left;y=bounds.top}
 runCatching{wm.addView(view,params)}.onSuccess{panel=view;lastBounds=Rect(bounds);lastMode=mode}
 }
}