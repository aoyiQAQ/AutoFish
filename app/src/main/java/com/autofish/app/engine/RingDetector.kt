package com.autofish.app.engine

import android.graphics.Bitmap
import kotlin.math.*

/** Lightweight HSV colour detector. Initial thresholds are intentionally conservative and configurable. */
class RingDetector {
    data class Ring(val x: Float, val y: Float, val radius: Float, val confidence: Float)
    data class Observation(val yellow: Ring?, val pink: Ring?, val target: Ring?)

    fun detect(bitmap: Bitmap): Observation {
        val w = bitmap.width; val h = bitmap.height
        // The supplied gameplay clips place the timing UI near the right edge. Search broadly enough
        // to tolerate different aspect ratios and user-adjusted game UI positions.
        val left = (w * 0.42f).toInt().coerceAtLeast(0)
        val top = (h * 0.05f).toInt().coerceAtLeast(0)
        val right = (w * 0.995f).toInt().coerceAtMost(w)
        val bottom = (h * 0.98f).toInt().coerceAtMost(h)
        val step = max(2, min(w, h) / 360)
        val yellow = collect(bitmap, left, top, right, bottom, step, ::isYellow)
        val pink = collect(bitmap, left, top, right, bottom, step, ::isPink)
        val red = collect(bitmap, left, top, right, bottom, step, ::isRed)
        return Observation(toRing(yellow, w, h), toRing(pink, w, h), toRing(red, w, h))
    }

    private data class Cloud(val sx: Double, val sy: Double, val count: Int, val minX: Int, val minY: Int, val maxX: Int, val maxY: Int)
    private fun collect(b: Bitmap, l: Int, t: Int, r: Int, bot: Int, step: Int, predicate: (Float,Float,Float)->Boolean): Cloud? {
        var sx=0.0; var sy=0.0; var n=0; var minX=r; var minY=bot; var maxX=l; var maxY=t
        val row = IntArray(r-l)
        var y=t
        while (y<bot) {
            b.getPixels(row,0,r-l,l,y,r-l,1)
            var x=l
            while (x<r) {
                val c=row[x-l]; val rr=((c shr 16) and 255)/255f; val gg=((c shr 8) and 255)/255f; val bb=(c and 255)/255f
                val hsv=rgbToHsv(rr,gg,bb)
                if (predicate(hsv[0],hsv[1],hsv[2])) { sx+=x; sy+=y; n++; minX=min(minX,x); maxX=max(maxX,x); minY=min(minY,y); maxY=max(maxY,y) }
                x+=step
            }
            y+=step
        }
        if(n<18) return null
        val bw=maxX-minX; val bh=maxY-minY
        if(bw<10 || bh<10) return null
        return Cloud(sx/n,sy/n,n,minX,minY,maxX,maxY)
    }
    private fun toRing(c: Cloud?, w: Int, h: Int): Ring? {
        c ?: return null
        val radius=(c.maxX-c.minX+c.maxY-c.minY)/4f
        val fill=(c.count.toFloat()/(max(1,(c.maxX-c.minX)*(c.maxY-c.minY)))).coerceIn(0f,1f)
        return Ring(c.sx.toFloat(),c.sy.toFloat(),radius,(0.35f+fill).coerceIn(0f,1f))
    }
    private fun rgbToHsv(r:Float,g:Float,b:Float):FloatArray {
        val mx=max(r,max(g,b)); val mn=min(r,min(g,b)); val d=mx-mn
        var hue=when { d==0f -> 0f; mx==r -> 60f*(((g-b)/d)%6f); mx==g -> 60f*((b-r)/d+2f); else -> 60f*((r-g)/d+4f) }
        if(hue<0) hue+=360f
        return floatArrayOf(hue,if(mx==0f)0f else d/mx,mx)
    }
    private fun isYellow(h:Float,s:Float,v:Float)=h in 28f..62f && s>0.28f && v>0.72f
    private fun isPink(h:Float,s:Float,v:Float)=(h<15f || h>320f) && s>0.28f && v>0.62f
    private fun isRed(h:Float,s:Float,v:Float)=(h<9f || h>350f) && s>0.55f && v>0.45f
}
