package com.amen.telegramui
import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.widget.*
class MainActivity: Activity() {
 override fun onCreate(savedInstanceState: Bundle?) {
 super.onCreate(savedInstanceState)
 val p = getSharedPreferences("ui", MODE_PRIVATE)
 val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32,80,32,32) }
 layout.addView(TextView(this).apply { text="Amen Telegram UI 0.1.3\nЭкспериментальная замена панели. Не изменяет Telegram."; textSize=22f })
 layout.addView(Switch(this).apply { text="Скрывать новости"; isChecked=p.getBoolean("enabled",false); setOnCheckedChangeListener { _,v -> p.edit().putBoolean("enabled",v).apply() } })
 val modes=listOf("money","contacts","original")
 val group=RadioGroup(this)
 listOf("Деньги","Контакты","Оригинал").forEachIndexed { i,label -> group.addView(RadioButton(this).apply{id=100+i;text=label}) }
 group.check(100+modes.indexOf(p.getString("mode","money")).coerceAtLeast(0))
 group.setOnCheckedChangeListener { _,id -> if(id in 100..102)p.edit().putString("mode",modes[id-100]).apply() }
 layout.addView(group)
 layout.addView(Button(this).apply { text="Настройки специальных возможностей"; setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } })
 layout.addView(Button(this).apply { text="Настройки батареи"; setOnClickListener { startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) } })
 layout.addView(TextView(this).apply { text="После включения службы Android восстанавливает её после перезагрузки. На Samsung при необходимости исключите приложение из спящих приложений и установите режим батареи «Без ограничений»." })
 setContentView(layout)
 }
}