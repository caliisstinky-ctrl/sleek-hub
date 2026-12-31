package com.sleekhub.app;
import android.app.*;
import android.content.*;
import android.os.Build;
import com.google.android.gms.tasks.Tasks;
import com.google.android.gms.wearable.*;
import java.io.*;

// Watch side: receives status replies, files and APKs from phone.
public class WatchWearService extends WearableListenerService {
    @Override public void onMessageReceived(MessageEvent e){try{onMessage(e);}catch(Throwable ignored){}}
    void onMessage(MessageEvent e){
        String data=new String(e.getData(),java.nio.charset.StandardCharsets.UTF_8);
        if(e.getPath().equals("/sleek/status")){
            getSharedPreferences("wear",MODE_PRIVATE).edit().putString("status",data)
                .putLong("statusAt",System.currentTimeMillis()).apply();
            sendBroadcast(new Intent("com.sleekhub.WEAR_STATUS").setPackage(getPackageName()));}
        else if(e.getPath().equals("/sleek/note"))notify("Sleek Hub",data);
    }
    @Override public void onChannelOpened(ChannelClient.Channel ch){try{onChannel(ch);}catch(Throwable ignored){}}
    void onChannel(ChannelClient.Channel ch){
        String path=ch.getPath();boolean apk=path.startsWith("/sleek/apk/");
        if(!apk&&!path.startsWith("/sleek/file/"))return;
        String name=WearLink.safeName(path,apk?"/sleek/apk/":"/sleek/file/");
        new Thread(()->{try{
            InputStream in=Tasks.await(Wearable.getChannelClient(this).getInputStream(ch));
            File out=new File(WearLink.receiveDir(this),name);
            FileOutputStream fos=new FileOutputStream(out);byte[] buf=new byte[32768];int n;
            while((n=in.read(buf))>0)fos.write(buf,0,n);fos.close();in.close();
            Wearable.getChannelClient(this).close(ch);
            notify("Sleek Wear",(apk?"APK received: ":"File received: ")+name);
            sendBroadcast(new Intent("com.sleekhub.WEAR_STATUS").setPackage(getPackageName()));
            if(apk){Intent i=new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                i.putExtra("installFile",out.getAbsolutePath());i.putExtra("installName",name);startActivity(i);}
        }catch(Exception e){notify("Sleek Wear","Receive failed: "+e.getMessage());}}).start();}
    void notify(String t,String b){
        NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(
            new NotificationChannel("hub","Sleek Wear",NotificationManager.IMPORTANCE_DEFAULT));
        Notification.Builder nb=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,"hub"):new Notification.Builder(this);
        nb.setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle(t).setContentText(b).setAutoCancel(true);
        try{nm.notify((int)System.currentTimeMillis(),nb.build());}catch(Exception ignored){}}
}
