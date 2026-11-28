package com.example.liquidglass
import androidx.compose.ui.geometry.Offset
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity(), SensorEventListener {
 private val tx=mutableFloatStateOf(0f); private val ty=mutableFloatStateOf(0f)
 private lateinit var sm:SensorManager; private var sensor:Sensor?=null
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);WindowCompat.setDecorFitsSystemWindows(window,false)
  window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT));window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
  sm=getSystemService(Context.SENSOR_SERVICE) as SensorManager;sensor=sm.getDefaultSensor(Sensor.TYPE_GRAVITY)?:sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
  setContent{MaterialTheme{Launcher(tx.floatValue,ty.floatValue)}} }
 override fun onResume(){super.onResume();sensor?.let{sm.registerListener(this,it,SensorManager.SENSOR_DELAY_UI)}}
 override fun onPause(){sm.unregisterListener(this);super.onPause()}
 override fun onSensorChanged(e:SensorEvent){val d=if(e.sensor.type==Sensor.TYPE_GRAVITY)9.81f else SensorManager.GRAVITY_EARTH
  tx.floatValue=tx.floatValue*.8f+(e.values[0]/d).coerceIn(-.7f,.7f)*.2f;ty.floatValue=ty.floatValue*.8f+(e.values[1]/d).coerceIn(-.7f,.7f)*.2f}
 override fun onAccuracyChanged(sensor:Sensor?,accuracy:Int)=Unit
}
data class AppEntry(val label:String,val pkg:String,val icon:Bitmap)

@Composable private fun Launcher(tx:Float,ty:Float){
 val ctx=LocalContext.current;val apps=remember{findApps(ctx)};var drawer by remember{mutableStateOf(false)};var query by remember{mutableStateOf("")};var now by remember{mutableStateOf(Date())}
 LaunchedEffect(Unit){while(true){delay(30000);now=Date()}};BackHandler(drawer){drawer=false;query=""}
 Box(Modifier.fillMaxSize()){
  Box(Modifier.fillMaxSize().background(Color(0x18071320)))
  Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).padding(horizontal=18.dp)){
   if(drawer){
    Row(Modifier.fillMaxWidth().padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically){Text("‹",Modifier.clickable{drawer=false;query=""}.padding(end=14.dp),color=Color.White,fontSize=34.sp)
     Column{Text("Все приложения",color=Color.White,fontSize=22.sp,fontWeight=FontWeight.SemiBold);Text("${apps.size} · блики от наклона",color=Color.White.copy(.8f),fontSize=12.sp)}}
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(.22f)).padding(12.dp)){
     Text("⌕  ",color=Color.White,fontSize=19.sp);BasicTextField(query,{query=it},singleLine=true,textStyle=androidx.compose.ui.text.TextStyle(color=Color.White,fontSize=16.sp),decorationBox={inner->Box{if(query.isEmpty())Text("Поиск приложений",color=Color.White.copy(.7f));inner()}})}
    val filtered=apps.filter{it.label.contains(query,true)||it.pkg.contains(query,true)}
    LazyVerticalGrid(GridCells.Fixed(4),Modifier.weight(1f).fillMaxWidth().padding(top=14.dp),horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
     items(filtered,key={it.pkg}){a->GlassIcon(a,tx,ty){launch(ctx,a.pkg)}}}
   }else{
    Text(SimpleDateFormat("h:mm",Locale.getDefault()).format(now),color=Color.White,fontSize=42.sp,fontWeight=FontWeight.Light,modifier=Modifier.padding(top=10.dp))
    val day=SimpleDateFormat("EEE",Locale.getDefault()).format(now).uppercase(Locale.getDefault());val date=SimpleDateFormat("MMMM d",Locale.getDefault()).format(now).uppercase(Locale.getDefault())
    Column(Modifier.fillMaxWidth().padding(top=8.dp).clip(RoundedCornerShape(25.dp)).background(Brush.linearGradient(listOf(Color.White.copy(.48f),Color.White.copy(.13f),Color.White.copy(.20f)),Offset(tx*150f,ty*90f),Offset(420f-tx*100f,180f-ty*70f))).padding(16.dp)){
     Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(day,color=Color.White,fontWeight=FontWeight.SemiBold);Text(date,color=Color.White.copy(.85f),fontSize=12.sp)}
     Text(SimpleDateFormat("d",Locale.getDefault()).format(now),color=Color.White,fontSize=34.sp,fontWeight=FontWeight.Light);Text("M     T     W     T     F     S     S",color=Color.White.copy(.9f),fontSize=12.sp)}
    Text("Приложения",Modifier.padding(top=18.dp,bottom=10.dp),color=Color.White,fontSize=14.sp)
    LazyVerticalGrid(GridCells.Fixed(4),Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
     items(apps.take(12),key={it.pkg}){a->GlassIcon(a,tx,ty){launch(ctx,a.pkg)}}}
    Row(Modifier.fillMaxWidth().padding(bottom=10.dp).clip(RoundedCornerShape(25.dp)).background(Color.White.copy(.21f)).clickable{drawer=true}.padding(14.dp),horizontalArrangement=Arrangement.Center){Text("⌕   Все приложения",color=Color.White,fontSize=16.sp)}
   }
  }
 }
}

@Composable private fun GlassIcon(a:AppEntry,tx:Float,ty:Float,onClick:()->Unit){
 val s=Offset(tx*36f,ty*36f);val e=Offset(76f-tx*28f,76f-ty*28f)
 Column(Modifier.fillMaxWidth().clickable(onClick=onClick),horizontalAlignment=Alignment.CenterHorizontally){
  Box(Modifier.size(62.dp).clip(RoundedCornerShape(19.dp)).background(Color.White.copy(.22f)).background(Brush.linearGradient(listOf(Color.White.copy(.35f),Color.White.copy(.08f),Color(0x22304060)),s,e),RoundedCornerShape(19.dp)),contentAlignment=Alignment.Center){
   Image(a.icon.asImageBitmap(),null,Modifier.fillMaxSize().padding(4.dp).offset(x=(-tx*2.5f).dp,y=(-ty*2.5f).dp).clip(RoundedCornerShape(15.dp)),contentScale=ContentScale.Fit)
   Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color.White.copy(.25f),Color.Transparent,Color(0x22101830)),s,e),RoundedCornerShape(19.dp)))
   Surface(Modifier.fillMaxSize(),color=Color.Transparent,shape=RoundedCornerShape(19.dp),border=BorderStroke(1.dp,Color.White.copy(.65f))){}
   Box(Modifier.fillMaxWidth(.6f).height(3.dp).align(Alignment.TopCenter).clip(RoundedCornerShape(50)).background(Color.White.copy(.75f)))}
  Spacer(Modifier.height(5.dp));Text(a.label,color=Color.White,fontSize=10.sp,maxLines=1,overflow=TextOverflow.Ellipsis)}
}
private fun findApps(ctx:Context):List<AppEntry>{val pm=ctx.packageManager;val i=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
 @Suppress("DEPRECATION") val r:List<ResolveInfo> = if(Build.VERSION.SDK_INT>=33)pm.queryIntentActivities(i,PackageManager.ResolveInfoFlags.of(0)) else pm.queryIntentActivities(i,0)
 return r.mapNotNull{item->val p=item.activityInfo?.packageName?:return@mapNotNull null;try{AppEntry(item.loadLabel(pm).toString(),p,toBitmap(item.loadIcon(pm),192))}catch(_:Exception){null}}.distinctBy{it.pkg}.sortedBy{it.label.lowercase(Locale.getDefault())}}
private fun launch(ctx:Context,pkg:String){try{ctx.packageManager.getLaunchIntentForPackage(pkg)?.let(ctx::startActivity)}catch(_:Exception){}}
private fun toBitmap(d:Drawable,size:Int):Bitmap{val b=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);val c=Canvas(b);val old=android.graphics.Rect(d.bounds);d.setBounds(0,0,size,size);d.draw(c);d.bounds=old;return b}
