package com.gathin.tvhome;
import android.app.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import java.util.function.IntConsumer;

final class Midnight {
    final Activity a;
    final float density;
    final Dialog d;
    final LinearLayout box;
    final java.util.ArrayList<ImageView> thumbs=new java.util.ArrayList<>();
    volatile boolean loading=true;
    Runnable back;
    int dp(float v){return Math.round(v*density);}
    TextView text(String s,int size,int color){
        TextView t=new TextView(a);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif-medium",0));return t;
    }
    Midnight(Activity a,String title){
        this.a=a;density=a.getResources().getDisplayMetrics().density;
        d=new Dialog(a,android.R.style.Theme_Material_Dialog_NoActionBar);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        box=new LinearLayout(a);box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(24),dp(19),dp(24),dp(17));
        box.setBackgroundResource(R.drawable.glass_panel);
        TextView head=text(title,23,Color.WHITE);
        head.setPadding(dp(7),0,0,dp(11));box.addView(head);
        d.setContentView(box);
        Window w=d.getWindow();w.setBackgroundDrawable(new ColorDrawable(0));
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);w.setDimAmount(.55f);
    }
    void show(){
        d.show();
        int width=Math.min(dp(490),(int)(a.getResources().getDisplayMetrics().widthPixels*.86f));
        d.getWindow().setLayout(width,-2);
    }
    void rows(String[] labels,String[] hints,Drawable[] icons,Typeface[] fonts,int current,IntConsumer focus,IntConsumer click){
        MainActivity home=(MainActivity)a;
        boolean preview=box.getChildCount()>1;
        View anchor=a.findViewById(R.id.btnLibraryTop);
        View panel=a.getLayoutInflater().inflate(R.layout.popup_inputs,a.findViewById(R.id.root),false);
        LinearLayout list=panel.findViewById(R.id.rows);
        boolean[] chosen={false};
        PopupWindow popup=preview?null:home.glassPopup(panel,dp(hints!=null?322:fonts!=null?260:230),()->{
            loading=false;
            if(!chosen[0]&&back!=null)anchor.post(()->{
                if(home.canReturnToPhotoMenu())back.run();
            });
        });
        for(int i=0;i<labels.length;i++){
            final int pos=i;
            View row=home.addInputRow(list,popup,0,labels[i],-1,()->{});
            ImageView iv=row.findViewById(R.id.icon);
            thumbs.add(iv);
            if(icons==null)iv.setVisibility(View.GONE);
            else if(icons[i]!=null)iv.setImageDrawable(icons[i]);
            else{
                iv.setImageTintList(null);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iv.getLayoutParams().width=dp(48);iv.getLayoutParams().height=dp(28);
            }
            if(hints!=null&&pos>0&&hints[i]!=null){
                TextView sub=row.findViewById(R.id.status);
                sub.setText(hints[i]);sub.setVisibility(View.VISIBLE);
            }
            TextView title=row.findViewById(R.id.title);
            if(fonts!=null){title.setTypeface(fonts[i]);title.setTextSize(18);}
            if(focus!=null)row.setOnFocusChangeListener((v,on)->{if(on)focus.accept(pos);});
            row.setOnClickListener(v->{
                chosen[0]=true;
                if(preview)d.dismiss();else popup.dismiss();
                anchor.post(()->click.accept(pos));
            });
        }
        if(preview){
            box.addView(panel,-1,-2);
            show();
        }else home.dropIn(popup,panel,anchor,Gravity.END);
        list.getChildAt(current).requestFocus();
    }
}
