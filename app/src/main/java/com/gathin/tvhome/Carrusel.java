package com.gathin.tvhome;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.*;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.util.LruCache;

/** Five visible positions, driven by the same focus as the accessible app list. */
final class Carrusel extends View {
    private final AppAdapter apps;
    private final LruCache<String,BitmapShader> icons=new LruCache<>(10);
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Matrix matrix=new Matrix();
    private int current=-1;
    private float offset;
    private ValueAnimator slide;
    private static final int SIZE=384;

    Carrusel(Context context,AppAdapter adapter){
        super(context);
        apps=adapter;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    void reset(){icons.evictAll();current=-1;invalidate();}
    void select(int pos,boolean animate){
        int n=apps.appCount();
        if(pos<0||pos>=n)return;
        if(current==pos){invalidate();return;}
        int step=pos-current;
        if(step==n-1)step=-1;
        else if(step==1-n)step=1;
        boolean move=animate&&current>=0&&Math.abs(step)==1;
        current=pos;
        if(slide!=null)slide.cancel();
        offset=move?Math.max(-1,Math.min(1,offset+step)):0;
        if(move){
            slide=ValueAnimator.ofFloat(offset,0);
            slide.setInterpolator(new DecelerateInterpolator(1.6f));
            slide.setDuration(235);
            slide.addUpdateListener(v->{offset=(float)v.getAnimatedValue();invalidate();});
            slide.start();
        }
        invalidate();
    }
    private Drawable artwork(String pkg){
        Context ctx=getContext();
        try{
            Context other=ctx.createPackageContext(pkg,0);
            Configuration config=new Configuration(other.getResources().getConfiguration());
            config.densityDpi=640;
            Resources high=other.createConfigurationContext(config).getResources();
            int id=other.getApplicationInfo().icon;
            if(id!=0)return high.getDrawable(id,null).mutate();
        }catch(Exception ignored){}
        try{return ctx.getPackageManager().getApplicationIcon(pkg).mutate();}
        catch(Exception e){return ctx.getPackageManager().getDefaultActivityIcon();}
    }
    private static void drawLayer(Canvas canvas,Drawable d,float span){
        if(d==null)return;
        int w=d.getIntrinsicWidth(),h=d.getIntrinsicHeight();
        if(w<=0||h<=0)w=h=1;
        float unit=span*SIZE/Math.max(w,h);
        int left=Math.round((SIZE-w*unit)/2),top=Math.round((SIZE-h*unit)/2);
        d.setBounds(left,top,SIZE-left,SIZE-top);
        d.setFilterBitmap(true);
        d.draw(canvas);
    }
    private BitmapShader icon(String pkg){
        BitmapShader shader=icons.get(pkg);
        if(shader!=null)return shader;
        boolean settings=pkg.equals("com.android.tv.settings");
        Drawable d=settings?getContext().getDrawable(R.drawable.ic_settings).mutate():artwork(pkg);
        Bitmap b=Bitmap.createBitmap(SIZE,SIZE,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b);
        boolean play=pkg.equals("com.android.vending"),xuper=pkg.equals("com.android.mgstxNF");
        c.drawColor(play?Color.WHITE:xuper||pkg.equals("com.spotify.tv.android")?Color.BLACK:0xff161923);
        if(settings){
            d.setTint(0xffbbd4dd);
            drawLayer(c,d,.82f);
        }else if(d instanceof AdaptiveIconDrawable){
            AdaptiveIconDrawable layers=(AdaptiveIconDrawable)d;
            drawLayer(c,layers.getBackground(),1.5f);
            drawLayer(c,layers.getForeground(),play?1.17f:xuper?1.21f:1.42f);
        }else{
            Bitmap bitmap=d instanceof BitmapDrawable?((BitmapDrawable)d).getBitmap():null;
            boolean transparent=bitmap!=null && bitmap.getConfig()!=Bitmap.Config.HARDWARE
                && Color.alpha(bitmap.getPixel(0,0))<32;
            drawLayer(c,d,play?.70f:xuper?.86f:transparent?.79f:1f);
        }
        b.setHasMipMap(true);
        shader=new BitmapShader(b,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
        icons.put(pkg,shader);
        return shader;
    }
    @Override protected void onDraw(Canvas c){
        int n=apps.appCount();
        if(n==0)return;
        float w=getWidth(),y=getHeight()*.515f;
        int mid=Math.max(0,Math.min(n-1,current));
        for(int i=-3;i<=3;i++){
            float t=i+offset,a=Math.abs(t);
            if(a>=3||n<5&&(i<-(n/2)||i>(n-1)/2))continue;
            String pkg=apps.packageAt(Math.floorMod(mid+i,n));
            if(pkg==null)continue;
            float focus=Math.max(0,1-a);
            float x=w*(.5f+Math.signum(t)*(.165f*Math.min(1,a)+.146f*Math.max(0,a-1)));
            float r=w*(.059f+.020f*focus);
            int opacity=Math.round(255*Math.min(1,3-a));
            if(focus>0){
                paint.setShader(null);paint.setColor(Color.WHITE);paint.setAlpha(Math.round(255*focus));
                c.drawCircle(x,y,r+w*.0032f*focus,paint);
                paint.setColor(0x55000000);
                c.drawCircle(x,y,r+w*.0009f*focus,paint);
            }
            BitmapShader s=icon(pkg);
            matrix.setScale(2*r/SIZE,2*r/SIZE);matrix.postTranslate(x-r,y-r);
            s.setLocalMatrix(matrix);paint.setShader(s);paint.setAlpha(opacity);
            c.drawCircle(x,y,r,paint);
        }
        paint.setShader(null);
    }
}
