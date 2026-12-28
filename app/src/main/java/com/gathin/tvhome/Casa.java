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
        bg.tonos(prefs.getInt("izq",0xff093952),prefs.getInt("der",0xff281652));
        root.addView(bg,root.indexOfChild(a.findViewById(R.id.sky))+1,new FrameLayout.LayoutParams(-1,-1));
        tipo(prefs.getInt("tipo",5));
        bg.mode=prefs.getInt("fondo",0);
        if(bg.esFoto()){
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
    void bienvenida(){
        if(a.isFinishing()||a.isDestroyed()||prefs.getBoolean("bienvenida",false))return;
        Midnight m=new Midnight(a,"Inicio Figueroa-593");
        TextView intro=m.text("Usa las flechas para recorrer tus apps y pulsa OK para abrirlas. Pulsa arriba para cambiar el fondo o abrir Ajustes.",16,Color.WHITE);
        intro.setPadding(m.dp(7),0,m.dp(7),m.dp(16));
        m.box.addView(intro);
        m.d.setOnCancelListener(d->prefs.edit().putBoolean("bienvenida",true).apply());
        m.rows(new String[]{"Probar sin cambiar el inicio","Elegir inicio predeterminado","Configuración avanzada"},null,null,null,0,null,i->{
            prefs.edit().putBoolean("bienvenida",true).apply();
            if(i==0)return;
            if(i==2)avanzada();else elegirInicio();
        });
    }
    boolean principal(){
        ResolveInfo r=a.getPackageManager().resolveActivity(new Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME),PackageManager.MATCH_DEFAULT_ONLY);
        return r!=null&&r.activityInfo!=null&&a.getPackageName().equals(r.activityInfo.packageName);
    }
    boolean comprobarInicio;
    void elegirInicio(){
            if(principal()){msg("Figueroa ya es el inicio predeterminado");return;}
            comprobarInicio=true;
            if(android.os.Build.VERSION.SDK_INT>=29){
                android.app.role.RoleManager roles=a.getSystemService(android.app.role.RoleManager.class);
                String home=android.app.role.RoleManager.ROLE_HOME;
                if(roles!=null&&roles.isRoleAvailable(home)){
                    if(roles.isRoleHeld(home)){selector();return;}
                    try{a.startActivityForResult(roles.createRequestRoleIntent(home),593);return;}
                    catch(ActivityNotFoundException|SecurityException ignored){}
                }
            }
            selector();
    }
    void selector(){
        comprobarInicio=true;
        ajustes(Settings.ACTION_HOME_SETTINGS,"Aplicaciones → Aplicaciones predeterminadas → Inicio");
    }
    void ajustes(String accion,String ruta){
        Intent intent=new Intent(accion);
        ResolveInfo r=a.getPackageManager().resolveActivity(intent,PackageManager.MATCH_DEFAULT_ONLY);
        if(r!=null&&r.activityInfo!=null&&!r.activityInfo.packageName.endsWith("frameworkpackagestubs")){
            try{a.startActivity(intent);return;}
            catch(ActivityNotFoundException|SecurityException ignored){}
        }
        msg("Busca en Ajustes → "+ruta+". La disponibilidad depende de la TV.");
        try{a.startActivity(new Intent(Settings.ACTION_SETTINGS));}
        catch(ActivityNotFoundException|SecurityException ignored){comprobarInicio=false;}
    }
    void anterior(){
        new AlertDialog.Builder(a).setTitle("Volver al inicio anterior")
            .setMessage("Selecciona Google TV o el inicio del fabricante y pulsa Siempre si aparece. Si está desactivado, habilítalo primero en Aplicaciones. Comprueba el botón Inicio antes de desinstalar Figueroa.")
            .setPositiveButton("Elegir inicio",(d,i)->selector())
            .setNeutralButton("Aplicaciones",(d,i)->apps()).setNegativeButton("Cancelar",null).show();
    }
    void apps(){
        ajustes(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS,"Aplicaciones → Ver todas");
    }
    void avanzada(){
        String estado=principal()?"Figueroa es el inicio predeterminado":"Figueroa no figura como inicio predeterminado";
        new AlertDialog.Builder(a).setTitle(estado)
            .setItems(new String[]{"Usar Figueroa al pulsar Inicio","Gestionar aplicaciones","Ubicación","Micrófono y cámara","Configurar el mando","Volver al inicio anterior"},(d,i)->{
                switch(i){
                    case 0:elegirInicio();break;
                    case 1:new AlertDialog.Builder(a).setTitle("Elegir aplicaciones")
                        .setMessage("Abre la ficha de cada app que no uses y selecciona Desactivar si está disponible. Puedes volver a habilitarla en la misma ficha. Conserva el inicio original, las entradas y los servicios del sistema.")
                        .setPositiveButton("Ver aplicaciones",(v,j)->apps()).setNegativeButton("Cancelar",null).show();break;
                    case 2:ajustes(Settings.ACTION_LOCATION_SOURCE_SETTINGS,"Privacidad → Ubicación");break;
                    case 3:ajustes(Settings.ACTION_PRIVACY_SETTINGS,"Privacidad → Micrófono o Cámara");break;
                    case 4:new AlertDialog.Builder(a).setTitle("Botón de configuración")
                        .setMessage("Si el botón falla dentro de otras apps, puedes activar Botón Inicio en Accesibilidad. El servicio recibe las pulsaciones del mando también fuera de Figueroa.")
                        .setPositiveButton("Accesibilidad",(v,j)->ajustes(Settings.ACTION_ACCESSIBILITY_SETTINGS,"Accesibilidad"))
                        .setNegativeButton("Cancelar",null).show();break;
                    case 5:anterior();break;
                }
            }).setNegativeButton("Cerrar",null).show();
    }
    void panel(){
        Midnight m=new Midnight(a,"Personalizar");
        m.rows(new String[]{"Fondo de pantalla","Protector de pantalla","Tipografía","Configuración avanzada","Volver al inicio anterior"},
            null,
            new android.graphics.drawable.Drawable[]{a.getDrawable(R.drawable.ft_photo),a.getDrawable(R.drawable.ft_ambient),a.getDrawable(R.drawable.ft_type),a.getDrawable(android.R.drawable.ic_menu_preferences),a.getDrawable(R.drawable.ft_return)},
            null,0,null,i->{
                if(i==0)fondos();
                else if(i==1)protector();
                else if(i==2)letras();
                else if(i==3)avanzada();
                else anterior();
            });
    }
    void protector(){
        try{
            a.startActivity(new Intent("dreamx.two.panel.SETTINGS")
                .setPackage("com.google.android.apps.tv.dreamx")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return;
        }catch(ActivityNotFoundException|SecurityException ignored){
            // Otros televisores usan el selector estándar de Android.
        }
        try{
            a.startActivity(new Intent(Settings.ACTION_DREAM_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }catch(ActivityNotFoundException|SecurityException ex){
            msg("En Configuración abre Sistema → Modo ambiente → Fuente");
            try{a.startActivity(new Intent(Settings.ACTION_SETTINGS));}
            catch(ActivityNotFoundException|SecurityException unavailable){panel();}
        }
    }
    void fondos(){
        String[] labels={"Elegir foto de la TV","Fondos de colores"};
        Midnight menu=new Midnight(a,"Fondo de pantalla");
        menu.back=this::panel;
        menu.rows(labels,null,null,null,0,null,i->{
            if(i==0)galeria();
            else colores();
        });
    }
    void colores(){
        Midnight menu=new Midnight(a,"Fondos de colores");
        menu.back=this::fondos;
        menu.rows(new String[]{"Aurora fija","Aurora animada","Negro","Personalizar"},null,null,null,0,null,i->{
            if(i==3)personalizar();
            else cambiar((i+1)%3);
        });
    }
    void personalizar(){
        Midnight menu=new Midnight(a,"Personalizar colores");
        Fondo muestra=new Fondo(a);
        muestra.mode=5;
        menu.box.addView(muestra,-1,menu.dp(94));
        int[] tonos={prefs.getInt("izq",0xff093952),prefs.getInt("der",0xff281652)};
        muestra.tonos(tonos[0],tonos[1]);
        for(int i=0;i<2;i++){
            final int lado=i;
            float[] hsv=new float[3];
            Color.colorToHSV(tonos[i],hsv);
            menu.box.addView(menu.text(i==0?"Color izquierdo":"Color derecho",15,Color.WHITE));
            SeekBar barra=new SeekBar(a);
            barra.setMax(359);barra.setProgress(Math.round(hsv[0]));
            barra.setKeyProgressIncrement(5);
            barra.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onProgressChanged(SeekBar v,int valor,boolean usuario){
                    hsv[0]=valor;
                    tonos[lado]=Color.HSVToColor(hsv);
                    muestra.tonos(tonos[0],tonos[1]);muestra.invalidate();
                }
                public void onStartTrackingTouch(SeekBar v){}
                public void onStopTrackingTouch(SeekBar v){}
            });
            menu.box.addView(barra,-1,menu.dp(38));
        }
        menu.d.setOnCancelListener(d->colores());
        menu.rows(new String[]{"Aplicar fijo","Aplicar animado"},null,null,null,0,null,i->{
            prefs.edit().putInt("izq",tonos[0]).putInt("der",tonos[1]).apply();
            bg.tonos(tonos[0],tonos[1]);
            cambiar(5+i);
        });
        menu.box.getChildAt(3).requestFocus();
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
        boolean acceso=file.isFile();
        int offset=acceso?3:1;
        int count=acceso?2:4;
        int start=page*count;
        if(start>0&&start>=files.length){galeria();return;}
        final File[] photos=Arrays.copyOfRange(files,start,Math.min(start+count,files.length));
        boolean more=start+photos.length<files.length;
        Midnight m=new Midnight(a,"Fotos de la TV");
        String[] labels=new String[photos.length+offset+(more?1:0)],hints=new String[labels.length];
        labels[0]="Subir foto desde el móvil";
        hints[0]="Escanea el código QR en la misma red Wi-Fi";
        android.graphics.drawable.Drawable[] icons=new android.graphics.drawable.Drawable[labels.length];
        icons[0]=a.getDrawable(R.drawable.ft_photo);
        if(acceso){
            labels[1]="Mi foto fija";labels[2]="Mi foto animada";
            icons[1]=a.getDrawable(R.drawable.ft_photo);
            icons[2]=a.getDrawable(R.drawable.ft_photo);
        }
        for(int i=0;i<photos.length;i++){
            labels[i+offset]=photos[i].equals(file)&&bg.esFoto()?"Fondo actual":"Foto "+(files.length-start-i);
            hints[i+offset]=new java.text.SimpleDateFormat("dd MMM yyyy  ·  HH:mm",new Locale("es")).format(new Date(photos[i].lastModified()));
        }
        if(more){
            labels[labels.length-1]="Más fotos";
            hints[labels.length-1]="Página "+(page+2);
            icons[labels.length-1]=a.getDrawable(R.drawable.ft_photo);
        }
        m.back=()->{if(page>0)galeria(page-1);else fondos();};
        m.rows(labels,hints,icons,null,0,null,i->{
            if(i==0){enviar();return;}
            if(i<offset){cambiar(i+2);if(bg.photo==null)cargar();return;}
            if(i>=offset+photos.length){galeria(page+1);return;}
            File selected=photos[i-offset];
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
                final int index=i+offset;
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
        boolean actual=seleccion.equals(file)&&bg.esFoto();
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
                if(bg.esFoto())cambiar(1);
                prefs.edit().remove("fotoActiva").apply();
                file=new File(a.getFilesDir(),"foto.jpg");
            }
            msg("Imagen eliminada");
            galeria();
        });
    }
    void activa(boolean v){
        if(v&&comprobarInicio){
            comprobarInicio=false;
            msg(principal()?"Figueroa es el inicio predeterminado":"Figueroa no figura como inicio predeterminado. Puedes abrirlo desde Aplicaciones.");
        }
        if(!v&&transfer!=null){transfer.close();transfer=null;}
        bg.play=v;if(v)bg.invalidate();
    }
    static void details(Activity a,String pkg){
        try{a.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+pkg)));}
        catch(Exception e){Toast.makeText(a,"Abre Configuración → Aplicaciones",Toast.LENGTH_LONG).show();}
    }
    static class Fondo extends View{
        int mode; boolean play; Bitmap photo;
        boolean esFoto(){return mode==3||mode==4;}
        Shader izquierda,derecha;
        void tonos(int l,int r){
            izquierda=new RadialGradient(0,0,1,l,l&0xffffff,Shader.TileMode.CLAMP);
            derecha=new RadialGradient(0,0,1,r,r&0xffffff,Shader.TileMode.CLAMP);
        }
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
            boolean motion=mode==2||mode==4||mode==6;
            float t=motion?(float)(android.os.SystemClock.uptimeMillis()%60000*2*Math.PI/60000):0;
            float x=(float)Math.sin(t),y=(float)Math.cos(t);
            if(!esFoto()){
                c.drawColor(0xff030612);
                luz(c,mode>=5?izquierda:glow,w*(.14f+.24f*x),h*(.45f+.15f*y),w*.8f);
                luz(c,mode>=5?derecha:violet,w*(.81f-.15f*y),h*(.55f+.25f*x),w*.61f);
            }else if(photo!=null){
                float z=Math.max(w/photo.getWidth(),h/photo.getHeight())*(mode==4?1.08f+.035f*y:1);
                float dw=z*photo.getWidth(),dh=z*photo.getHeight(),left=(w-dw)*(.5f+.25f*x);
                rect.set(left,(h-dh)/2,left+dw,(h+dh)/2);c.drawBitmap(photo,null,rect,p);
            }
            if(esFoto())c.drawColor(0x73000000);
            if(play&&motion&&isShown())postInvalidateDelayed(66);
        }
    }
}
