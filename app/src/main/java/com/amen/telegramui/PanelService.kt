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
 private val wm get()=getSystemService(Context.WINDOW_SERVICE) as WindowManager
 private val packages=setOf("org.telegram.messenger","org.telegram.messenger.web")
 private val names=listOf(setOf("Новости","News"),setOf("Чаты","Chats"),setOf("Настройки","Settings"),setOf("Профиль","Profile"))
 private val tick=object:Runnable { override fun run(){ refresh(); handler.postDelayed(this,350) } }
 override fun onServiceConnected(){ handler.post(tick) }
 override fun onAccessibilityEvent(event:AccessibilityEvent?){ if(event?.eventType==AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && event.packageName?.toString() !in packages && event.packageName?.toString()!=packageName) clear() }
 override fun onInterrupt(){ clear() }
 override fun onDestroy(){ handler.removeCallbacks(tick); clear(); super.onDestroy() }
 private fun clear(){ panel?.let { runCatching { wm.removeViewImmediate(it) } }; panel=null; lastBounds=null }
 private fun find(root:AccessibilityNodeInfo, labels:Set<String>):AccessibilityNodeInfo? {
 val q=java.util.ArrayDeque<AccessibilityNodeInfo>(); q.add(root); var count=0
 while(q.isNotEmpty() && count++<1500){ val n=q.removeFirst()
 if(n.isVisibleToUser && (n.text?.toString() in labels || n.contentDescription?.toString() in labels)) return n
 for(i in 0 until n.childCount) n.getChild(i)?.let{q.add(it)}
 }; return null
 }
 private fun refresh(){
 if(!getSharedPreferences("ui",MODE_PRIVATE).getBoolean("enabled",false)){clear();return}
 val root=rootInActiveWindow ?: run {clear();return}
 if(root.packageName?.toString() !in packages){clear();return}
 val nodes=names.map { find(root,it) }
 if(nodes.any{it==null}){clear();return}
 val rects=nodes.map { Rect().apply{it!!.getBoundsInScreen(this)} }
 val screen=Rect().apply{root.getBoundsInScreen(this)}
 if(rects.any{it.isEmpty || it.centerY()<screen.top+screen.height()*0.7} || rects.zipWithNext().any{(a,b)->a.centerX()>=b.centerX()} || rects.any{kotlin.math.abs(it.centerY()-rects[0].centerY())>48}){clear();return}
 val density=resources.displayMetrics.density
 val bounds=Rect(rects.first()); rects.drop(1).forEach{bounds.union(it)}
 bounds.left=screen.left+(12*density).toInt(); bounds.right=screen.right-(12*density).toInt()
 bounds.top=(bounds.top-72*density).toInt().coerceAtLeast(screen.top); bounds.bottom=(bounds.bottom+8*density).toInt().coerceAtMost(screen.bottom)
 if(panel!=null && lastBounds==bounds)return
 clear()
 val dark=(resources.configuration.uiMode and 48)==32
 val view=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER; background=android.graphics.drawable.GradientDrawable().apply{setColor(if(dark) 0xff202124.toInt() else 0xffffffff.toInt()); cornerRadius=28*density}; elevation=4*density}
 for(i in 1..3){view.addView(TextView(this).apply{text=listOf("","●","⚙","◉")[i]+"\n"+names[i].first(); gravity=Gravity.CENTER; textSize=14f; setTextColor(if(dark) 0xffeeeeee.toInt() else 0xff333333.toInt()); setOnClickListener{
 val current=rootInActiveWindow
 if(current?.packageName?.toString() in packages){val node=find(current!!,names[i]); var target=node; while(target!=null && !target.isClickable)target=target.parent; target?.performAction(AccessibilityNodeInfo.ACTION_CLICK)}
 }},LinearLayout.LayoutParams(0,-1,1f))}
 val params=WindowManager.LayoutParams(bounds.width(),bounds.height(),WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT).apply{gravity=Gravity.TOP or Gravity.LEFT; flags=flags or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN; x=bounds.left;y=bounds.top}
 runCatching{wm.addView(view,params)}.onSuccess{panel=view;lastBounds=Rect(bounds)}
 }
}