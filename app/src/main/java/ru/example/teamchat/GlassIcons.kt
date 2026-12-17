package ru.example.teamchat

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp

@Composable
internal fun GlassIcon(imageVector:ImageVector,contentDescription:String?,modifier:Modifier=Modifier,
                      tint:Color=LocalContentColor.current) {
    val name=imageVector.name.substringAfterLast('.')
    if(name !in listOf("Forum","Contacts","Work","Person","Delete","PushPin")) {
        Icon(imageVector,contentDescription,modifier,tint=tint)
        return
    }
    val desc=contentDescription
    val accent=MaterialTheme.colorScheme.primary
    val fill=if(name=="Delete") tint.copy(alpha=.42f) else accent.copy(alpha=.35f)
    Canvas(modifier.size(24.dp).then(if(desc==null)Modifier else Modifier.semantics {this.contentDescription=desc})) {
        val factor=size.minDimension/24f
        val pen=Stroke(width=1.8f,cap=StrokeCap.Round,join=StrokeJoin.Round)
        scale(factor,factor,pivot=Offset.Zero) {
            fun box(x:Float,y:Float,w:Float,h:Float,r:Float){
                drawRoundRect(fill,Offset(x,y),Size(w,h),CornerRadius(r))
                drawRoundRect(tint,Offset(x,y),Size(w,h),CornerRadius(r),style=pen)
            }
            fun line(x:Float,y:Float,u:Float,v:Float)=drawLine(tint,Offset(x,y),Offset(u,v),1.8f,StrokeCap.Round)
            fun shape(p:Path){drawPath(p,fill);drawPath(p,tint,style=pen)}
            when(name){
                "Forum" -> {
                    shape(Path().apply{
                        moveTo(4f,14f);cubicTo(-1f,9f,3f,3f,10f,3f)
                        cubicTo(21f,3f,21f,17f,9f,16f)
                        lineTo(4f,19f);close()
                    })
                    drawPath(Path().apply{moveTo(20f,9f);quadraticBezierTo(24f,14f,20f,18f)
                        lineTo(20f,21f);lineTo(16f,19f);lineTo(13f,19f)},tint,style=pen)
                    for(x in listOf(6f,10f,14f)) drawCircle(tint,1f,Offset(x,9.5f))
                }
                "Work" -> {
                    box(2f,7f,20f,14f,3f)
                    drawPath(Path().apply{moveTo(8f,7f);lineTo(8f,5f);quadraticBezierTo(8f,3f,10f,3f)
                        lineTo(14f,3f);quadraticBezierTo(16f,3f,16f,5f);lineTo(16f,7f)},tint,style=pen)
                    line(2f,12f,12f,14f);line(12f,14f,22f,12f);line(12f,13f,12f,15f)
                }
                "Person" -> {
                    drawCircle(fill,4.2f,Offset(12f,7f));drawCircle(tint,4.2f,Offset(12f,7f),style=pen)
                    shape(Path().apply{moveTo(3f,20f);cubicTo(3f,11f,21f,11f,21f,20f)
                        quadraticBezierTo(21f,21f,19f,21f);lineTo(5f,21f);close()})
                }
                "Contacts" -> {
                    box(5f,2f,16f,20f,3f)
                    for(y in listOf(7f,12f,17f))line(2f,y,7f,y)
                    drawCircle(tint,2.4f,Offset(13.5f,9f))
                    drawPath(Path().apply{moveTo(10f,16f);cubicTo(10f,12f,17f,12f,17f,16f)},tint,style=pen)
                }
                "Delete" -> {
                    box(5f,6f,14f,16f,3f);line(3f,6f,21f,6f);line(9f,3f,15f,3f)
                    line(10f,10f,10f,18f);line(14f,10f,14f,18f)
                }
                "PushPin" -> rotate(36f,pivot=Offset(12f,12f)){
                    shape(Path().apply{moveTo(6f,3f);lineTo(18f,3f);lineTo(16f,6f);lineTo(16f,11f)
                        lineTo(19f,15f);lineTo(5f,15f);lineTo(8f,11f);lineTo(8f,6f);close()})
                    line(12f,15f,12f,22f)
                }
            }
        }
    }
}
