package com.autofish.app.engine

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.math.max

/** Predicts the moment a moving ring reaches the calibrated perfect radius. */
class AutoFishEngine(private val onTap: (Float,Float)->Unit, private val onStatus:(String)->Unit) {
    private val detector=RingDetector()
    private data class Sample(val time:Long,val radius:Float,val x:Float,val y:Float)
    private val yellowSamples=ArrayDeque<Sample>()
    private val pinkSamples=ArrayDeque<Sample>()
    private var lastTap=0L
    private var lastSeen=0L
    private var targetRadius=92f // calibration default; user can tune in settings in next iteration
    private var armed=true
    private var cooldownMs=260L

    @Synchronized fun process(frame: Bitmap, timestamp:Long=System.nanoTime()/1_000_000L) {
        val obs=detector.detect(frame)
        val y=obs.yellow; val p=obs.pink; val target=obs.target
        if(y==null && p==null) { if(timestamp-lastSeen>1200) onStatus("正在寻找钓鱼判定圈…"); return }
        lastSeen=timestamp
        val active= if(p!=null) p else y!!
        val samples=if(p!=null) pinkSamples else yellowSamples
        samples.addLast(Sample(timestamp,active.radius,active.x,active.y))
        while(samples.size>6) samples.removeFirst()
        if(samples.size<3) { onStatus("已识别圆圈，正在估算速度…"); return }
        val a=samples.first(); val z=samples.last(); val dt=(z.time-a.time).coerceAtLeast(1L).toFloat()
        val velocity=(z.radius-a.radius)/dt // px/ms; signed so expanding and shrinking rings both work
        val accel=if(samples.size>=4) {
            val mid=samples.elementAt(samples.size/2); val d1=(mid.time-a.time).coerceAtLeast(1L); val d2=(z.time-mid.time).coerceAtLeast(1L)
            ((z.radius-mid.radius)/d2-(mid.radius-a.radius)/d1)/max(1f,dt/2f)
        } else 0f
        val delta=targetRadius-active.radius
        val t=if(abs(velocity)<0.008f) Float.POSITIVE_INFINITY else delta/velocity
        val corrected=if(t.isFinite() && t>0) t - 0.5f*accel*t*t/velocity else t
        val window=if(p!=null) 24f else 32f
        val eta=corrected
        onStatus("${if(p!=null)"粉圈" else "黄圈"}追踪中 · 速度 ${"%.3f".format(velocity)} px/ms · 预计 ${if(eta.isFinite())"%.0f".format(eta) else "—"} ms")
        if(armed && eta.isFinite() && eta in 0f..window && timestamp-lastTap>cooldownMs) {
            val tapX=target?.x ?: active.x; val tapY=target?.y ?: active.y
            onTap(tapX, tapY); lastTap=timestamp; armed=false
            onStatus("已触发 · 等待下一轮判定")
        }
        if(!armed && abs(delta)>window*max(abs(velocity),0.01f)*2f) armed=true
    }
}
