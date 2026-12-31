package com.srosh.islandsurvival;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;
import android.content.SharedPreferences;
import java.util.Random;

public class IslandGameView extends View {
    private final Paint p = new Paint(3);
    private final SharedPreferences save;
    private final Random random = new Random(41);
    private int skin, type, theme, wood, stone, fiber, hp=100, food=100, water=100;
    private float yaw=0, walk=0, downX, downY;
    private long last=System.currentTimeMillis();
    private boolean moving=false, car=false, built=false;
    private final String[] themes={"ICE SET","NATURE SET","FIRE SET"};
    private final int[][] palette={{0xff79dfff,0xffeafaff,0xff2789bd},{0xff79b85b,0xffd8c58a,0xff315c35},{0xffff7138,0xffffc04d,0xff8d291c}};
    public IslandGameView(Context c){ super(c); save=c.getSharedPreferences("island",0); skin=save.getInt("skin",0);type=save.getInt("type",0);theme=save.getInt("theme",1);wood=save.getInt("wood",0);stone=save.getInt("stone",0);fiber=save.getInt("fiber",0);setLayerType(View.LAYER_TYPE_SOFTWARE,null); }
    private void color(Canvas c,int col,float l,float t,float r,float b){p.setColor(col);p.setStyle(Paint.Style.FILL);c.drawRect(l,t,r,b,p);}
    private void text(Canvas c,String s,float x,float y,int size,int col){p.setColor(col);p.setTextSize(size);p.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));c.drawText(s,x,y,p);}
    private void button(Canvas c,String s,float x,float y,float w,float h){p.setColor(0xd91a2930);c.drawRoundRect(new RectF(x,y,x+w,y+h),14,14,p);p.setColor(0xffd7f1ed);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);c.drawRoundRect(new RectF(x,y,x+w,y+h),14,14,p);p.setStyle(Paint.Style.FILL);text(c,s,x+12,y+h/2+7,19,0xffffffff);}
    @Override protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();long now=System.currentTimeMillis();float dt=Math.min(.1f,(now-last)/1000f);last=now;if(moving){walk+=dt*2.2f;food=Math.max(0,food-(int)(dt*.15f));water=Math.max(0,water-(int)(dt*.23f));} 
        color(c,0xff78b9d0,0,0,w,h*.53f);color(c,0xff176b83,0,h*.45f,w,h);
        p.setColor(0xffe9d9a2);Path island=new Path();island.moveTo(w*.08f,h*.76f);island.quadTo(w*.5f,h*.28f,w*.92f,h*.76f);island.quadTo(w*.52f,h*.95f,w*.08f,h*.76f);island.close();c.drawPath(island,p);
        p.setColor(theme==0?0xff9bd8df:theme==2?0xffa44d2c:0xff477c3b);Path grass=new Path();grass.moveTo(w*.14f,h*.72f);grass.quadTo(w*.5f,h*.37f,w*.86f,h*.72f);grass.quadTo(w*.5f,h*.85f,w*.14f,h*.72f);grass.close();c.drawPath(grass,p);
        for(int i=0;i<13;i++){float x=(float)((i*137+Math.sin(yaw+i)*60)%w);float y=h*(.48f+(i%5)*.055f);float z=1+(i%4)*.18f;p.setColor(0xff553a25);c.drawRect(x-5*z,y,x+5*z,y+32*z,p);p.setColor(theme==0?0xffb8f3ff:theme==2?0xffb34a20:0xff1e5832);c.drawCircle(x,y-9*z,22*z,p);}
        p.setColor(0xff777d80);c.drawOval(new RectF(w*.68f,h*.67f,w*.73f,h*.73f),p);p.setColor(0xff80603a);c.drawRect(w*.28f,h*.63f,w*.31f,h*.76f,p);p.setColor(0xff225c36);c.drawCircle(w*.295f,h*.61f,24,p);
        if(car){p.setColor(0xff202b35);c.drawRoundRect(new RectF(w*.7f,h*.75f,w*.86f,h*.84f),12,12,p);p.setColor(0xff9cd5e7);c.drawRect(w*.74f,h*.72f,w*.82f,h*.77f,p);p.setColor(0xff111820);c.drawCircle(w*.73f,h*.84f,9,p);c.drawCircle(w*.83f,h*.84f,9,p);}
        p.setColor(palette[theme][skin%3]);Path hands=new Path();hands.moveTo(w*.38f,h);hands.lineTo(w*.43f,h*.82f);hands.lineTo(w*.49f,h*.86f);hands.lineTo(w*.52f,h);hands.close();c.drawPath(hands,p);
        color(c,0xb9000000,12,12,310,58);text(c,"HP "+hp+"   FOOD "+food+"   WATER "+water,24,42,20,0xffffffff);text(c,"WOOD "+wood+"   STONE "+stone+"   FIBER "+fiber,22,82,19,0xffffffff);text(c,themes[theme]+"  •  FREE SKIN "+(skin+1)+"/5000",w*.36f,35,19,0xffffffff);
        button(c,"MOVE",22,h-90,88,62);button(c,"USE",w-110,h-90,88,62);button(c,"BUILD",w-220,h-90,94,62);button(c,"SKIN",w-330,h-90,94,62);button(c,"SET",w-440,h-90,94,62);button(c,"CAR",w-550,h-90,94,62);button(c,"SAVE",w-660,h-90,94,62);
        text(c,"SWIPE TO LOOK  •  MOVE / GATHER / BUILD",w*.35f,h-20,16,0xffeaffff);postInvalidateDelayed(50);
    }
    private void persist(){save.edit().putInt("skin",skin).putInt("type",type).putInt("theme",theme).putInt("wood",wood).putInt("stone",stone).putInt("fiber",fiber).apply();}
    @Override public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY(), w = getWidth(), h = getHeight();
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            downX = x; downY = y;
            moving = x < 130 && y > h - 110;
            return true;
        }
        if (e.getAction() == MotionEvent.ACTION_MOVE) {
            if (downY < h - 110) yaw += (x - downX) * .006f;
            downX = x; downY = y;
            return true;
        }
        if (e.getAction() == MotionEvent.ACTION_UP) {
            moving = false;
            if (y > h - 110) {
                if (x > w - 120) { wood += 3; stone += 2; fiber++; }
                else if (x > w - 225) {
                    if (wood >= 6 && stone >= 2) { wood -= 6; stone -= 2; built = true; }
                } else if (x > w - 335) { skin = (skin + 1) % 5000; type = (type + 1) % 3; }
                else if (x > w - 445) { theme = (theme + 1) % 3; }
                else if (x > w - 555) { car = !car; }
                else if (x > w - 665) { persist(); }
                else { moving = true; }
            }
            persist();
            invalidate();
            return true;
        }
        return true;
    }
}
