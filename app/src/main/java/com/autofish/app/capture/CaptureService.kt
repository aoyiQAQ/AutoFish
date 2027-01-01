package com.autofish.app.capture

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.util.DisplayMetrics
import android.util.Log
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.autofish.app.engine.AutoFishEngine
import com.autofish.app.service.TapController
import java.util.concurrent.Executors

class CaptureService: Service() {
    private var projection:MediaProjection?=null
    private var display:VirtualDisplay?=null
    private var reader:ImageReader?=null
    private val worker=Executors.newSingleThreadExecutor()
    private var engine:AutoFishEngine?=null
    @Volatile private var processing=false
    override fun onBind(intent:Intent?):IBinder?=null
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int {
        startForeground(42,notification())
        if(intent?.action=="STOP") { stopSelf(); return START_NOT_STICKY }
        val code=intent?.getIntExtra("resultCode",0) ?: 0
        val data=extractData(intent)
        TapController.useRoot=intent?.getBooleanExtra("root",false) ?: false
        if(data!=null && projection==null) startCapture(code,data)
        return START_STICKY
    }
    @Suppress("DEPRECATION")
    private fun extractData(intent:Intent?):Intent? = if(Build.VERSION.SDK_INT>=33) intent?.getParcelableExtra("data",Intent::class.java) else intent?.getParcelableExtra("data")

    private fun startCapture(code:Int,data:Intent) {
        try {
            val wm=getSystemService(WINDOW_SERVICE) as WindowManager
            val metrics=DisplayMetrics()
            @Suppress("DEPRECATION") wm.defaultDisplay.getRealMetrics(metrics)
            val width=metrics.widthPixels; val height=metrics.heightPixels; val density=metrics.densityDpi
            val manager=getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection=manager.getMediaProjection(code,data)
            reader=ImageReader.newInstance(width,height,PixelFormat.RGBA_8888,3)
            engine=AutoFishEngine({x,y->TapController.tap(x,y)},{s->FishState.status=s})
            reader!!.setOnImageAvailableListener({ r ->
                val image=try { r.acquireLatestImage() } catch(_:Exception){null} ?: return@setOnImageAvailableListener
                if(processing) { image.close(); return@setOnImageAvailableListener }
                processing=true
                try {
                    val plane=image.planes[0]; val buffer=plane.buffer; val pixelStride=plane.pixelStride; val rowStride=plane.rowStride
                    val rowPadding=rowStride-pixelStride*width
                    val padded=Bitmap.createBitmap(width+rowPadding/pixelStride,height,Bitmap.Config.ARGB_8888)
                    padded.copyPixelsFromBuffer(buffer)
                    val bitmap=Bitmap.createBitmap(padded,0,0,width,height)
                    padded.recycle(); worker.execute { try { engine?.process(bitmap) } finally { bitmap.recycle(); processing=false } }
                } catch(e:Exception) { processing=false; Log.e("AutoFish","Frame processing error",e) } finally { image.close() }
            },null)
            projection!!.registerCallback(object:MediaProjection.Callback(){ override fun onStop(){ stopSelf() } },null)
            display=projection!!.createVirtualDisplay("AutoFishCapture",width,height,density,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader!!.surface,null,null)
            FishState.status="屏幕识别已启动"
        } catch(e:Exception) { Log.e("AutoFish","Capture start failed",e); FishState.status="启动失败：${e.message}"; stopSelf() }
    }
    private fun notification():Notification {
        val channel="autofish_capture"
        if(Build.VERSION.SDK_INT>=26) getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(channel,"AutoFish 屏幕识别",NotificationManager.IMPORTANCE_LOW))
        return NotificationCompat.Builder(this,channel).setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("AutoFish 正在运行").setContentText("正在识别钓鱼判定圈").setOngoing(true).build()
    }
    override fun onDestroy() { display?.release(); reader?.close(); projection?.stop(); worker.shutdown(); super.onDestroy() }
}
object FishState { @Volatile var status:String="尚未启动" }
