package com.autofish.app.service

import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Build
import android.util.Log
import com.autofish.app.capture.CaptureService
import java.util.concurrent.Executors

object TapController {
    @Volatile var useRoot=false
    private val executor=Executors.newSingleThreadExecutor()
    fun tap(x:Float,y:Float) {
        if(useRoot) {
            executor.execute {
                try {
                    val process=Runtime.getRuntime().exec(arrayOf("su","-c","input tap ${x.toInt()} ${y.toInt()}"))
                    val code=process.waitFor()
                    Log.d("AutoFish","root tap exit=$code")
                } catch(e:Exception) { Log.e("AutoFish","Root tap failed",e) }
            }
        } else FishAccessibilityService.instance?.tap(x,y)
    }
}
