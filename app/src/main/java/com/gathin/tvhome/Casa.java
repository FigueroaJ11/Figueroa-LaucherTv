package com.gathin.tvhome;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.net.Uri;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

final class Casa {
    final MainActivity a;
    final SharedPreferences prefs;
    final Fondo bg;
    File file;
    Casa(MainActivity a, FrameLayout root){
        this.a=a;
        prefs=a.getSharedPreferences("casa",0);
        file=new File(a.getFilesDir(),prefs.getString("fotoActiva","foto.jpg"));
        bg=new Fondo(a);
        root.addView(bg,root.indexOfChild(a.findViewById(R.id.sky))+1,new FrameLayout.LayoutParams(-1,-1));
        tipo(prefs.getInt("tipo",5));
        bg.mode=prefs.getInt("fondo",0);
        if(bg.mode>=3){
            if(file.isFile())cargar();
            else cambiar(1);
        }
    }
    final int[] familias={R.font.lora,R.font.playfairdisplay,R.font.cormorantgaramond,R.font.manrope,R.font.montserrat,R.font.outfit};
    final String[] nombres={"Lora","Playfair Display","Cormorant Garamond","Manrope","Montserrat","Outfit"};
    Typeface fuente(int i){
        Typeface tf=a.getResources().getFont(familias[i]);
        return i==5?tf:Typeface.create(tf,i==2?600:500,false);
    }
    void tipo(int i){
        for(int id:new int[]{R.id.heroName,R.id.clock,R.id.greeting,R.id.date,R.id.ampm}){
            TextView t=a.findViewById(id);
            t.setTypeface(fuente(i));
            t.setIncludeFontPadding(true);
            t.setPadding(t.getPaddingLeft(),0,t.getPaddingRight(),t.getPaddingBottom());
        }
    }
    FotoWifi transfer;
    void letras(){
        int actual=prefs.getInt("tipo",5);
        Typeface[] fonts=new Typeface[6];
        String[] titles=new String[6];
        for(int i=0;i<6;i++){fonts[i]=fuente(i);titles[i]=nombres[i]+"    ·    10:28";}
        Midnight m=new Midnight(a,"Tipografía");
        m.back=()->{tipo(actual);panel();};
        m.rows(titles,null,null,fonts,actual,this::tipo,i->{
            prefs.edit().putInt("tipo",i).apply();
            tipo(i);a.recreate();
        });
    }
    void botones(TextView menu,TextView key){
        menu.setVisibility(View.GONE);
        boton(key,R.drawable.ft_picture,"Fotos y personalización",this::panel);
    }
    void boton(TextView v,int icon,String label,Runnable r){
        v.setVisibility(View.VISIBLE);
        v.setContentDescription(label);
        v.setCompoundDrawablesRelativeWithIntrinsicBounds(icon,0,0,0);
        v.setOnClickListener(b->r.run());
    }
    void panel(){
        Midnight m=new Midnight(a,"Personalizar");
        m.rows(new String[]{"Fondo de pantalla","Tipografía","Restaurar Google TV"},
            null,
            new android.graphics.drawable.Drawable[]{a.getDrawable(R.drawable.ft_photo),a.getDrawable(R.drawable.ft_type),a.getDrawable(R.drawable.ft_return)},
            null,0,null,i->{
                if(i==0)fondos();
                else if(i==1)letras();
                else a.startActivity(new Intent(a,ReturnActivity.class));
            });
    }
    void fondos(){
        boolean photo=file.exists();
        String[] labels=photo?new String[]{"Elegir foto de la TV","Aurora fija","Aurora animada","Negro","Mi foto fija","Mi foto animada"}
            :new String[]{"Elegir foto de la TV","Aurora fija","Aurora animada","Negro"};
        Midnight menu=new Midnight(a,"Fondo de pantalla");
        menu.back=this::panel;
        menu.rows(labels,null,null,null,0,null,i->{
            if(i==0)galeria();
            else if(i==1)cambiar(1);
            else if(i==2)cambiar(2);
            else if(i==3)cambiar(0);
            else {cambiar(i-1);if(bg.photo==null)cargar();}
        });
    }
    void cambiar(int mode){
        prefs.edit().putInt("fondo",mode).apply();
        bg.mode=mode; bg.invalidate();
    }
    void msg(String m){Toast.makeText(a,m,Toast.LENGTH_LONG).show();}
    void cargar(){
        new Thread(()->{
            Bitmap b=BitmapFactory.decodeFile(file.getPath());
            a.runOnUiThread(()->{bg.photo=b;bg.invalidate();});
        }).start();
    }
    void enviar(){
        if(transfer!=null)transfer.close();
        transfer=new FotoWifi(this);transfer.open();
    }
    void galeria(){galeria(0);}
    void galeria(int page){
        if(a.isDestroyed()||a.isFinishing()||!bg.play)return;
        File[] files=a.getFilesDir().listFiles((dir,name)->name.equals("foto.jpg")||name.matches("fondo-[0-9a-f-]+[.]jpg"));
        if(files==null)files=new File[0];
        Arrays.sort(files,Comparator.comparingLong(File::lastModified).reversed());
        int start=page*4;
        if(start>0&&start>=files.length){galeria();return;}
        final File[] photos=Arrays.copyOfRange(files,start,Math.min(start+4,files.length));
        boolean more=start+photos.length<files.length;
        Midnight m=new Midnight(a,"Fotos de la TV");
        String[] labels=new String[photos.length+1+(more?1:0)],hints=new String[labels.length];
        labels[0]="Subir foto desde el móvil";
        hints[0]="Escanea el código QR en la misma red Wi-Fi";
        android.graphics.drawable.Drawable[] icons=new android.graphics.drawable.Drawable[labels.length];
        icons[0]=a.getDrawable(R.drawable.ft_photo);
        for(int i=0;i<photos.length;i++){
            labels[i+1]=photos[i].equals(file)&&bg.mode>=3?"Fondo actual":"Foto "+(files.length-start-i);
            hints[i+1]=new java.text.SimpleDateFormat("dd MMM yyyy  ·  HH:mm",new Locale("es")).format(new Date(photos[i].lastModified()));
        }
        if(more){
            labels[labels.length-1]="Más fotos";
            hints[labels.length-1]="Página "+(page+2);
            icons[labels.length-1]=a.getDrawable(R.drawable.ft_photo);
        }
        m.back=()->{if(page>0)galeria(page-1);else fondos();};
        m.rows(labels,hints,icons,null,0,null,i->{
            if(i==0){enviar();return;}
            if(i>photos.length){galeria(page+1);return;}
            File selected=photos[i-1];
            new Thread(()->{
                Bitmap b=BitmapFactory.decodeFile(selected.getPath());
                a.runOnUiThread(()->{
                    if(!bg.play||a.isDestroyed())return;
                    if(b!=null)preview(b,selected);
                    else {msg("No se pudo abrir la foto");galeria();}
                });
            }).start();
        });
        new Thread(()->{
            for(int i=0;i<photos.length;i++){
                if(!m.loading)return;
                final int index=i+1;
                BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=8;
                Bitmap thumb=BitmapFactory.decodeFile(photos[i].getPath(),opts);
                if(thumb!=null)a.runOnUiThread(()->{if(m.loading)m.thumbs.get(index).setImageBitmap(thumb);});
            }
        }).start();
    }
    void confirm(Bitmap b){
        preview(b,null);
    }
    void usar(Bitmap b,File saved,int mode){
        file=saved;
        prefs.edit().putString("fotoActiva",saved.getName()).putInt("fondo",mode).apply();
        bg.photo=b;bg.mode=mode;bg.invalidate();
    }
    void preview(Bitmap b, File original){
        Midnight m=new Midnight(a,"Vista previa");
        ImageView image=new ImageView(a);image.setImageBitmap(b);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        m.box.addView(image,-1,m.dp(original==null?108:144));
        m.d.setOnCancelListener(d->galeria());
        String[] actions=original==null?new String[]{"Cancelar","Usar foto fija","Usar con movimiento","Solo guardar en la TV"}:
            new String[]{"Volver a mis fotos","Usar foto fija","Usar con movimiento","Eliminar imagen"};
        m.rows(actions,null,null,null,0,null,i->{
            if(i==0){galeria();return;}
            if(original!=null&&i==3){confirmarBorrado(b,original);return;}
            if(original!=null){usar(b,original,i+2);return;}
            new Thread(()->{
                File tmp=null;
                try{
                    tmp=File.createTempFile("foto-",".tmp",a.getFilesDir());
                    File saved=new File(a.getFilesDir(),"fondo-"+UUID.randomUUID()+".jpg");
                    try(FileOutputStream out=new FileOutputStream(tmp)){
                        if(!b.compress(Bitmap.CompressFormat.JPEG,92,out))throw new IOException();
                    }
                    if(!tmp.renameTo(saved))throw new IOException();
                    a.runOnUiThread(()->{if(i==3){msg("Foto guardada");galeria();}else usar(b,saved,i+2);});
                }catch(Exception e){a.runOnUiThread(()->msg("No se pudo guardar la foto"));}
                finally{if(tmp!=null&&tmp.exists())tmp.delete();}
            }).start();
        });
    }
    private void confirmarBorrado(Bitmap foto,File seleccion){
        Midnight m=new Midnight(a,"¿Eliminar esta imagen?");
        ImageView imagen=new ImageView(a);
        imagen.setImageBitmap(foto);
        imagen.setScaleType(ImageView.ScaleType.FIT_CENTER);
        m.box.addView(imagen,-1,m.dp(136));
        boolean actual=seleccion.equals(file)&&bg.mode>=3;
        TextView aviso=m.text("Se borrará solo la copia de la TV. No se puede deshacer."
            +(actual?" El fondo cambiará a Aurora fija.":""),15,Color.WHITE);
        aviso.setPadding(m.dp(10),m.dp(12),m.dp(10),m.dp(12));
        m.box.addView(aviso);
        m.d.setOnCancelListener(d->preview(foto,seleccion));
        m.rows(new String[]{"Cancelar","Eliminar imagen"},null,null,null,0,null,i->{
            if(i!=1){preview(foto,seleccion);return;}
            if(!seleccion.getParentFile().equals(a.getFilesDir())||
                !seleccion.getName().matches("foto[.]jpg|fondo-[0-9a-f-]+[.]jpg")||
                !seleccion.isFile()||!seleccion.delete()){
                msg("No se pudo eliminar la imagen");
                galeria();
                return;
            }
            if(seleccion.equals(file)){
                bg.photo=null;
                if(bg.mode>=3)cambiar(1);
                prefs.edit().remove("fotoActiva").apply();
                file=new File(a.getFilesDir(),"foto.jpg");
            }
            msg("Imagen eliminada");
            galeria();
        });
    }
    void activa(boolean v){
        if(!v&&transfer!=null){transfer.close();transfer=null;}
        bg.play=v;if(v)bg.invalidate();
    }
    static void details(Activity a,String pkg){
        try{a.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+pkg)));}
        catch(Exception e){Toast.makeText(a,"Abre Configuración → Aplicaciones",Toast.LENGTH_LONG).show();}
    }
    static class Fondo extends View{
        int mode; boolean play; Bitmap photo;
        final Paint p=new Paint(Paint.FILTER_BITMAP_FLAG);
        final RectF rect=new RectF();
        final Shader glow=new RadialGradient(0,0,1,0xff093952,0x00168693,Shader.TileMode.CLAMP);
        final Shader violet=new RadialGradient(0,0,1,0xff281652,0x00673398,Shader.TileMode.CLAMP);
        final Matrix m=new Matrix();
        Fondo(Context c){super(c);}
        void luz(Canvas c,Shader shader,float x,float y,float r){
            m.setScale(r,r*.75f);m.postTranslate(x,y);shader.setLocalMatrix(m);
            p.setShader(shader);c.drawRect(0,0,getWidth(),getHeight(),p);p.setShader(null);
        }
        protected void onDraw(Canvas c){
            if(mode==0)return;
            float w=getWidth(),h=getHeight();
            boolean motion=mode==2||mode==4;
            float t=motion?(float)(android.os.SystemClock.uptimeMillis()%60000*2*Math.PI/60000):0;
            float x=(float)Math.sin(t),y=(float)Math.cos(t);
            if(mode<3){
                c.drawColor(0xff030612);
                luz(c,glow,w*(.14f+.24f*x),h*(.45f+.15f*y),w*.8f);
                luz(c,violet,w*(.81f-.15f*y),h*(.55f+.25f*x),w*.61f);
            }else if(photo!=null){
                float z=Math.max(w/photo.getWidth(),h/photo.getHeight())*(mode==4?1.08f+.035f*y:1);
                float dw=z*photo.getWidth(),dh=z*photo.getHeight(),left=(w-dw)*(.5f+.25f*x);
                rect.set(left,(h-dh)/2,left+dw,(h+dh)/2);c.drawBitmap(photo,null,rect,p);
            }
            if(mode>=3)c.drawColor(0x73000000);
            if(play&&motion&&isShown())postInvalidateDelayed(66);
        }
    }
}
