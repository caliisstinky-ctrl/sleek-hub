package com.sleekhub.app;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.os.Build;
import com.google.android.gms.tasks.Tasks;
import com.google.android.gms.wearable.*;
import org.json.*;
import java.io.*;

// Phone side: answers watch check/update requests, receives files/APKs from watch.
public class PhoneWearService extends WearableListenerService {
    @Override public void onMessageReceived(MessageEvent e){try{onMessage(e);}catch(Throwable ignored){}}
    void onMessage(MessageEvent e){
        String path=e.getPath();
        byte[] raw=e.getData();String data=raw==null?"":new String(raw,java.nio.charset.StandardCharsets.UTF_8);
        if(path.equals("/sleek/check"))replyStatus(e.getSourceNodeId());
        else if(path.equals("/sleek/update")||path.equals("/sleek/update-all")){
            Intent i=new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            i.putExtra(path.equals("/sleek/update-all")?"wearUpdateAll":"wearUpdate",data.isEmpty()?"1":data);
            startActivity(i);notify("Sleek Wear","Watch asked to update "+(data.isEmpty()?"all apps":data));}
        else if(path.equals("/sleek/note"))notify("Sleek Wear",data);
    }
    void replyStatus(String node){
        new Thread(()->{try{
            String json=null;File cache=new File(getFilesDir(),"catalog-cache.json");
            if(cache.exists())json=MainActivity.readAll(new FileInputStream(cache));
            if(json==null)json=MainActivity.readAll(getAssets().open("catalog.json"));
            JSONArray arr=new JSONObject(json).optJSONArray("apps");
            JSONObject out=new JSONObject();JSONArray list=new JSONArray();int up=0;
            for(int i=0;arr!=null&&i<arr.length();i++){JSONObject a=arr.getJSONObject(i);
                if(a.optBoolean("wear"))continue;
                long inst=-1;String ver=null;
                try{PackageInfo pi=getPackageManager().getPackageInfo(a.optString("pkg"),0);
                    inst=Build.VERSION.SDK_INT>=28?pi.getLongVersionCode():pi.versionCode;ver=pi.versionName;}
                catch(Exception ignored){}
                boolean upd=inst>=0&&a.optLong("code")>inst;if(upd)up++;
                JSONObject o=new JSONObject();o.put("name",a.optString("name"));o.put("pkg",a.optString("pkg"));
                o.put("installed",ver==null?"":ver);o.put("latest",a.optString("version"));o.put("update",upd);
                list.put(o);}
            out.put("updates",up);out.put("apps",list);
            Wearable.getMessageClient(this).sendMessage(node,"/sleek/status",
                out.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }catch(Exception ignored){}}).start();}
    @Override public void onChannelOpened(ChannelClient.Channel ch){try{onChannel(ch);}catch(Throwable e){notify("Sleek Wear","Receive failed: "+e.getMessage());}}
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
            notify("Sleek Wear",(apk?"APK from watch: ":"File from watch: ")+name);
            sendBroadcast(new Intent("com.sleekhub.WEAR_FILE").setPackage(getPackageName()));
            if(apk){Intent i=new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                i.putExtra("installFile",out.getAbsolutePath());i.putExtra("installName",name);startActivity(i);}
        }catch(Throwable e){notify("Sleek Wear","Receive failed: "+e.getMessage());}}).start();}
    void notify(String t,String b){try{
        NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        if(nm==null)return;
        if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(
            new NotificationChannel("hub","Sleek Hub",NotificationManager.IMPORTANCE_DEFAULT));
        Notification.Builder nb=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,"hub"):new Notification.Builder(this);
        nb.setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle(t).setContentText(b).setAutoCancel(true);
        try{nm.notify((int)System.currentTimeMillis(),nb.build());}catch(Throwable ignored){}}catch(Throwable ignored){}}
}
