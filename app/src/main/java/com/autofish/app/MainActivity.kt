package com.autofish.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.autofish.app.capture.CaptureService
import com.autofish.app.capture.FishState
import com.autofish.app.service.FishAccessibilityService

class MainActivity : ComponentActivity() {
    private lateinit var status:TextView
    private lateinit var rootSwitch:Switch
    private val captureLauncher=registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if(result.resultCode==Activity.RESULT_OK && result.data!=null) {
            val i=Intent(this,CaptureService::class.java).apply {
                putExtra("resultCode",result.resultCode); putExtra("data",result.data); putExtra("root",rootSwitch.isChecked)
            }
            ContextCompat.startForegroundService(this,i)
            status.text="屏幕采集已授权，正在启动识别…"
        } else status.text="未获得屏幕采集权限"
    }
    override fun onCreate(savedInstanceState:Bundle?) { super.onCreate(savedInstanceState); buildUi() }
    private fun buildUi() {
        val root=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(40,42,40,28); setBackgroundColor(0xFF101827.toInt()) }
        fun label(text:String,size:Float,color:Int=0xFFFFFFFF.toInt())=TextView(this).apply { this.text=text; textSize=size; setTextColor(color) }
        root.addView(label("AutoFish",30f))
        root.addView(label("智能钓鱼助手 · Android 原生版",14f,0xFF9BA9BD.toInt()).apply { setPadding(0,4,0,28) })
        val card=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(22,20,22,20); setBackgroundColor(0xFF1C293B.toInt()) }
        card.addView(label("运行状态",13f,0xFF9BA9BD.toInt()))
        status=label(FishState.status,18f).apply { setPadding(0,8,0,18) }; card.addView(status)
        root.addView(card)
        rootSwitch=Switch(this).apply { text="优先使用 Root 触控（KernelSU）"; setTextColor(-1); isChecked=false; setPadding(0,26,0,12) }
        root.addView(rootSwitch)
        val note=label("关闭时使用无障碍手势。两种模式均需用户主动授权；Root 模式需要授予 su 权限。",13f,0xFF9BA9BD.toInt())
        root.addView(note)
        fun button(text:String, action:()->Unit) { root.addView(Button(this).apply { this.text=text; setOnClickListener { action() } },LinearLayout.LayoutParams(-1,-2).apply { topMargin=14 }) }
        button("① 开启无障碍服务") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        button("② 开始识别与自动判定") {
            if(!rootSwitch.isChecked && FishAccessibilityService.instance==null) { status.text="请先开启 AutoFish 无障碍服务"; startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); return@button }
            val mgr=getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            captureLauncher.launch(mgr.createScreenCaptureIntent())
        }
        button("停止自动钓鱼") { startService(Intent(this,CaptureService::class.java).setAction("STOP")); status.text="已发送停止指令" }
        button("悬浮窗权限设置") { if(!Settings.canDrawOverlays(this)) startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) else status.text="悬浮窗权限已授予" }
        root.addView(View(this),LinearLayout.LayoutParams(1,0,1f))
        root.addView(label("版本 0.1.0 · 识别算法处于实机校准阶段",12f,0xFF718198.toInt()))
        setContentView(ScrollView(this).apply { addView(root) })
    }
    override fun onResume() { super.onResume(); if(::status.isInitialized) status.text=FishState.status }
}
