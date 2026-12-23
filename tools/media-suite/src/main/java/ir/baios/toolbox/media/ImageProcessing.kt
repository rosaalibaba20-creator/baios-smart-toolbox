package ir.baios.toolbox.media

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

internal const val MAX_SIDE = 2048
private const val MAX_FILE = 40L * 1024L * 1024L

internal data class ImageInput(val bitmap: Bitmap, val originalWidth: Int, val originalHeight: Int, val bytes: Long?, val mime: String?)
internal data class ExportData(val bytes: ByteArray, val mime: String, val filename: String, val preview: Bitmap? = null)

internal fun ContentResolver.sizeOf(uri: Uri): Long? = query(uri, arrayOf(OpenableColumns.SIZE),null,null,null)?.use {
    if(it.moveToFirst() && !it.isNull(0)) it.getLong(0) else null
}

internal fun readImage(resolver: ContentResolver, uri: Uri, maxSide: Int = MAX_SIDE): ImageInput {
    val bytes=resolver.sizeOf(uri)
    require(bytes==null || bytes<=MAX_FILE)
    val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true}
    resolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,bounds)}
    require(bounds.outWidth>0 && bounds.outHeight>0)
    val orientation=runCatching {
        resolver.openInputStream(uri)?.use{ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION,ExifInterface.ORIENTATION_NORMAL)}
    }.getOrNull()?:ExifInterface.ORIENTATION_NORMAL
    var sample=1
    while(maxOf(bounds.outWidth,bounds.outHeight)/sample>maxSide*2 && sample<32768) sample*=2
    val opts=BitmapFactory.Options().apply{inSampleSize=sample;inPreferredConfig=Bitmap.Config.ARGB_8888}
    val decoded=resolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,opts)}?:error("decode")
    val matrix=Matrix()
    when(orientation) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL->matrix.setScale(-1f,1f)
        ExifInterface.ORIENTATION_ROTATE_180->matrix.setRotate(180f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL->matrix.setScale(1f,-1f)
        ExifInterface.ORIENTATION_TRANSPOSE->{matrix.setRotate(90f);matrix.postScale(-1f,1f)}
        ExifInterface.ORIENTATION_ROTATE_90->matrix.setRotate(90f)
        ExifInterface.ORIENTATION_TRANSVERSE->{matrix.setRotate(-90f);matrix.postScale(-1f,1f)}
        ExifInterface.ORIENTATION_ROTATE_270->matrix.setRotate(-90f)
    }
    val corrected=if(matrix.isIdentity) decoded else Bitmap.createBitmap(decoded,0,0,decoded.width,decoded.height,matrix,true)
    val fitted=fitBitmap(corrected,maxSide)
    return ImageInput(fitted,bounds.outWidth,bounds.outHeight,bytes,resolver.getType(uri))
}

internal fun fitBitmap(bitmap:Bitmap, max:Int):Bitmap {
    val largest=maxOf(bitmap.width,bitmap.height)
    if(largest<=max)return bitmap
    val s=max.toDouble()/largest
    return Bitmap.createScaledBitmap(bitmap,(bitmap.width*s).roundToInt().coerceAtLeast(1),(bitmap.height*s).roundToInt().coerceAtLeast(1),true)
}
internal fun newBitmap(w:Int,h:Int):Bitmap {
    require(w in 1..MAX_SIDE && h in 1..MAX_SIDE)
    return Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
}
internal fun copyImage(b:Bitmap):Bitmap = newBitmap(b.width,b.height).also{Canvas(it).drawBitmap(b,0f,0f,null)}
internal fun rotate(b:Bitmap,deg:Int):Bitmap {
    require(deg in listOf(90,180,270))
    return Bitmap.createBitmap(b,0,0,b.width,b.height,Matrix().apply{postRotate(deg.toFloat())},true)
}
internal fun crop(b:Bitmap,left:Int,top:Int,right:Int,bottom:Int):Bitmap {
    require(left>=0&&top>=0&&right>=0&&bottom>=0)
    val w=b.width-left-right;val h=b.height-top-bottom
    require(w>0&&h>0)
    return Bitmap.createBitmap(b,left,top,w,h)
}
internal fun grayscale(b:Bitmap):Bitmap= newBitmap(b.width,b.height).also { out->
    val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{colorFilter=ColorMatrixColorFilter(ColorMatrix().apply{setSaturation(0f)})}
    Canvas(out).drawBitmap(b,0f,0f,paint)
}
internal fun opacity(b:Bitmap,percent:Int):Bitmap {
    require(percent in 0..100)
    return newBitmap(b.width,b.height).also { Canvas(it).drawBitmap(b,0f,0f,Paint(Paint.ANTI_ALIAS_FLAG).apply{alpha=(255*percent/100f).roundToInt()}) }
}
internal fun border(b:Bitmap,px:Int,color:Int):Bitmap {
    require(px in 1..100 && b.width>px*2 && b.height>px*2)
    return copyImage(b).also { out->
        val c=Canvas(out);val p=Paint(Paint.ANTI_ALIAS_FLAG).apply{this.color=color}
        c.drawRect(0f,0f,out.width.toFloat(),px.toFloat(),p)
        c.drawRect(0f,(out.height-px).toFloat(),out.width.toFloat(),out.height.toFloat(),p)
        c.drawRect(0f,0f,px.toFloat(),out.height.toFloat(),p)
        c.drawRect((out.width-px).toFloat(),0f,out.width.toFloat(),out.height.toFloat(),p)
    }
}
internal fun cover(b:Bitmap,x:Int,y:Int,w:Int,h:Int):Bitmap {
    require(x>=0&&y>=0&&w>0&&h>0&&x+w<=b.width&&y+h<=b.height)
    return copyImage(b).also { Canvas(it).drawRect(x.toFloat(),y.toFloat(),(x+w).toFloat(),(y+h).toFloat(),Paint().apply{color=Color.BLACK}) }
}
internal fun watermark(b:Bitmap,text:String):Bitmap {
    require(text.isNotBlank()&&text.length<=120)
    return copyImage(b).also { out->
        val canvas=Canvas(out);val size=(out.width/20f).coerceIn(12f,60f)
        val p=TextPaint(Paint.ANTI_ALIAS_FLAG).apply{color=Color.WHITE;textSize=size;setShadowLayer(2f,1f,1f,Color.BLACK)}
        val width=(out.width*.9f).roundToInt().coerceAtLeast(1)
        val layout=StaticLayout.Builder.obtain(text,0,text.length,p,width).setAlignment(Layout.Alignment.ALIGN_CENTER).setMaxLines(3).build()
        canvas.save();canvas.translate((out.width-width)/2f,(out.height-layout.height-size).coerceAtLeast(0f));layout.draw(canvas);canvas.restore()
    }
}
@Suppress("DEPRECATION")
internal fun encode(b:Bitmap,format:String,quality:Int=92):ExportData {
    require(quality in 1..100)
    val mime=when(format){"JPEG"->"image/jpeg";"WebP"->"image/webp";else->"image/png"}
    val ext=when(format){"JPEG"->"jpg";"WebP"->"webp";else->"png"}
    val codec=when(format){"JPEG"->Bitmap.CompressFormat.JPEG;"WebP"->if(Build.VERSION.SDK_INT>=30)Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP;else->Bitmap.CompressFormat.PNG}
    val source=if(format=="JPEG")newBitmap(b.width,b.height).also{val c=Canvas(it);c.drawColor(Color.WHITE);c.drawBitmap(b,0f,0f,null)}else b
    val bytes=ByteArrayOutputStream().use{require(source.compress(codec,quality,it));it.toByteArray()}
    require(bytes.size<=30*1024*1024)
    val preview=BitmapFactory.decodeByteArray(bytes,0,bytes.size)?:error("encode")
    return ExportData(bytes,mime,"baios-image.$ext",preview)
}
internal fun colorAt(b:Bitmap,x:Int,y:Int):String {
    require(x in 0 until b.width && y in 0 until b.height)
    val color=b.getPixel(x,y)
    return String.format(java.util.Locale.ROOT,"#%06X",color and 0xFFFFFF)+"\nRGB: "+Color.red(color)+"، "+Color.green(color)+"، "+Color.blue(color)
}
internal fun decodeBarcode(b:Bitmap):String{
    val p=IntArray(b.width*b.height);b.getPixels(p,0,b.width,0,0,b.width,b.height)
    return MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(b.width,b.height,p)))).text
}
internal fun compareImages(a:Bitmap,b:Bitmap):String{
    val x=Bitmap.createScaledBitmap(a,128,128,true);val y=Bitmap.createScaledBitmap(b,128,128,true)
    val aPixels=IntArray(128*128);val bPixels=IntArray(128*128)
    x.getPixels(aPixels,0,128,0,0,128,128);y.getPixels(bPixels,0,128,0,0,128,128)
    val error=aPixels.indices.sumOf{i->
        val p=aPixels[i];val q=bPixels[i]
        (kotlin.math.abs(Color.red(p)-Color.red(q))+kotlin.math.abs(Color.green(p)-Color.green(q))+kotlin.math.abs(Color.blue(p)-Color.blue(q))).toLong()
    }.toDouble()/(aPixels.size*3*255.0)*100
    return "اندازه اول: "+a.width+" × "+a.height+"\nاندازه دوم: "+b.width+" × "+b.height+
        "\nتفاوت رنگی تقریبی: "+String.format(java.util.Locale.ROOT,"%.1f%%",error)+"\nاین مقایسه اثبات یکسان بودن فایل‌ها نیست."
}
internal fun collage(images:List<Bitmap>):Bitmap {
    require(images.size in 2..6);val rows=(images.size+1)/2;val cell=512;val out=newBitmap(1024,rows*cell);val c=Canvas(out);c.drawColor(Color.WHITE)
    images.forEachIndexed{i,b->
        val scale=minOf((cell-12).toFloat()/b.width,(cell-12).toFloat()/b.height)
        val w=b.width*scale;val h=b.height*scale;val l=(i%2)*cell+(cell-w)/2;val t=(i/2)*cell+(cell-h)/2
        c.drawBitmap(b,null,RectF(l,t,l+w,t+h),Paint(Paint.FILTER_BITMAP_FLAG))
    };return out
}
