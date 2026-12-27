package ru.zhukhly.bank;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.ImageView;
import java.util.WeakHashMap;

/** Decorations are real foregrounds of their own views, so scrolling, transforms and clipping
 * are handled by Android's rendering pipeline, not by sampled screen coordinates. */
final class WinterDecor implements ViewTreeObserver.OnGlobalLayoutListener, View.OnAttachStateChangeListener {
    private final View root;
    private final BankAppearance appearance;
    private final Bitmap snow,hat;
    private final float density;
    private final WeakHashMap<View,Drawable> decorated=new WeakHashMap<>();
    private WinterDecor(View view,BankAppearance a){root=view;appearance=a;density=view.getResources().getDisplayMetrics().density;snow=load(view.getContext(),"winter_snow_cap");hat=load(view.getContext(),"winter_hat");}
    static Bitmap load(Context c,String name){int id=c.getResources().getIdentifier(name,"drawable",c.getPackageName());if(id==0)return null;try{return BitmapFactory.decodeResource(c.getResources(),id);}catch(Exception e){return null;}}
    static void install(View root,BankAppearance a){
        if(!a.winter||(!a.winterDrifts&&!a.winterHats))return;
        WinterDecor decor=new WinterDecor(root,a);root.addOnAttachStateChangeListener(decor);
        if(root.isAttachedToWindow())decor.onViewAttachedToWindow(root);
    }
    @Override public void onViewAttachedToWindow(View v){if(root.getViewTreeObserver().isAlive())root.getViewTreeObserver().addOnGlobalLayoutListener(this);root.post(()->onGlobalLayout());}
    @Override public void onViewDetachedFromWindow(View v){if(root.getViewTreeObserver().isAlive())root.getViewTreeObserver().removeOnGlobalLayoutListener(this);root.removeOnAttachStateChangeListener(this);}
    @Override public void onGlobalLayout(){if(root.isAttachedToWindow())scan(root,0);}
    private void scan(View v,int depth){
        if(depth>18||v.getVisibility()==View.GONE)return;
        if(!decorated.containsKey(v)){
            float w=v.getWidth()/density,h=v.getHeight()/density;
            boolean icon=!"winter_no_hat".equals(v.getTag())&&(v instanceof ImageView||v instanceof BankIcon||"winter_logo".equals(v.getTag()))&&w>=20&&w<=150&&h>=18&&h<=150;
            boolean card=v.getBackground() instanceof GradientDrawable&&w>=94&&h>=34&&h<=490;
            Drawable graphic=null;
            if(icon&&appearance.winterHats&&hat!=null)graphic=new Hat(hat,density);else if(card&&appearance.winterDrifts&&snow!=null)graphic=new SnowCap(snow,density);
            if(graphic!=null){
                Drawable original=v.getForeground();Drawable foreground=graphic;
                if(original!=null){LayerDrawable layers=new LayerDrawable(new Drawable[]{original,graphic});layers.setPaddingMode(LayerDrawable.PADDING_MODE_STACK);foreground=layers;}
                v.setForegroundGravity(android.view.Gravity.FILL);v.setForeground(foreground);decorated.put(v,foreground);
            }
        }
        if(v instanceof ViewGroup){ViewGroup group=(ViewGroup)v;for(int i=0;i<group.getChildCount();i++)scan(group.getChildAt(i),depth+1);}
    }
    private static abstract class Art extends Drawable {
        final Bitmap bitmap;
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        final float d;
        Art(Bitmap image,float density){bitmap=image;d=density;}
        @Override public void setAlpha(int alpha){paint.setAlpha(alpha);invalidateSelf();}
        @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
    private static final class SnowCap extends Art {
        private final Rect src=new Rect();
        private final RectF dst=new RectF();
        SnowCap(Bitmap image,float density){super(image,density);}
        @Override public void draw(Canvas c){
            Rect b=getBounds();if(b.width()<d*40||b.height()<d*15)return;
            float left=b.left+d*5,right=b.right-d*5,top=b.top+d*.4f,h=Math.min(d*10,b.height()*.16f);
            // Three-slice the photographic snow to keep soft rounded edges from stretching.
            int sw=bitmap.getWidth(),sh=bitmap.getHeight(),edge=Math.max(2,sw/7);float cap=Math.min(d*17,(right-left)*.21f);
            src.set(0,0,edge,sh);dst.set(left,top,left+cap,top+h);c.drawBitmap(bitmap,src,dst,paint);
            src.set(edge,0,sw-edge,sh);dst.set(left+cap,top,right-cap,top+h);c.drawBitmap(bitmap,src,dst,paint);
            src.set(sw-edge,0,sw,sh);dst.set(right-cap,top,right,top+h);c.drawBitmap(bitmap,src,dst,paint);
        }
    }
    private static final class Hat extends Art{
        final RectF dst=new RectF();
        Hat(Bitmap image,float density){super(image,density);}
        @Override public void draw(Canvas c){Rect b=getBounds();if(b.isEmpty())return;float w=Math.min(Math.min(b.width(),b.height())*(b.width()<d*42?.52f:.59f),d*58),h=w*bitmap.getHeight()/bitmap.getWidth();float right=b.centerX()+Math.min(b.width(),b.height())*.5f-d*.4f,top=b.top;dst.set(right-w,top,right,top+h);c.drawBitmap(bitmap,null,dst,paint);}
    }
}
