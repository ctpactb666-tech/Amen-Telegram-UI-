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
 layout.addView(TextView(this).apply { text="Amen Telegram UI 0.1.0\nЭкспериментальная замена панели. Не изменяет Telegram."; textSize=22f })
 layout.addView(Switch(this).apply { text="Скрывать новости"; isChecked=p.getBoolean("enabled",false); setOnCheckedChangeListener { _,v -> p.edit().putBoolean("enabled",v).apply() } })
 layout.addView(Button(this).apply { text="Настройки специальных возможностей"; setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } })
 setContentView(layout)
 }
}