package com.sleekhub.app;
import android.content.*;
import android.net.Uri;
import com.google.android.gms.tasks.*;
import com.google.android.gms.wearable.*;
import java.io.*;
import java.util.*;

// Shared phone<->watch protocol (same package+signer both sides, Data Layer).
// Messages: /sleek/check, /sleek/status(json), /sleek/update(pkg), /sleek/update-all, /sleek/note(text)
// Channels: /sleek/file/<name> (either direction), /sleek/apk/<name> (install on receiver)
public class WearLink {
    public interface Cb{void done(String msg);}
    public static void nodes(Context c,final Cb cb){
        Wearable.getNodeClient(c).getConnectedNodes()
          .addOnSuccessListener(ns->{StringBuilder s=new StringBuilder();
              for(Node n:ns){if(s.length()>0)s.append(", ");s.append(n.getDisplayName());}
              cb.done(ns.isEmpty()?"No watch connected":s.toString());})
          .addOnFailureListener(e->cb.done("Wear link error: "+e.getMessage()));}
    public static void message(Context c,final String path,final String data,final Cb cb){
        Wearable.getNodeClient(c).getConnectedNodes().addOnSuccessListener(ns->{
            if(ns.isEmpty()){cb.done("No watch/phone connected");return;}
            for(Node n:ns)Wearable.getMessageClient(c)
                .sendMessage(n.getId(),path,data==null?new byte[0]:data.getBytes(java.nio.charset.StandardCharsets.UTF_8))
                .addOnSuccessListener(i->cb.done("Sent to "+n.getDisplayName()))
                .addOnFailureListener(e->cb.done("Send failed: "+e.getMessage()));
        }).addOnFailureListener(e->cb.done("Wear link error: "+e.getMessage()));}
    // Stream a content Uri (SAF pick) or file to the other device over a Channel.
    public static void sendStream(final Context c,final String path,final Uri uri,final File file,final Cb cb){
        Wearable.getNodeClient(c).getConnectedNodes().addOnSuccessListener(ns->{
            if(ns.isEmpty()){cb.done("No watch/phone connected");return;}
            final Node node=ns.get(0);
            Wearable.getChannelClient(c).openChannel(node.getId(),path)
              .addOnSuccessListener(ch->new Thread(()->{
                  try{OutputStream out=Tasks.await(Wearable.getChannelClient(c).getOutputStream(ch));
                      InputStream in=file!=null?new FileInputStream(file):c.getContentResolver().openInputStream(uri);
                      byte[] buf=new byte[32768];int n;long total=0;
                      while((n=in.read(buf))>0){out.write(buf,0,n);total+=n;}
                      out.flush();out.close();in.close();
                      Wearable.getChannelClient(c).close(ch);
                      final long t=total;
                      new android.os.Handler(android.os.Looper.getMainLooper()).post(()->cb.done("Sent "+(t/1024)+" KB to "+node.getDisplayName()));
                  }catch(Exception e){new android.os.Handler(android.os.Looper.getMainLooper())
                      .post(()->cb.done("Transfer failed: "+e.getMessage()));}
              }).start())
              .addOnFailureListener(e->cb.done("Channel failed: "+e.getMessage()));
        }).addOnFailureListener(e->cb.done("Wear link error: "+e.getMessage()));}
    public static File receiveDir(Context c){File d=new File(c.getExternalFilesDir(null),"received");
        if(!d.exists())d.mkdirs();return d;}
    public static String safeName(String path,String prefix){
        String n=path.substring(prefix.length());
        try{n=java.net.URLDecoder.decode(n,"UTF-8");}catch(Exception ignored){}
        n=n.replaceAll("[^A-Za-z0-9._-]","_");return n.isEmpty()?"file":n;}
    public static String enc(String n){try{return java.net.URLEncoder.encode(n,"UTF-8");}catch(Exception e){return n;}}
}
