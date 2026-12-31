package com.gotoprivate.game

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Color
import android.view.MotionEvent
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.net.ServerSocket
import java.net.Socket
import java.net.NetworkInterface
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import kotlin.concurrent.thread
import kotlin.math.*
import java.security.MessageDigest

class MainActivity : Activity() {
    private lateinit var game: SurvivalGameView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        game = SurvivalGameView(this) { action -> multiplayer(action) }
        setContentView(game)
    }
    private fun findLocalIp(): String {
        try {
            val interfaces=NetworkInterface.getNetworkInterfaces()
            while(interfaces.hasMoreElements()) {
                val addresses=interfaces.nextElement().inetAddresses
                while(addresses.hasMoreElements()) {
                    val address=addresses.nextElement()
                    if(!address.isLoopbackAddress && address is java.net.Inet4Address && address.isSiteLocalAddress) return address.hostAddress ?: "unknown"
                }
            }
        } catch(_:Exception) {}
        return "IP not found"
    }
    private fun multiplayer(action: String) {
        if (action == "host") {
            thread {
                try {
                    val server = ServerSocket(45454)
                    runOnUiThread { Toast.makeText(this, "HOST READY • ${findLocalIp()}:45454", Toast.LENGTH_LONG).show(); game.setNetwork("HOST") }
                    while (true) {
                        val s = server.accept()
                        if (game.peerCount() >= 3) { s.close(); continue }
                        game.addPeer(s)
                    }
                } catch (e: Exception) { runOnUiThread { Toast.makeText(this, "خطای میزبان: ${e.message}", Toast.LENGTH_LONG).show() } }
            }
        } else {
            val field = EditText(this); field.hint = "IP میزبان (مثلاً 192.168.43.1)"
            AlertDialog.Builder(this).setTitle("اتصال به میزبان").setView(field)
                .setPositiveButton("اتصال") { _, _ ->
                    val ip = field.text.toString().trim()
                    thread {
                        try {
                            val s = Socket(ip, 45454)
                            game.setClient(s)
                            runOnUiThread { Toast.makeText(this, "وصل شدی!", Toast.LENGTH_SHORT).show() }
                        } catch (e: Exception) { runOnUiThread { Toast.makeText(this, "اتصال ناموفق: ${e.message}", Toast.LENGTH_LONG).show() } }
                    }
                }.setNegativeButton("لغو", null).show()
        }
    }
}

private class SurvivalGameView(context: android.content.Context, private val netAction:(String)->Unit) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private enum class Screen { MENU, GAME, SKINS }
    private var screen = Screen.MENU
    private var px=0f; private var pz=0f; private var yaw=0f
    private var health=100; private var hunger=100; private var thirst=100
    private var wood=0; private var stone=0; private var metal=0
    private var walls=0; private var campfires=0; private var workbench=0
    private var food=2; private var water=2; private var ammo=60; private var kills=0; private var weapon=0; private val weaponNames=listOf("BOW","CROSSBOW","EOKA","REVOLVER","SEMI PISTOL","PYTHON","THOMPSON","CUSTOM SMG","SAR","AK","BOLT RIFLE","PUMP SHOTGUN","M249"); private val attachmentNames=listOf("NONE","HOLO SIGHT","4X SCOPE","SILENCER","LASER","EXTENDED MAG","MUZZLE BOOST"); private var attachment=0; private val vehicleNames=listOf("RUST PICKUP","ARMORED TRUCK","OFF-ROAD JEEP","DESERT BUGGY","SPORTS CAR","RALLY CAR","MILITARY 4X4","UTILITY VAN","SNOWMOBILE","DIRT BIKE","QUAD BIKE","HEAVY HAULER","ARMORED SUV","PATROL BOAT","TRACTOR","MUSCLE CAR","RALLY HATCHBACK","ELECTRIC BUGGY","FLATBED TRUCK","APC TRANSPORT"); private var vehicle=0; private var driving=false
    private var enemyX=9f; private var enemyZ=18f; private var enemyHp=3
    private var dayPhase=0f; private var showInventory=false; private var lastEnemyHit=0L; private var jumpUntil=0L
    private var skin=0; private var isAdmin=false; private var fuel=100; private var vehicleHealth=100; private var biome=0; private val biomeNames=listOf("FOREST","DESERT","SNOW","CITY"); private var moveX=0f; private var moveY=0f
    private var lastTick=System.currentTimeMillis()
    private var host=false
    private val peers=java.util.Collections.synchronizedList(mutableListOf<Socket>())
    private var client:Socket?=null
    private val playerId=java.util.UUID.randomUUID().toString().take(6)
    private val remotePlayers=java.util.concurrent.ConcurrentHashMap<String,Pair<Float,Float>>()
    private val trees=ArrayList<Pair<Float,Float>>()
    private val skins=listOf("Survivor","Forest Ranger","Shadow","Arctic","LEGENDARY • Ice King","LEGENDARY • Inferno","LEGENDARY • Phantom","LEGENDARY • Gold Raider","LEGENDARY • Cyber Wolf","LEGENDARY • Wasteland","LEGENDARY • Royal Guard","LEGENDARY • Neon Samurai")
    init {
        val prefs=context.getSharedPreferences("survival_save",0)
        px=prefs.getFloat("px",0f);pz=prefs.getFloat("pz",0f);health=prefs.getInt("hp",100);hunger=prefs.getInt("hunger",100);thirst=prefs.getInt("thirst",100);wood=prefs.getInt("wood",0);stone=prefs.getInt("stone",0);metal=prefs.getInt("metal",0);walls=prefs.getInt("walls",0);campfires=prefs.getInt("fires",0);workbench=prefs.getInt("bench",0);skin=prefs.getInt("skin",0);biome=prefs.getInt("biome",0);food=prefs.getInt("food",2);water=prefs.getInt("water",2);ammo=prefs.getInt("ammo",12);kills=prefs.getInt("kills",0);weapon=prefs.getInt("weapon",0)
        for(i in 0 until 70) { val a=i*137.5f*PI.toFloat()/180f; val r=5f+(i%13)*2.1f; trees.add(cos(a)*r to sin(a)*r) }
        isFocusable=true
    }
    fun setNetwork(mode:String) { host=mode=="HOST"; invalidate(); if(host) thread { while(host){val msg="HOST,$px,$pz,$health"; synchronized(peers){peers.toList().forEach{try{PrintWriter(it.getOutputStream(),true).println(msg)}catch(_:Exception){}}};Thread.sleep(100)} } }
    fun addPeer(s:Socket) {
        peers.add(s)
        thread { try { val r=BufferedReader(InputStreamReader(s.getInputStream())); while(true){val line=r.readLine()?:break;recordRemote(line);synchronized(peers){peers.toList().filter{it!==s}.forEach{try{PrintWriter(it.getOutputStream(),true).println(line)}catch(_:Exception){}}}} } catch(_:Exception){} finally { peers.remove(s); try{s.close()}catch(_:Exception){} } }
    }
    fun setClient(s:Socket) { client=s; invalidate()
        thread { try { val out=PrintWriter(s.getOutputStream(),true); while(true){out.println("$playerId,$px,$pz,$health");Thread.sleep(100)} }catch(_:Exception){} }
        thread { try { val r=BufferedReader(InputStreamReader(s.getInputStream()));while(true){val a=r.readLine()?.split(",")?:break;if(a.size>=4){recordRemote(a.joinToString(","));postInvalidate()}} }catch(_:Exception){} }
    }
    fun peerCount()=peers.size
    private fun recordRemote(line:String){val a=line.split(",");if(a.size>=4){val id=a[0];val x=a[1].toFloatOrNull();val z=a[2].toFloatOrNull();if(x!=null&&z!=null&&id!=playerId)remotePlayers[id]=x to z}}
    private fun adminHash(salt:String,password:String):String {
        val bytes=MessageDigest.getInstance("SHA-256").digest("$salt:$password".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
    private fun adminLogin() {
        val prefs=context.getSharedPreferences("survival_save",0)
        val savedUser=prefs.getString("admin_user",null)
        val user=EditText(context); user.hint="نام کاربری ادمین"
        val pass=EditText(context); pass.hint="رمز عبور"; pass.inputType=129
        val panel=LinearLayout(context);panel.orientation=LinearLayout.VERTICAL
        val pad=(18*resources.displayMetrics.density).toInt();panel.setPadding(pad,pad,pad,pad)
        if(savedUser==null) {
            panel.addView(user);panel.addView(pass)
            AlertDialog.Builder(context).setTitle("ساخت حساب ادمین").setMessage("حساب ادمین فقط روی همین دستگاه ذخیره می‌شود. رمز را در چت نفرست.")
                .setView(panel).setPositiveButton("ساخت حساب") { _,_ ->
                    val u=user.text.toString().trim();val pw=pass.text.toString()
                    if(u.length<3||pw.length<8){Toast.makeText(context,"نام کاربری حداقل ۳ و رمز حداقل ۸ نویسه باشد",Toast.LENGTH_LONG).show()}
                    else {val salt=java.util.UUID.randomUUID().toString();prefs.edit().putString("admin_user",u).putString("admin_salt",salt).putString("admin_hash",adminHash(salt,pw)).apply();isAdmin=true;screen=Screen.SKINS;invalidate();Toast.makeText(context,"حساب ادمین ساخته شد؛ همه اسکین‌ها رایگان‌اند",Toast.LENGTH_LONG).show()}
                }.setNegativeButton("لغو",null).show()
        } else {
            panel.addView(user);panel.addView(pass)
            AlertDialog.Builder(context).setTitle("ورود ادمین").setView(panel).setPositiveButton("ورود") { _,_ ->
                val salt=prefs.getString("admin_salt","") ?: "";val hash=prefs.getString("admin_hash","") ?: ""
                if(user.text.toString().trim()==savedUser && adminHash(salt,pass.text.toString())==hash){isAdmin=true;screen=Screen.SKINS;invalidate()}
                else Toast.makeText(context,"نام کاربری یا رمز اشتباه است",Toast.LENGTH_LONG).show()
            }.setNegativeButton("لغو",null).show()
        }
    }
    private fun saveGame(){val e=context.getSharedPreferences("survival_save",0).edit();e.putFloat("px",px).putFloat("pz",pz).putInt("hp",health).putInt("hunger",hunger).putInt("thirst",thirst).putInt("wood",wood).putInt("stone",stone).putInt("metal",metal).putInt("walls",walls).putInt("fires",campfires).putInt("bench",workbench).putInt("skin",skin).putInt("biome",biome).putInt("food",food).putInt("water",water).putInt("ammo",ammo).putInt("kills",kills).putInt("weapon",weapon).apply()}
    private fun text(c:Canvas,t:String,x:Float,y:Float,size:Float=22f,color:Int=Color.WHITE) { p.color=color;p.textSize=size;p.typeface=android.graphics.Typeface.create("sans-serif",android.graphics.Typeface.BOLD);c.drawText(t,x,y,p) }
    private fun rect(c:Canvas,x:Float,y:Float,r:Float,b:Float,color:Int) { p.color=color;c.drawRoundRect(x,y,r,b,16f,16f,p) }
    private fun button(c:Canvas,label:String,x:Float,y:Float,w:Float,h:Float) { rect(c,x,y,x+w,y+h,0xDD263B36.toInt());text(c,label,x+20,y+h*.65f,22f) }
    private fun fill(c:Canvas,color:Int,pts:FloatArray) { p.color=color;val path=Path();path.moveTo(pts[0],pts[1]);var i=2;while(i<pts.size){path.lineTo(pts[i],pts[i+1]);i+=2};path.close();c.drawPath(path,p) }
    override fun onDraw(c:Canvas) {
        super.onDraw(c);val w=width.toFloat();val h=height.toFloat()
        if(screen==Screen.MENU) {
            c.drawColor(Color.rgb(11,22,35))
            // icy throne-inspired menu backdrop
            fill(c,Color.rgb(25,68,91),floatArrayOf(w*.18f,h,w*.28f,h*.28f,w*.38f,h*.18f,w*.46f,h*.34f,w*.54f,h*.12f,w*.63f,h*.3f,w*.77f,h))
            p.color=Color.rgb(145,211,229);p.strokeWidth=5f
            for(i in 0..8)c.drawLine(w*.5f,h*.12f,w*.1f+i*w*.1f,h*.82f,p)
            text(c,"GO TO PRIVATE",w*.5f-150,h*.18f,42f)
            text(c,"SURVIVE • CRAFT • BUILD",w*.5f-140,h*.25f,18f,0xFFB7DCE8.toInt())
            button(c,"SINGLE PLAYER",w*.5f-145,h*.38f,290f,58f)
            button(c,"MULTIPLAYER  (2-4)",w*.5f-145,h*.51f,290f,58f)
            button(c,"SKIN ADMIN",w*.5f-145,h*.64f,290f,58f)
            text(c,"Offline survival prototype",w*.5f-110,h*.91f,16f,0xFFB7DCE8.toInt());return
        }
        if(screen==Screen.SKINS) {
            c.drawColor(Color.rgb(15,27,35));text(c,if(isAdmin)"ADMIN • ALL SKINS FREE" else "SKIN ADMIN",w*.5f-145,65f,30f)
            text(c,"انتخاب ظاهر بازیکن",w*.5f-90,105f,20f)
            for(i in skins.indices) { val yy= h*.28f+i*75f; button(c,(if(skin==i)"✓  " else "")+skins[i],w*.5f-140,yy,280f,55f) }
            button(c,"BACK",20f,h-80f,130f,55f);return
        }
        // first-person forest scene
        val jumpOffset=if(System.currentTimeMillis()<jumpUntil) -h*.07f else 0f;val horizon=h*.43f+jumpOffset;c.drawColor(Color.rgb(117,166,190))
        p.color=Color.rgb(190,205,185);c.drawCircle(w*.18f,h*.15f,h*.08f,p)
        val sky=when(biome){1->Color.rgb(224,174,111);2->Color.rgb(154,191,214);3->Color.rgb(92,104,115);else->Color.rgb(117,166,190)}
        val ground=when(biome){1->Color.rgb(166,125,70);2->Color.rgb(210,222,231);3->Color.rgb(68,73,76);else->Color.rgb(55,91,62)}
        val path=when(biome){1->Color.rgb(194,150,91);2->Color.rgb(235,239,243);3->Color.rgb(91,94,96);else->Color.rgb(87,103,63)}
        c.drawColor(sky)
        fill(c,ground,floatArrayOf(0f,horizon,w,horizon,w,h,0f,h))
        fill(c,path,floatArrayOf(w*.44f,horizon,w*.56f,horizon,w,h,0f,h))
        p.color=0x3323E0A0;p.strokeWidth=2f
        for(i in 1..9){val y=horizon+(h-horizon)*i/10f;c.drawLine(w*.5f-(y-horizon)*.55f,y,w*.5f+(y-horizon)*.55f,y,p)}
        if(biome==3){for(i in 0..12){val x=i*w/12f;val bh=h*.12f+(i%4)*h*.06f;p.color=Color.rgb(48,53,57);c.drawRect(x,horizon-bh,x+w*.045f,horizon,p);p.color=Color.rgb(220,178,91);for(k in 0..2)c.drawRect(x+8f,horizon-bh+12f+k*15f,x+15f,horizon-bh+19f+k*15f,p)}}
        else for(i in 0..22){val x=i*w/22f;p.color=if(biome==2)Color.rgb(180,200,213) else if(i%2==0)Color.rgb(35,76,45) else Color.rgb(43,88,49);c.drawCircle(x,horizon+(i%3)*5f,18f+(i%4)*5f,p)}
        val visible=if(biome==3) emptyList() else trees.mapNotNull{(tx,tz)->val dx=tx-px;val dz=tz-pz;val f=dx*sin(yaw)+dz*cos(yaw);val s=dx*cos(yaw)-dz*sin(yaw);if(f<2f||f>42f)null else Triple(s,f,0)}.sortedByDescending{it.second}
        for((side,depth,_) in visible){val sc=1f/depth;val sx=w*.5f+side*h*.82f*sc;val by=horizon+h*.72f*sc;val th=h*1.8f*sc;val cr=h*2.4f*sc;if(sx !in -80f..(w+80f))continue;p.color=Color.rgb(79,52,31);c.drawRect(sx-th*.09f,by-th*.48f,sx+th*.09f,by,p);p.color=Color.rgb(22,75,35);c.drawCircle(sx,by-th*.55f,cr*.38f,p);p.color=Color.rgb(31,91,42);c.drawCircle(sx-cr*.16f,by-th*.68f,cr*.27f,p)}
        if(driving){fill(c,Color.rgb(32,42,49),floatArrayOf(w*.20f,h,w*.29f,h*.77f,w*.71f,h*.77f,w*.80f,h));fill(c,Color.rgb(91,125,145),floatArrayOf(w*.34f,h*.78f,w*.40f,h*.67f,w*.60f,h*.67f,w*.66f,h*.78f));p.color=Color.BLACK;c.drawCircle(w*.31f,h*.91f,22f,p);c.drawCircle(w*.69f,h*.91f,22f,p)}else fill(c,if(skin==3)Color.rgb(205,216,225) else Color.rgb(165,119,86),floatArrayOf(w*.73f,h,w*.78f,h*.82f,w*.84f,h*.79f,w*.88f,h))
        fill(c,Color.rgb(91,65,43),floatArrayOf(w*.80f,h*.88f,w*.83f,h*.62f,w*.86f,h*.61f,w*.85f,h*.9f))
        // visible pieces of the player's base
        for(i in 0 until walls.coerceAtMost(5)){val bx=w*.60f+i*24f;p.color=Color.rgb(112,91,69);c.drawRect(bx,h*.82f,bx+22f,h*.9f,p);p.color=Color.rgb(145,125,96);c.drawRect(bx,h*.82f,bx+22f,h*.835f,p)}
        if(campfires>0){p.color=Color.rgb(255,119,32);c.drawCircle(w*.69f,h*.83f,10f,p);p.color=Color.rgb(255,205,70);c.drawCircle(w*.69f,h*.83f,5f,p)}
        if(workbench>0){p.color=Color.rgb(94,60,37);c.drawRect(w*.72f,h*.84f,w*.81f,h*.87f,p);c.drawRect(w*.735f,h*.87f,w*.745f,h*.92f,p);c.drawRect(w*.79f,h*.87f,w*.80f,h*.92f,p)}
        if(dayPhase>1f){p.color=0x66020A20.toInt();c.drawRect(0f,0f,w,h,p)}
        p.color=Color.WHITE;p.strokeWidth=2.5f;c.drawLine(w*.5f-12,h*.5f,w*.5f+12,h*.5f,p);c.drawLine(w*.5f,h*.5f-12,w*.5f,h*.5f+12,p)
        rect(c,12f,12f,405f,118f,0xCC101820.toInt())
        text(c,"GO TO PRIVATE  •  ${skins[skin]}  •  ${biomeNames[biome]}",26f,42f,18f)
        text(c,"HP $health   FOOD $hunger   WATER $thirst",26f,70f,16f)
        rect(c,26f,76f,176f,84f,0xFF4B2424.toInt());rect(c,26f,76f,26f+150f*health/100f,84f,0xFF39C46A.toInt())
        text(c,"WOOD $wood  STONE $stone  METAL $metal",26f,96f,16f)
        text(c,"WALL $walls  FIRE $campfires  BENCH T$workbench",26f,120f,14f)
        text(c,"FOOD $food  WATER $water  AMMO $ammo  KILLS $kills",26f,145f,14f);text(c,"WEAPON ${weaponNames[weapon]} • ${attachmentNames[attachment]}",26f,166f,14f);if(driving) text(c,"DRIVING: ${vehicleNames[vehicle]} • FUEL $fuel% • VEH HP $vehicleHealth%",26f,188f,14f,Color.YELLOW)
        val period=if(dayPhase<1f) "DAY" else "NIGHT";text(c,period,w-105f,52f,14f)
        text(c,if(host)"HOST • ${peers.size}/3" else if(client!=null)"CONNECTED" else "SOLO",w-155f,32f,15f)
        p.color=0x88202A32.toInt();c.drawCircle(100f,h-92f,66f,p);p.color=Color.WHITE;c.drawCircle(100f+moveX*34f,h-92f+moveY*34f,20f,p)
        button(c,"ATTACHMENT",w-170f,h-414f,150f,40f);button(c,"VEHICLE",w-170f,h-366f,150f,40f);button(c,"WEAPON",w-170f,h-314f,150f,44f);button(c,"GATHER",w-170f,h-264f,150f,44f);button(c,"ATTACK",w-170f,h-214f,150f,44f);button(c,"CRAFT",w-170f,h-164f,150f,44f);button(c,"BUILD",w-170f,h-114f,150f,44f);button(c,"INVENTORY",w-170f,h-64f,150f,42f);button(c,"JUMP",w*.48f,h-64f,125f,42f)
        val ex=enemyX-px;val ez=enemyZ-pz;val ef=ex*sin(yaw)+ez*cos(yaw);val es=ex*cos(yaw)-ez*sin(yaw)
        if(ef>2f&&ef<30f){val scale=1f/ef;val sx=w*.5f+es*h*.82f*scale;val sy=horizon+h*.72f*scale;p.color=Color.rgb(95,42,34);c.drawCircle(sx,sy-h*1.0f*scale,h*.12f*scale,p);c.drawRect(sx-h*.07f*scale,sy-h*.9f*scale,sx+h*.07f*scale,sy,p)}
        for((_,pos) in remotePlayers){val dx=pos.first-px;val dz=pos.second-pz;val rf=dx*sin(yaw)+dz*cos(yaw);val rs=dx*cos(yaw)-dz*sin(yaw);if(rf>1f&&rf<45f){val sc=1f/rf;val rx=w*.5f+rs*h*.82f*sc;val ry=horizon+h*.72f*sc;p.color=Color.CYAN;c.drawCircle(rx,ry-h*.72f*sc,h*.09f*sc,p);text(c,"ALLY",rx-18f,ry-h*.9f*sc,12f,Color.CYAN)}}
        if(showInventory){rect(c,w*.25f,h*.2f,w*.75f,h*.8f,0xEE101820.toInt());text(c,"BACKPACK",w*.42f,h*.29f,26f);text(c,"WOOD $wood   STONE $stone",w*.32f,h*.4f,19f);text(c,"METAL $metal   AMMO $ammo",w*.32f,h*.49f,19f);text(c,"FOOD $food",w*.32f,h*.55f,18f);text(c,"WATER $water",w*.32f,h*.61f,18f);text(c,"AMMO $ammo  •  Tap to craft",w*.32f,h*.67f,16f);text(c,"WALLS $walls   WORKBENCH $workbench",w*.32f,h*.73f,16f);text(c,"Tap INVENTORY to close",w*.32f,h*.74f,15f)}
        text(c,"FIRST PERSON",w*.5f-65f,30f,14f)
        if(health<=0){rect(c,0f,0f,w,h,0xDD05080D.toInt());text(c,"YOU DIED",w*.5f-95f,h*.42f,38f,Color.RED);button(c,"RESPAWN",w*.5f-95f,h*.52f,190f,58f)}
    }
    override fun onTouchEvent(e:MotionEvent):Boolean {
        val w=width.toFloat();val h=height.toFloat()
        if(e.actionMasked==MotionEvent.ACTION_UP){
            if(screen==Screen.MENU){when{e.y>h*.36f&&e.y<h*.49f->{AlertDialog.Builder(context).setTitle("Choose your world").setItems(arrayOf("Forest","Desert","Snow Mountains","Abandoned City")){_,which->biome=which;screen=Screen.GAME;saveGame();invalidate()}.show()};e.y>h*.49f&&e.y<h*.63f->{AlertDialog.Builder(context).setTitle("Multiplayer LAN").setItems(arrayOf("Create Hotspot Host","Join Host by IP")){_,which->screen=Screen.GAME;invalidate();netAction(if(which==0)"host" else "join")}.show()};e.y>h*.63f&&e.y<h*.78f->adminLogin()}}
            else if(screen==Screen.SKINS){if(e.y>h-95f)screen=Screen.MENU else {val i=((e.y-h*.28f)/75f).toInt();if(i in skins.indices)skin=i}}
            else if(e.x>w*.48f && e.x<w*.48f+140f && e.y>h-75f){jumpUntil=System.currentTimeMillis()+450L}
            else if(screen==Screen.GAME && health<=0){health=100;hunger=75;thirst=75;px=0f;pz=0f;enemyX=9f;enemyZ=18f;enemyHp=3}
            else if(showInventory && e.x>w*.25f && e.x<w*.75f){when{e.y>h*.52f&&e.y<h*.58f->{if(food>0){food--;hunger=(hunger+30).coerceAtMost(100);health=(health+5).coerceAtMost(100)}};e.y>=h*.58f&&e.y<h*.64f->{if(water>0){water--;thirst=(thirst+35).coerceAtMost(100)}};e.y>=h*.64f&&e.y<h*.70f->{if(metal>=2){metal-=2;ammo+=8}else Toast.makeText(context,"Need 2 metal to craft ammo",Toast.LENGTH_SHORT).show()}}}
            else if(e.x>w-185f){when{
                e.y>h-66f->{showInventory=!showInventory}
                e.y>h-116f->{if(wood>=10&&stone>=5){wood-=10;stone-=5;walls++}else Toast.makeText(context,"برای دیوار ۱۰ چوب و ۵ سنگ لازم است",Toast.LENGTH_SHORT).show()}
                e.y>h-166f->{when{workbench==0&&wood>=5&&stone>=3->{wood-=5;stone-=3;workbench=1};workbench==1&&wood>=10&&metal>=5->{wood-=10;metal-=5;workbench=2};workbench==2&&wood>=20&&metal>=10->{wood-=20;metal-=10;workbench=3};wood>=3->{wood-=3;campfires++};else->Toast.makeText(context,"منابع کافی نیست",Toast.LENGTH_SHORT).show()}}
                e.y>h-216f->{if(ammo>0){ammo--;enemyHp-=((when(weapon){0,1,2->1;3,4,5->2;6,7,8,9->3;else->4})+(if(attachment==2||attachment==6)1 else 0));if(enemyHp<=0){kills++;food++;enemyHp=3;enemyX=px+(-15..15).random();enemyZ=pz+(12..28).random()}}else Toast.makeText(context,"No ammo",Toast.LENGTH_SHORT).show()}
                e.y>h-266f->{wood+=3;stone+=2;metal+=1;if(food<5)food++;if(water<5)water++};e.y>h-414f->{AlertDialog.Builder(context).setTitle("WEAPON ATTACHMENTS").setItems(attachmentNames.toTypedArray()){_,which->attachment=which;invalidate()}.show()};e.y>h-366f->{AlertDialog.Builder(context).setTitle("GARAGE • 20 VEHICLES").setItems(vehicleNames.toTypedArray()){_,which->vehicle=which;driving=true;if(fuel==0)fuel=35;Toast.makeText(context,"${vehicleNames[vehicle]} READY • DRIVE",Toast.LENGTH_SHORT).show();invalidate()}.show()};e.y>h-316f->{weapon=(weapon+1)%weaponNames.size}
            }}
            moveX=0f;moveY=0f;saveGame();invalidate();return true
        }
        if(e.actionMasked==MotionEvent.ACTION_DOWN||e.actionMasked==MotionEvent.ACTION_MOVE){
            if(screen==Screen.GAME){if(e.x<210f&&e.y>h-190f){moveX=((e.x-100f)/60f).coerceIn(-1f,1f);moveY=((e.y-(h-92f))/60f).coerceIn(-1f,1f)}else if(e.x>w*.35f&&e.x<w-185f)yaw+=(e.x-w*.5f)/w*.018f}
            invalidate();return true
        }
        return true
    }
    override fun onAttachedToWindow(){super.onAttachedToWindow();post(object:Runnable{override fun run(){val now=System.currentTimeMillis();if(now-lastTick>120000L){hunger=(hunger-1).coerceAtLeast(0);thirst=(thirst-2).coerceAtLeast(0);if(hunger==0||thirst==0)health=(health-1).coerceAtLeast(0);lastTick=now;saveGame()};val dist=hypot(enemyX-px,enemyZ-pz);if(dist<3.5f&&now-lastEnemyHit>2500L){health=(health-8).coerceAtLeast(0);lastEnemyHit=now};dayPhase=(dayPhase+.00011f)%2f;val speed=if(driving && fuel>0 && vehicleHealth>0) (when(vehicle){3,8,9,10,17->.48f;4,5,15,16->.62f;1,2,6,12,19->.30f;11,18->.25f;else->.38f}) else .12f;if(driving && (moveX!=0f||moveY!=0f) && now%1000L<40L)fuel=(fuel-1).coerceAtLeast(0);px+=(moveX*cos(yaw)+moveY*sin(yaw))*speed;pz+=(-moveX*sin(yaw)+moveY*cos(yaw))*speed;invalidate();postDelayed(this,33L)}})}
}