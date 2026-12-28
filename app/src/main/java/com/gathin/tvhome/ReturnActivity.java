package com.gathin.tvhome;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

/** The owner confirms each change in Android's own app details. */
public final class ReturnActivity extends Activity {
    final String[] pkgs={"com.google.android.apps.tv.launcherx","com.google.android.tungsten.setupwraith","com.audiocn.karaoke.global.micmanager","com.google.android.apps.mediashell","com.mediatek.miracast","com.homwee.mmp.screenshare","com.homwee.multiscreenshare","com.google.android.play.games","com.homwee.help","com.homwee.store","tv.anoki.acr.anokiacroptin"};
    AlertDialog dialog;
    @Override protected void onResume(){
        super.onResume();
        if(dialog!=null)dialog.dismiss();
        PackageManager pm=getPackageManager();
        AlertDialog.Builder b=new AlertDialog.Builder(this,android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("Volver a Google TV").setOnCancelListener(d->finish()).setNegativeButton("Salir",(d,i)->finish());
        for(int j=0;j<pkgs.length;j++){
            String p=pkgs[j];
            try{
                ApplicationInfo info=pm.getApplicationInfo(p,PackageManager.MATCH_DISABLED_COMPONENTS);
                if(info.enabled)continue;
                b.setMessage("Paso "+(j+1)+" de "+pkgs.length+"  ·  "+info.loadLabel(pm)+"\n\nPulsa Habilitar en la ficha y después Atrás. Se recuperarán las aplicaciones desactivadas, incluidos los servicios de reconocimiento de contenido. No se borrarán tus datos.")
                 .setPositiveButton("Abrir ficha",(d,i)->Casa.details(this,p));
            }catch(Exception ex){
                b.setMessage("No se pudo comprobar "+p+". Usa restaurar.ps1 desde el equipo vinculado.");
            }
            show(b);return;
        }
        ResolveInfo home=pm.resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),PackageManager.MATCH_DEFAULT_ONLY);
        if(home!=null&&home.activityInfo.packageName.equals(pkgs[0])){
            b.setMessage("Google TV ya es el inicio predeterminado. Si quieres borrar este lanzador, selecciona Desinstalar en su ficha. Perderás su configuración y tu fondo local.")
              .setPositiveButton("Ficha del lanzador",(d,i)->Casa.details(this,getPackageName()));
        }else b.setMessage("Antes de desinstalar, configura Google TV como inicio. Si no aparece la opción, usa restaurar.ps1 desde el ordenador.")
            .setPositiveButton("Configurar inicio",(d,i)->{
                try{startActivity(new Intent(android.provider.Settings.ACTION_HOME_SETTINGS));}
                catch(Exception ex){finish();}
            });
        show(b);
    }
    void show(AlertDialog.Builder b){dialog=b.show();dialog.getButton(AlertDialog.BUTTON_NEGATIVE).requestFocus();}
}
