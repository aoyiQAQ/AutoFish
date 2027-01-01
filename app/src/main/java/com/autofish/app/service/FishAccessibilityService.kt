package com.autofish.app.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

class FishAccessibilityService : AccessibilityService() {
    companion object { @Volatile var instance:FishAccessibilityService?=null }
    override fun onServiceConnected() { instance=this }
    override fun onAccessibilityEvent(event:AccessibilityEvent?) {}
    override fun onInterrupt() {}
    override fun onDestroy() { if(instance===this) instance=null; super.onDestroy() }
    fun tap(x:Float,y:Float) {
        val path=Path().apply { moveTo(x,y) }
        val gesture=GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path,0,45)).build()
        dispatchGesture(gesture,null,null)
    }
}
