package ir.baios.toolbox.media

import android.graphics.*
import kotlin.math.hypot
import kotlin.math.roundToInt

internal fun colorKey(b:Bitmap,x:Int,y:Int,tolerance:Int):Bitmap{
    require(x in 0 until b.width && y in 0 until b.height && tolerance in 0..180)
    val key=b.getPixel(x,y);val kr=Color.red(key);val kg=Color.green(key);val kb=Color.blue(key)
    val pixels=IntArray(b.width*b.height);b.getPixels(pixels,0,b.width,0,0,b.width,b.height)
    for(i in pixels.indices){
        val p=pixels[i];val dr=Color.red(p)-kr;val dg=Color.green(p)-kg;val db=Color.blue(p)-kb
        if(dr*dr+dg*dg+db*db<=tolerance*tolerance)pixels[i]=0
    }
    return Bitmap.createBitmap(pixels,b.width,b.height,Bitmap.Config.ARGB_8888)
}
internal fun brightnessContrast(b:Bitmap,brightness:Int,contrast:Int):Bitmap{
    require(brightness in 0..200&&contrast in 0..200)
    val gain=contrast/100f;val shift=(1-gain)*127.5f+(brightness-100)*2.55f
    val matrix=ColorMatrix(floatArrayOf(gain,0f,0f,0f,shift,0f,gain,0f,0f,shift,0f,0f,gain,0f,shift,0f,0f,0f,1f,0f))
    return newBitmap(b.width,b.height).also{Canvas(it).drawBitmap(b,0f,0f,Paint(Paint.ANTI_ALIAS_FLAG).apply{colorFilter=ColorMatrixColorFilter(matrix)})}
}
internal fun perspective(b:Bitmap,src:FloatArray):Bitmap{
    require(src.size==8 && src.indices.all{i->src[i].isFinite() && src[i]>=0 && src[i]<(if(i%2==0)b.width else b.height)})
    fun dist(i:Int,j:Int)=hypot((src[2*i]-src[2*j]).toDouble(),(src[2*i+1]-src[2*j+1]).toDouble())
    val cross=(0..3).map{i->val j=(i+1)%4;val k=(i+2)%4;(src[2*j]-src[2*i])*(src[2*k+1]-src[2*j+1])-(src[2*j+1]-src[2*i+1])*(src[2*k]-src[2*j])}
    require(cross.all{it>1f} || cross.all{it< -1f})
    val w=((dist(0,1)+dist(2,3))/2).roundToInt().coerceIn(2,MAX_SIDE)
    val h=((dist(0,3)+dist(1,2))/2).roundToInt().coerceIn(2,MAX_SIDE)
    val dst=floatArrayOf(0f,0f,w-1f,0f,w-1f,h-1f,0f,h-1f)
    val transform=Matrix();require(transform.setPolyToPoly(src,0,dst,0,4))
    return newBitmap(w,h).also{out->Canvas(out).drawBitmap(b,transform,Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))}
}
