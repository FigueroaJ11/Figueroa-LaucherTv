package com.gathin.tvhome;

import android.app.Activity;
import android.graphics.*;
import android.net.*;
import android.os.*;
import android.widget.*;
import com.google.zxing.*;
import com.google.zxing.common.BitMatrix;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

final class FotoWifi implements AutoCloseable {
    final Casa casa;
    final Activity a;
    final String path="/"+UUID.randomUUID().toString().replace("-","").substring(0,16);
    final Handler ui=new Handler(Looper.getMainLooper());
    volatile ServerSocket server;
    volatile Socket connection;
    volatile boolean ended;
    Midnight dialog;
    FotoWifi(Casa casa){this.casa=casa;a=casa.a;}
    void open(){
        dialog=new Midnight(a,"Enviar desde el móvil");
        TextView note=dialog.text("Preparando código…",15,Color.WHITE);
        note.setGravity(17);
        ImageView image=new ImageView(a);
        dialog.box.addView(image,-1,dialog.dp(236));dialog.box.addView(note);
        dialog.d.setOnCancelListener(d->casa.galeria());
        dialog.d.setOnDismissListener(d->close());dialog.show();
        ui.postDelayed(()->{if(!ended){close();casa.msg("Código caducado. Abre otro para volver a intentarlo.");}},180000);
        new Thread(()->{
            try{
                ConnectivityManager cm=a.getSystemService(ConnectivityManager.class);
                LinkProperties lp=cm.getLinkProperties(cm.getActiveNetwork());
                InetAddress ip=null;
                if(lp!=null)for(LinkAddress ad:lp.getLinkAddresses())
                    if(ad.getAddress() instanceof Inet4Address && ad.getAddress().isSiteLocalAddress())ip=ad.getAddress();
                if(ip==null)throw new IOException();
                try(ServerSocket srv=new ServerSocket(0,3,ip)){
                    server=srv;if(ended)return;
                    String host=ip.getHostAddress()+":"+srv.getLocalPort();
                    String url="http://"+host+path;
                    BitMatrix qr=new MultiFormatWriter().encode(url,BarcodeFormat.QR_CODE,480,480);
                    int[] pixels=new int[480*480];
                    for(int i=0;i<pixels.length;i++)pixels[i]=qr.get(i%480,i/480)?Color.BLACK:Color.WHITE;
                    Bitmap b=Bitmap.createBitmap(pixels,480,480,Bitmap.Config.RGB_565);
                    ui.post(()->{
                        if(ended)return;
                        image.setImageBitmap(b);
                        note.setText("Conecta el móvil al mismo Wi-Fi y escanea el QR.\nUna foto · 3 minutos · Atrás para cancelar");
                    });
                    while(!ended){
                        try(Socket s=srv.accept()){
                            connection=s;s.setSoTimeout(10000);
                            if(!s.getInetAddress().isSiteLocalAddress())continue;
                            Bitmap photo=handle(s,host);
                            if(photo!=null){
                                ui.post(()->{if(!ended){close();casa.confirm(photo);}});
                                return;
                            }
                        }catch(IOException ignored){}
                    }
                }
            }catch(Exception ex){ui.post(()->{if(!ended){close();casa.msg("Comprueba la conexión Wi-Fi y vuelve a intentarlo");}});}
        },"FotoLocal").start();
    }
    Bitmap handle(Socket s,String host)throws IOException{
        InputStream in=new BufferedInputStream(s.getInputStream());
        StringBuilder header=new StringBuilder();
        while(header.length()<8192){
            int ch=in.read();if(ch<0)return null;header.append((char)ch);
            int n=header.length();
            if(n>=4&&ch==10&&header.substring(n-4).equals("\r\n\r\n"))break;
        }
        String[] lines=header.toString().split("\r\n");
        int size=0;boolean ok=false,jpeg=false;
        for(String l:lines){
            if(l.equalsIgnoreCase("Host: "+host))ok=true;
            if(l.equalsIgnoreCase("Content-Type: image/jpeg"))jpeg=true;
            if(l.regionMatches(true,0,"Origin:",0,7)&&!l.substring(7).trim().equals("http://"+host))return null;
            if(l.regionMatches(true,0,"Content-Length:",0,15))
                try{size=Integer.parseInt(l.substring(15).trim());}catch(NumberFormatException e){return null;}
        }
        if(!ok||lines.length==0)return null;
        if(lines[0].startsWith("GET "+path+" HTTP/")){send(s,"200 OK",PAGE);return null;}
        if(!lines[0].startsWith("POST "+path+" HTTP/")||!jpeg||size<16||size>1500000){send(s,"400 Bad Request","");return null;}
        byte[] data=new byte[size];new DataInputStream(in).readFully(data);
        BitmapFactory.Options op=new BitmapFactory.Options();op.inJustDecodeBounds=true;
        BitmapFactory.decodeByteArray(data,0,size,op);
        if(!"image/jpeg".equals(op.outMimeType)||op.outWidth>1920||op.outHeight>1080||op.outWidth<1||op.outHeight<1){send(s,"400 Bad Request","");return null;}
        op.inJustDecodeBounds=false;
        Bitmap b=BitmapFactory.decodeByteArray(data,0,size,op);
        send(s,b==null?"400 Bad Request":"200 OK","");return b;
    }
    void send(Socket s,String status,String body)throws IOException{
        byte[] data=body.getBytes(StandardCharsets.UTF_8);
        OutputStream out=s.getOutputStream();
        out.write(("HTTP/1.1 "+status+"\r\nContent-Type: text/html; charset=utf-8\r\nCache-Control: no-store\r\nReferrer-Policy: no-referrer\r\nX-Frame-Options: DENY\r\nContent-Length: "+data.length+"\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        out.write(data);out.flush();
    }
    public void close(){
        ended=true;ui.removeCallbacksAndMessages(null);
        if(dialog!=null&&dialog.d.isShowing())dialog.d.dismiss();
        try{if(server!=null)server.close();}catch(IOException ignored){}
        try{if(connection!=null)connection.close();}catch(IOException ignored){}
    }
    static final String PAGE="""
    <!doctype html><html lang="es"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
    <title>Figueroa TV</title><style>body{background:#080e1b;color:white;font:17px system-ui;margin:10vw auto;padding:26px;max-width:460px}small{color:#81e0ef;letter-spacing:3px}p{color:#c2d3df}label,button{box-sizing:border-box;font:inherit;color:white;display:block;background:#174758;padding:16px;width:100%;text-align:center;border-radius:16px;border:1px solid #63dcee;margin-top:16px}button{background:#3e3266;border-color:#beaaff}button:disabled{opacity:.5}img{width:100%;max-height:36vh;object-fit:contain}</style>
    <small>FIGUEROA TV</small><h1>Tu fondo de pantalla</h1><p>Usa una foto horizontal. Se enviará directamente al televisor por tu red local, sin cifrado. Usa solo una red de confianza.</p>
    <img id="pic" alt=""><label>Elegir foto<input id="file" type="file" accept="image/*" hidden></label><button disabled>Enviar al televisor</button><p id="note" role="status"></p>
    <script>
    const f=document.querySelector('input'),b=document.querySelector('button'),img=document.querySelector('img'),n=document.querySelector('#note');
    function pick(file){
    if(!file||f.disabled)return;
    b.disabled=true;
    if(!file.type.startsWith('image/')){n.textContent='Elige un archivo de imagen.';return}
    if(img.src)URL.revokeObjectURL(img.src);
    img.src=URL.createObjectURL(file);
    const help=document.querySelector('details');if(help)help.open=false;
    }
    f.onchange=()=>pick(f.files[0]);
    document.onpaste=e=>pick(e.clipboardData.files[0]);
    document.ondragover=e=>e.preventDefault();
    document.ondrop=e=>{e.preventDefault();pick(e.dataTransfer.files[0])};
    img.onload=()=>{b.disabled=false;n.textContent=''};img.onerror=()=>n.textContent='Elige una foto JPG o PNG.';
    b.onclick=async()=>{b.disabled=true;n.textContent='Enviando…';try{
    const c=document.createElement('canvas'),r=Math.min(1,1920/img.naturalWidth,1080/img.naturalHeight);
    c.width=Math.max(1,Math.floor(img.naturalWidth*r));c.height=Math.max(1,Math.floor(img.naturalHeight*r));c.getContext('2d').drawImage(img,0,0,c.width,c.height);
    let data;
    for(const q of [.88,.76,.62,.48]){data=await new Promise(done=>c.toBlob(done,'image/jpeg',q));if(data&&data.size<=1500000)break}
    if(!data||!(await fetch(location.pathname,{method:'POST',body:data})).ok)throw Error();
    n.textContent='Foto recibida. Confirma en la TV con el mando.';f.disabled=true;
    }catch(e){n.textContent='No se envió. Vuelve a abrir el QR y revisa el Wi-Fi.';b.disabled=false}};
    </script></html>
    """;
}
