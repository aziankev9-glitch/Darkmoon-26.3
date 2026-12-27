package ru.zhukhly.bank;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import java.util.Random;

/** Lightweight original winter decorations. Never takes touch or accessibility focus. */
final class WinterEffects extends View {
    private final BankAppearance a;
    private final View target;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final Rect visible=new Rect(), ownVisible=new Rect();
    private final Point offset=new Point(), ownOffset=new Point();
    private final float d;
    private final float[] px=new float[112],py=new float[112],velocity=new float[112],radius=new float[112],phase=new float[112];
    private final float[][] cards=new float[48][4],hats=new float[35][4];
    private int cardCount,hatCount;
    private float snowTime,decorTime;
    private long lastFrame,lastScan;
    private final int[] colors={0xfff0f8ff,0xff9dd7ff,0xffffc1df,0xffc9b6ff,0xffffe1a0,0xffa9efd9};
    WinterEffects(Context context,BankAppearance appearance,View content){
        super(context);a=appearance;target=content;d=getResources().getDisplayMetrics().density;
        setClickable(false);setFocusable(false);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        Random r=new Random(20261227);for(int i=0;i<px.length;i++){px[i]=r.nextFloat();py[i]=r.nextFloat();velocity[i]=.52f+r.nextFloat()*.83f;radius[i]=.6f+r.nextFloat()*1.9f;phase[i]=r.nextFloat()*6.283f;}
    }
    private float dp(float x){return d*x;}
    private void fill(int color){p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(color);}
    private void line(Canvas c,float x,float y,float x2,float y2,float width,int color){fill(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(width));p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(x,y,x2,y2,p);p.setStyle(Paint.Style.FILL);}
    private void rect(Canvas c,float l,float t,float r,float b,float rad,int color){fill(color);c.drawRoundRect(l,t,r,b,dp(rad),dp(rad),p);}
    private void circle(Canvas c,float x,float y,float r,int color){fill(color);c.drawCircle(x,y,r,p);}
    private float frac(float n){return n-(float)Math.floor(n);}
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();lastFrame=0;invalidate();}
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);lastFrame=0;if(visibility==VISIBLE)invalidate();}
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);if(!a.winter||getWidth()==0||getHeight()==0)return;
        long now=SystemClock.uptimeMillis();float dt=lastFrame==0?0:Math.min(.075f,(now-lastFrame)/1000f);lastFrame=now;
        snowTime+=dt*(.35f+a.winterSpeed/60f);decorTime+=dt;
        if(now-lastScan>100&&(a.winterDrifts||a.winterHats)){lastScan=now;cardCount=hatCount=0;if(getGlobalVisibleRect(ownVisible,ownOffset))scan(target,0);}
        if(a.winterDrifts)for(int i=0;i<cardCount;i++)drift(canvas,cards[i]);
        if(a.winterHats)for(int i=0;i<hatCount;i++)hat(canvas,hats[i]);
        if(a.winterSnow)snow(canvas);
        if(a.winterPlow)plow(canvas);
        if(a.winterSanta)santa(canvas);
        if(isShown()&&getWindowVisibility()==VISIBLE){boolean animated=a.winterSnow||a.winterSanta||a.winterPlow; if(animated||a.winterDrifts||a.winterHats)postInvalidateDelayed(animated?33:100);}
    }
    private void scan(View v,int depth){
        if(depth>15||v.getVisibility()!=VISIBLE||v.getAlpha()<.65f||!v.getGlobalVisibleRect(visible,offset))return;
        float x=offset.x-ownOffset.x,y=offset.y-ownOffset.y,w=v.getWidth(),h=v.getHeight();
        boolean topVisible=visible.top<=offset.y+dp(1)&&y>=dp(25)&&y<getHeight()-dp(24);
        if(topVisible&&a.winterDrifts&&cardCount<cards.length&&v.getBackground() instanceof GradientDrawable&&w>=dp(94)&&h>=dp(34)&&h<dp(490)&&visible.width()>=w*.88f){
            float[] b=cards[cardCount++];b[0]=x;b[1]=y;b[2]=w;b[3]=h;
        }
        if(topVisible&&a.winterHats&&hatCount<hats.length&&(v instanceof ImageView||v instanceof BankIcon)&&w>=dp(20)&&w<=dp(90)&&h>=dp(18)&&h<=dp(90)){
            float[] b=hats[hatCount++];b[0]=x;b[1]=y;b[2]=w;b[3]=h;
        }
        if(v instanceof ViewGroup){ViewGroup group=(ViewGroup)v;for(int i=0;i<group.getChildCount();i++)scan(group.getChildAt(i),depth+1);}
    }
    private void drift(Canvas c,float[] b){
        float left=b[0]+dp(8),right=b[0]+b[2]-dp(8),y=b[1]+dp(1),span=right-left;
        if(span<dp(28))return;
        float thickness=dp(4.8f);path.reset();path.moveTo(left,y+dp(4));path.quadTo(left+dp(3),y-dp(1),left+dp(10),y);
        path.lineTo(right-dp(9),y);path.quadTo(right-dp(3),y-dp(1),right,y+dp(4));
        int segments=Math.max(4,(int)(span/dp(13)));for(int i=segments;i>=0;i--){float x=left+span*i/segments;float dip=thickness+dp(1.8f)*(float)Math.sin(i*2.2f+left*.06f);float previous=left+span*(i+1)/segments;path.quadTo((x+previous)/2,y+dip+dp(2),x,y+Math.max(dp(2),dip));}path.close();
        p.setStyle(Paint.Style.FILL);p.setShader(new LinearGradient(left,y,right,y+dp(8),new int[]{0xfffbfdff,0xffcfdfec,0xfff8fcff},null,Shader.TileMode.CLAMP));c.drawPath(path,p);p.setShader(null);
    }
    private void snow(Canvas c){
        int count=a.winterIntensity==0?26:a.winterIntensity==1?58:108;float w=getWidth(),h=getHeight();
        float size=.60f+a.winterSize/85f;float wind=a.winterIntensity==2?.045f:.013f;
        float plowX=(frac(decorTime/18f)*(w+dp(100)))-dp(50);
        for(int i=0;i<count;i++){
            float x=frac(px[i]+snowTime*wind*velocity[i]+.018f*(float)Math.sin(snowTime*.85+phase[i]))*w;
            float y=frac(py[i]+snowTime*(.035f+.029f*a.winterIntensity)*velocity[i])*h;
            if(a.winterPlow&&y>h-dp(36)&&Math.abs(x-plowX)<dp(46))continue;
            float r=dp(radius[i]*size);int tint=a.winterColors?colors[i%colors.length]:0xfff4faff;
            int alpha=(int)(100+85*velocity[i]/1.35f);if(i%4==0&&r>dp(1.4f)){
                c.save();c.translate(x,y);c.rotate((snowTime*18+phase[i]*60)%360);int col=(alpha<<24)|(tint&0xffffff);for(int j=0;j<3;j++){float angle=(float)(j*Math.PI/3);float dx=(float)Math.cos(angle)*r*1.6f,dy=(float)Math.sin(angle)*r*1.6f;line(c,-dx,-dy,dx,dy,.9f,col);}c.restore();
            }else{
                circle(c,x+dp(.55f),y+dp(.55f),r+dp(.25f),0x5969869a);circle(c,x,y,r,(alpha<<24)|(tint&0xffffff));
            }
        }
    }
    private void hat(Canvas c,float[] b){
        float x=b[0]+b[2]*.52f,y=b[1]+dp(1),w=Math.min(dp(25),b[2]*.52f);
        c.save();c.translate(x,y);c.rotate(17);path.reset();path.moveTo(-w*.53f,0);path.quadTo(-w*.28f,-w*.93f,w*.10f,-w*.72f);path.quadTo(w*.43f,-w*.47f,w*.38f,0);path.close();fill(0xffbc1737);c.drawPath(path,p);rect(c,-w*.58f,-w*.02f,w*.55f,w*.20f,2,0xfff4f5f8);circle(c,w*.10f,-w*.72f,w*.15f,0xfff6fbff);c.restore();
    }
    private void plow(Canvas c){
        float w=getWidth(),x=frac(decorTime/18f)*(w+dp(100))-dp(50),y=getHeight()-dp(9);
        c.save();c.translate(x,y);c.scale(d,d);
        circle(c,-12,0,5,0xff26313f);circle(c,11,0,5,0xff26313f);circle(c,-12,0,2.2f,0xff98a9bd);circle(c,11,0,2.2f,0xff98a9bd);
        fill(0xffffa63d);c.drawRoundRect(-22,-18,20,-4,4,4,p);fill(0xffe88028);c.drawRoundRect(-20,-27,-1,-11,3,3,p);fill(0xffb4e2f7);c.drawRoundRect(-17,-24,-4,-15,2,2,p);fill(0xffffe08a);c.drawRoundRect(-13,-30,-7,-27,1,1,p);
        path.reset();path.moveTo(17,-12);path.lineTo(33,-18);path.lineTo(35,1);path.lineTo(20,1);path.close();fill(0xff9eb6c8);c.drawPath(path,p);fill(0xfff1f8ff);for(int i=0;i<5;i++)c.drawCircle(35+i*3,-2-(float)Math.abs(Math.sin(decorTime*4+i))*7,1.8f,p);
        c.restore();
    }
    private void santa(Canvas c){
        float passage=frac(decorTime/24f);if(passage>.68f)return;float x=passage/.68f*(getWidth()+dp(155))-dp(75),y=dp(55)+(float)Math.sin(decorTime*1.2)*dp(7);
        c.save();c.translate(x,y);c.scale(d,d);
        for(int i=0;i<8;i++){float sx=-34-i*7,sy=(float)Math.sin(i+decorTime*3)*3;fill(0x99ffe3a1);c.drawCircle(sx,sy,1.5f+(i%2)*.5f,p);}
        fill(0xff9a1a32);c.drawRoundRect(-14,-5,16,5,3,3,p);fill(0xffd9b260);c.drawRoundRect(-19,8,22,10,2,2,p);
        fill(0xffd62e46);c.drawRoundRect(-8,-18,5,-3,4,4,p);fill(0xfff4d0b5);c.drawCircle(-1,-21,5,p);fill(0xfffff7ed);c.drawCircle(1,-18,4,p);
        path.reset();path.moveTo(-7,-24);path.lineTo(-3,-34);path.lineTo(5,-23);path.close();fill(0xffc8213b);c.drawPath(path,p);fill(Color.WHITE);c.drawCircle(-3,-34,2,p);
        fill(0xffa4774a);c.drawOval(25,-6,42,2,p);c.drawOval(38,-11,45,-4,p);p.setStrokeWidth(1.6f);p.setStyle(Paint.Style.STROKE);c.drawLine(29,1,26,7,p);c.drawLine(38,1,41,7,p);c.drawLine(41,-8,40,-15,p);c.drawLine(42,-8,46,-15,p);c.drawLine(12,-1,27,-3,p);p.setStyle(Paint.Style.FILL);c.restore();
    }
}
