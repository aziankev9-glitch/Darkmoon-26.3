package ru.zhukhly.bank;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.util.Random;

/** Only free-moving particles and festive vehicles are drawn here. */
final class WinterEffects extends View {
    private final BankAppearance a;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final RectF bounds=new RectF();
    private final float d;
    private final Bitmap plow,santa;
    private final Bitmap crystal;
    private final float[] px=new float[110],py=new float[110],velocity=new float[110],radius=new float[110],phase=new float[110];
    private float snowTime,decorTime;
    private long lastFrame;
    private final int[] colors={0xffeef8ff,0xff9dd7ff,0xffffc1df,0xffc9b6ff,0xffffe1a0,0xffa9efd9};
    private final PorterDuffColorFilter[] filters=new PorterDuffColorFilter[colors.length];
    WinterEffects(Context context,BankAppearance appearance,View ignored){
        super(context);a=appearance;d=getResources().getDisplayMetrics().density;
        for(int i=0;i<colors.length;i++)filters[i]=new PorterDuffColorFilter(colors[i],PorterDuff.Mode.SRC_IN);
        plow=WinterDecor.load(context,"winter_plow");santa=WinterDecor.load(context,"winter_sleigh");crystal=createCrystal();
        setClickable(false);setFocusable(false);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        Random r=new Random(20261227);for(int i=0;i<px.length;i++){px[i]=r.nextFloat();py[i]=r.nextFloat();velocity[i]=.52f+r.nextFloat()*.83f;radius[i]=.7f+r.nextFloat()*2f;phase[i]=r.nextFloat()*6.283f;}
    }
    private Bitmap createCrystal(){
        Bitmap art=Bitmap.createBitmap(64,64,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(art);Paint q=new Paint(Paint.ANTI_ALIAS_FLAG);q.setStrokeCap(Paint.Cap.ROUND);q.setColor(0x7a6f9bb9);q.setStrokeWidth(3.4f);
        for(int layer=0;layer<2;layer++){q.setColor(layer==0?0x88748fa8:0xfff7fcff);q.setStrokeWidth(layer==0?3.6f:1.85f);for(int n=0;n<6;n++){c.save();c.rotate(n*60,32,32);c.drawLine(32,32,32,6,q);c.drawLine(32,15,24,7,q);c.drawLine(32,15,40,7,q);c.drawLine(32,24,25,17,q);c.drawLine(32,24,39,17,q);c.restore();}}
        return art;
    }
    private float dp(float x){return d*x;}
    private void fill(int color){p.setShader(null);p.setColorFilter(null);p.setStyle(Paint.Style.FILL);p.setColor(color);}
    private void circle(Canvas c,float x,float y,float r,int color){fill(color);c.drawCircle(x,y,r,p);}
    private float frac(float n){return n-(float)Math.floor(n);}
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();lastFrame=0;invalidate();}
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);lastFrame=0;if(visibility==VISIBLE)invalidate();}
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);if(!a.winter||getWidth()==0||getHeight()==0)return;
        long now=SystemClock.uptimeMillis();float dt=lastFrame==0?0:Math.min(.075f,(now-lastFrame)/1000f);lastFrame=now;
        snowTime+=dt*(.35f+a.winterSpeed/60f);decorTime+=dt;
        if(a.winterSnow)snow(canvas);
        if(a.winterPlow)plow(canvas);
        if(a.winterSanta)santa(canvas);
        if(isShown()&&getWindowVisibility()==VISIBLE&&(a.winterSnow||a.winterSanta||a.winterPlow))postInvalidateOnAnimation();
    }
    private float plowCenter(){return frac(decorTime/20f)*(getWidth()+dp(180))-dp(90);}
    private void snow(Canvas c){
        int count=a.winterIntensity==0?24:a.winterIntensity==1?52:104;float w=getWidth(),h=getHeight();
        float size=.55f+a.winterSize/85f,wind=a.winterIntensity==2?.044f:.013f;
        float plowX=plowCenter();
        for(int i=0;i<count;i++){
            float x=frac(px[i]+snowTime*wind*velocity[i]+.018f*(float)Math.sin(snowTime*.85+phase[i]))*w;
            float y=frac(py[i]+snowTime*(.033f+.027f*a.winterIntensity)*velocity[i])*h;
            if(a.winterPlow&&y>h-dp(33)&&Math.abs(x-plowX)<dp(48))continue;
            float r=dp(radius[i]*size);int tint=a.winterColors?colors[i%colors.length]:0xfff4faff;int alpha=Math.min(240,(int)(82+110*velocity[i]/1.35f));
            if(i%3==0&&r>dp(1.1f)){
                float rr=r*1.7f;c.save();c.translate(x,y);c.rotate((snowTime*15+phase[i]*60)%360);
                fill(Color.WHITE);p.setAlpha(alpha);if(a.winterColors)p.setColorFilter(filters[i%colors.length]);bounds.set(-rr,-rr,rr,rr);c.drawBitmap(crystal,null,bounds,p);p.setColorFilter(null);p.setAlpha(255);c.restore();
            }else{
                circle(c,x,y,r+dp(.45f),0x28688dab);circle(c,x,y,r,(alpha<<24)|(tint&0xffffff));if(r>dp(1.6f))circle(c,x-r*.19f,y-r*.24f,r*.43f,0x70ffffff);
            }
        }
    }
    private void plow(Canvas c){
        if(plow==null)return;float x=plowCenter(),w=dp(100),h=w*plow.getHeight()/plow.getWidth(),floor=getHeight()-dp(5),y=floor-h;
        fill(0x33000000);c.drawOval(x-w*.38f,floor-dp(2),x+w*.38f,floor+dp(3),p);
        fill(Color.WHITE);bounds.set(x-w/2,y,x+w/2,floor);c.drawBitmap(plow,null,bounds,p);
        // Fine powder is thrown out in front of the blade and fades behind it.
        for(int i=0;i<15;i++){float q=frac(decorTime*1.5f+i*.071f),dx=x+w*.40f+dp(16)*q,dy=floor-dp(5)-dp(13)*(float)Math.sin(q*Math.PI);int alpha=(int)(145*(1-q));circle(c,dx,dy,dp(.7f+q*1.1f),(alpha<<24)|0xeaf4ff);}
    }
    private void santa(Canvas c){
        if(santa==null)return;float pass=frac(decorTime/26f);if(pass>.72f)return;float w=dp(112),h=w*santa.getHeight()/santa.getWidth(),x=pass/.72f*(getWidth()+w*2)-w,y=dp(40)+dp(6)*(float)Math.sin(decorTime*1.4f);
        for(int i=0;i<10;i++){float q=frac(decorTime*.65f+i*.1f);float sx=x-w*.5f-dp(50)*q,sy=y+h*.5f+dp(7)*(float)Math.sin(i+decorTime*2);circle(c,sx,sy,dp(1.5f*(1-q)+.4f),((int)(140*(1-q))<<24)|0xffe2aa);}
        fill(Color.WHITE);bounds.set(x-w*.5f,y,x+w*.5f,y+h);c.drawBitmap(santa,null,bounds,p);
    }
}
