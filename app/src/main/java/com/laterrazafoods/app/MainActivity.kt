package com.laterrazafoods.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.round

private const val IVA = 0.19
private const val PPM = 0.01

data class Venta(val fecha:String,val monto:Long,val medio:String,val conIva:Boolean,val glosa:String)
data class Gasto(val fecha:String,val proveedor:String,val monto:Long,val categoria:String,val conIva:Boolean)
data class Totales(val ventas:Long,val ventasNetas:Long,val ivaDebito:Long,val gastos:Long,val ivaCredito:Long,val ivaPagar:Long,val ppm:Long)

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private val ventas=mutableListOf<Venta>()
    private val gastos=mutableListOf<Gasto>()
    private val prefs by lazy { getSharedPreferences("datos",MODE_PRIVATE) }
    private val oro=Color.rgb(218,158,22); private val negro=Color.rgb(15,15,15); private val gris=Color.rgb(245,245,245)
    private val moneda=NumberFormat.getCurrencyInstance(Locale("es","CL"))

    override fun onCreate(b:Bundle?) { super.onCreate(b); cargar(); inicio() }

    private fun inicio(){
        root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setBackgroundColor(Color.WHITE);setPadding(14,0,14,16)}
        val scroll=ScrollView(this);scroll.addView(root);setContentView(scroll)
        val top=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER;setBackgroundColor(negro);setPadding(8,8,8,4)}
        root.addView(top,lp(-1,245)); ImageView(this).apply{setImageResource(R.drawable.logo);scaleType=ImageView.ScaleType.CENTER_INSIDE}.also{top.addView(it,lp(-1,170))}
        text(root,"LA TERRAZA FOODS",27,negro,true,54); text(root,"CONTROL MENSUAL",15,oro,true,28)
        val sel=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;background=round(Color.WHITE,18);setPadding(12,4,12,4)}
        root.addView(marg(sel,0,10,0,10),lp(-1,70)); text(sel,"📅  MES ACTUAL\n      ${SimpleDateFormat("MMMM yyyy",Locale("es","CL")).format(Date()).uppercase()}",14,Color.DKGRAY,false,0,1f); text(sel,"PERÍODO\nMENSUAL  ▾",14,Color.DKGRAY,true,0,1f)
        val f1=row();root.addView(f1,lp(-1,150)); card(f1,"🛒","1. VENTAS","Registrar y gestionar\ntus ventas"){ventas()};card(f1,"🧾","2. GASTOS","Registrar y gestionar\ntus gastos"){gastos()};card(f1,"📈","3. RESUMEN","Resumen financiero\ndel período"){resumen()}
        val f2=row();root.addView(f2,lp(-1,150));card(f2,"👛","4. SALDOS","Saldos y balances\nactuales"){saldos()};card(f2,"📊","5. REPORTES","Informes detallados\npor período"){reportes()};card(f2,"🏷","6. CATEGORÍAS","Administrar categorías\ndel sistema"){categorias()}
        val t=totales(ventas,gastos); val strip=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER;background=round(Color.WHITE,15);setPadding(4,8,4,8)}
        root.addView(marg(strip,0,10,0,10),lp(-1,92)); metric(strip,"VENTAS NETAS",money(t.ventasNetas),oro);metric(strip,"GASTOS TOTALES",money(t.gastos),oro);metric(strip,"RESULTADO",money(t.ventas-t.gastos),if(t.ventas>=t.gastos)Color.rgb(35,140,60) else Color.RED);metric(strip,"IVA A PAGAR",money(t.ivaPagar),Color.RED);metric(strip,"PPM 1%",money(t.ppm),oro)
        val nav=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER;background=round(negro,18)};root.addView(nav,lp(-1,78));nav(nav,"⌂\nINICIO"){inicio()};nav(nav,"+\nNUEVO"){nuevo()};nav(nav,"?\nAYUDA"){ayuda()}
    }
    private fun row()=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER}
    private fun card(p:LinearLayout,icon:String,title:String,desc:String,go:()->Unit){val b=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER;background=round(Color.WHITE,15);setPadding(4,6,4,4);setOnClickListener{go()}};p.addView(marg(b,4,4,4,4),lp(0,-1,1f));text(b,icon,27,negro,false,0);text(b,title,12,Color.WHITE,true,0).also{it.background=round(oro,10)};text(b,desc,10,Color.DKGRAY,false,0)}
    private fun metric(p:LinearLayout,t:String,v:String,c:Int){val b=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER};p.addView(b,lp(0,-1,1f));text(b,t,8,Color.DKGRAY,false,0);text(b,v,11,c,true,0)}
    private fun nav(p:LinearLayout,t:String,go:()->Unit){Button(this).apply{text=t;textSize=12f;setTextColor(if(t.contains("INICIO"))oro else Color.WHITE);setBackgroundColor(Color.TRANSPARENT);setOnClickListener{go()}}.also{p.addView(it,lp(0,-1,1f))}}

    private fun nuevo(){screen("NUEVO REGISTRO");button("NUEVA VENTA"){ventas()};button("NUEVO GASTO"){gastos()};button("VOLVER"){inicio()}}
    private fun ventas(){screen("1. VENTAS");button("EFECTIVO CON IVA"){ventaForm("Efectivo",true)};button("TARJETA CON IVA"){ventaForm("Tarjeta",true)};button("TRANSFERENCIA CON IVA"){ventaForm("Transferencia",true)};button("EFECTIVO SIN IVA"){ventaForm("Efectivo",false)};button("TRANSFERENCIA SIN IVA"){ventaForm("Transferencia",false)};button("VOLVER"){inicio()}}
    private fun ventaForm(medio:String,iva:Boolean){screen("REGISTRAR VENTA");text(root,"Fecha: ${hoy()}",15,Color.WHITE,false,55);val m=field("Monto total");val g=field("Glosa");text(root,if(iva)"Monto incluye IVA 19%." else "Operación sin IVA.",13,oro,false,42);button("GUARDAR VENTA"){val n=num(m);if(n<=0){m.error="Ingrese un monto";return@button};ventas.add(Venta(hoy(),n,medio,iva,g.text.toString().ifBlank{"Venta"}));save();Toast.makeText(this,"Venta guardada",Toast.LENGTH_SHORT).show();inicio()};button("CANCELAR"){ventas()}}
    private fun gastos(){screen("2. GASTOS");button("COMPRAS CON FACTURA — IVA"){gastoForm("Compras con factura",true)};button("GASTOS BÁSICOS CON FACTURA — IVA"){gastoForm("Gastos básicos",true)};button("COMPRAS SIN FACTURA"){gastoForm("Compras sin factura",false)};button("GASTOS BÁSICOS SIN FACTURA"){gastoForm("Gastos básicos",false)};button("SUELDOS"){gastoForm("Sueldos",false)};button("VOLVER"){inicio()}}
    private fun gastoForm(cat:String,iva:Boolean){screen("REGISTRAR GASTO");text(root,"Fecha: ${hoy()}",15,Color.WHITE,false,55);val p=field("Proveedor");val m=field("Monto total");text(root,if(iva)"Monto incluye IVA 19%." else "Operación sin IVA.",13,oro,false,42);button("GUARDAR GASTO"){val n=num(m);if(p.text.isBlank()){p.error="Ingrese proveedor";return@button};if(n<=0){m.error="Ingrese un monto";return@button};gastos.add(Gasto(hoy(),p.text.toString(),n,cat,iva));save();Toast.makeText(this,"Gasto guardado",Toast.LENGTH_SHORT).show();inicio()};button("CANCELAR"){gastos()}}

    private fun resumen(){screen("3. RESUMEN");val t=totales(ventas,gastos);listOf("VENTAS TOTALES" to money(t.ventas),"VENTAS NETAS" to money(t.ventasNetas),"GASTOS TOTALES" to money(t.gastos),"RESULTADO" to money(t.ventas-t.gastos),"IVA DÉBITO FISCAL" to money(t.ivaDebito),"IVA CRÉDITO FISCAL" to money(t.ivaCredito),"IVA A PAGAR" to money(t.ivaPagar),"PPM 1%" to money(t.ppm),"TOTAL IVA + PPM" to money(t.ivaPagar+t.ppm)).forEach{block(it.first,it.second)};button("VOLVER"){inicio()}}
    private fun saldos(){screen("4. SALDOS");val t=totales(ventas,gastos);block("INGRESOS",money(t.ventas));block("EGRESOS",money(t.gastos));block("SALDO",money(t.ventas-t.gastos));block("IVA A PAGAR",money(t.ivaPagar));block("PPM 1%",money(t.ppm));block("SALDO MENOS IVA + PPM",money(t.ventas-t.gastos-t.ivaPagar-t.ppm));button("VOLVER"){inicio()}}

    private fun reportes(){screen("5. REPORTES");val sp=Spinner(this);sp.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,arrayOf("Diario","Semanal","Mensual","Anual"));root.addView(sp,lp(-1,60));val out=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};root.addView(out,lp(-1,-2));fun refresh(){out.removeAllViews();val p=sp.selectedItem.toString();val v=ventas.filter{period(it.fecha,p)};val g=gastos.filter{period(it.fecha,p)};val t=totales(v,g);block(out,"PERÍODO $p","");block(out,"VENTAS TOTALES",money(t.ventas));block(out,"VENTAS NETAS",money(t.ventasNetas));block(out,"GASTOS TOTALES",money(t.gastos));block(out,"IVA DÉBITO FISCAL",money(t.ivaDebito));block(out,"IVA CRÉDITO FISCAL",money(t.ivaCredito));block(out,"IVA A PAGAR",money(t.ivaPagar));block(out,"PPM 1%",money(t.ppm));block(out,"IVA + PPM",money(t.ivaPagar+t.ppm));block(out,"RESULTADO",money(t.ventas-t.gastos))};sp.onItemSelectedListener=object:android.widget.AdapterView.OnItemSelectedListener{override fun onNothingSelected(p:android.widget.AdapterView<*>?){};override fun onItemSelected(p:android.widget.AdapterView<*>?,v:View?,pos:Int,id:Long){refresh()}};refresh();button("VOLVER"){inicio()}}
    private fun categorias(){screen("6. CATEGORÍAS");listOf("Compras con factura","Compras sin factura","Gastos básicos","Sueldos","Arriendo","Servicios","Otros").forEach{block("CATEGORÍA",it)};button("VOLVER"){inicio()}}
    private fun ayuda(){screen("AYUDA");block("IVA","19%: IVA débito de ventas afectas menos IVA crédito de gastos con factura.");block("PPM 1%","1% de las ventas netas del período.");block("REPORTES","Diario, semanal, mensual y anual.");button("VOLVER"){inicio()}}

    private fun screen(title:String){root.removeAllViews();root.setBackgroundColor(negro);text(root,title,25,oro,true,80)}
    private fun button(t:String,go:()->Unit){Button(this).apply{text=t;textSize=15f;setTextColor(negro);setTypeface(null,Typeface.BOLD);background=round(oro,15);setOnClickListener{go()}}.also{root.addView(marg(it,16,6,16,6),lp(-1,58))}}
    private fun field(h:String)=EditText(this).apply{hint=h;textSize=16f;setTextColor(Color.WHITE);setHintTextColor(Color.LTGRAY);background=round(gris,12);inputType=android.text.InputType.TYPE_CLASS_TEXT}.also{root.addView(marg(it,16,6,16,6),lp(-1,58))}
    private fun block(t:String,v:String){block(root,t,v)}
    private fun block(p:LinearLayout,t:String,v:String){val b=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;background=round(Color.rgb(34,34,34),14);setPadding(16,10,16,10)};p.addView(marg(b,16,5,16,5),lp(-1,-2));text(b,t,12,Color.rgb(245,195,80),true,0);if(v.isNotEmpty())text(b,v,19,Color.WHITE,true,0)}
    private fun text(p:LinearLayout,s:String,size:Float,c:Int,bold:Boolean,h:Int,weight:Float=0f){p.addView(TextView(this).apply{text=s;textSize=size;setTextColor(c);gravity=if(h==0)Gravity.CENTER else Gravity.CENTER_VERTICAL;if(bold)setTypeface(null,Typeface.BOLD);setPadding(3,3,3,3)},lp(if(weight>0)0 else -1,if(h==0)-2:h,weight))}
    private fun lp(w:Int,h:Int,weight:Float=0f)=LinearLayout.LayoutParams(w,h,weight)
    private fun marg(p:View,l:Int,t:Int,r:Int,b:Int):View{(p.layoutParams as? LinearLayout.LayoutParams)?.setMargins(l,t,r,b);return p.apply{setPadding(p.paddingLeft,p.paddingTop,p.paddingRight,p.paddingBottom)}}
    private fun round(c:Int,r:Float)=GradientDrawable().apply{setColor(c);cornerRadius=r}
    private fun money(n:Long)=moneda.format(n);private fun num(e:EditText)=e.text.toString().replace(".","").replace(",","").replace("$","").trim().toLongOrNull()?:0L;private fun hoy()=SimpleDateFormat("yyyy-MM-dd",Locale.US).format(Date())

    private fun neto(bruto:Long)=round(bruto/(1+IVA)).toLong()
    private fun totales(v:List<Venta>,g:List<Gasto>):Totales{val vt=v.sumOf{it.monto};val vi=v.filter{it.conIva}.sumOf{it.monto};val vn=v.sumOf{if(it.conIva)neto(it.monto)else it.monto};val vd=vi-neto(vi);val gt=g.sumOf{it.monto};val gi=g.filter{it.conIva}.sumOf{it.monto};val vc=gi-neto(gi);val pagar=maxOf(0,vd-vc);val ppm=round(vn*PPM).toLong();return Totales(vt,vn,vd,gt,vc,pagar,ppm)}
    private fun period(s:String,p:String):Boolean{val d=try{SimpleDateFormat("yyyy-MM-dd",Locale.US).parse(s)}catch(_:Exception){null}?:return false;val x=Calendar.getInstance();x.time=d;val n=Calendar.getInstance();return when(p){"Diario"->x.get(Calendar.YEAR)==n.get(Calendar.YEAR)&&x.get(Calendar.DAY_OF_YEAR)==n.get(Calendar.DAY_OF_YEAR);"Semanal"->x.get(Calendar.YEAR)==n.get(Calendar.YEAR)&&x.get(Calendar.WEEK_OF_YEAR)==n.get(Calendar.WEEK_OF_YEAR);"Mensual"->x.get(Calendar.YEAR)==n.get(Calendar.YEAR)&&x.get(Calendar.MONTH)==n.get(Calendar.MONTH);else->x.get(Calendar.YEAR)==n.get(Calendar.YEAR)}}

    private fun save(){val v=JSONArray();ventas.forEach{v.put(JSONObject().apply{put("f",it.fecha);put("m",it.monto);put("medio",it.medio);put("iva",it.conIva);put("g",it.glosa)})};val g=JSONArray();gastos.forEach{g.put(JSONObject().apply{put("f",it.fecha);put("p",it.proveedor);put("m",it.monto);put("c",it.categoria);put("iva",it.conIva)})};prefs.edit().putString("v",v.toString()).putString("g",g.toString()).apply()}
    private fun cargar(){try{val a=JSONArray(prefs.getString("v","[]"));for(i in 0 until a.length()){val o=a.getJSONObject(i);ventas.add(Venta(o.getString("f"),o.getLong("m"),o.getString("medio"),o.getBoolean("iva"),o.getString("g")))}}catch(_:Exception){};try{val a=JSONArray(prefs.getString("g","[]"));for(i in 0 until a.length()){val o=a.getJSONObject(i);gastos.add(Gasto(o.getString("f"),o.getString("p"),o.getLong("m"),o.getString("c"),o.getBoolean("iva")))}}catch(_:Exception){}}
}
