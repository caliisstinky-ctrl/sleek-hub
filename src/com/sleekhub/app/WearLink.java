package com.sleekhub.app;
import android.content.*;
import android.net.Uri;
import com.google.android.gms.tasks.*;
import com.google.android.gms.wearable.*;
import java.io.*;
import java.util.*;

// Shared phone<->watch protocol (same package+signer both sides, Data Layer).
// Every entry point is Throwable-guarded: a GMS/channel failure must report
// an error to the UI, never crash Hub (v0.3.3 crash fix).
public class WearLink {
    public interface Cb{void done(String msg);}
    static void safe(Cb cb,String m){try{if(cb!=null)cb.done(m);}catch(Throwable ignored){}}
    static String err(Throwable e){String m=e==null?null:e.getMessage();
        return (m==null||m.isEmpty())?e.getClass().getSimpleName():m;}
    public static void nodes(Context c,final Cb cb){
        try{Wearable.getNodeClient(c).getConnectedNodes()
          .addOnSuccessListener(ns->{try{StringBuilder s=new StringBuilder();
              for(Node n:ns){if(s.length()>0)s.append(", ");s.append(n.getDisplayName());}
              safe(cb,ns.isEmpty()?"No watch connected":s.toString());}catch(Throwable e){safe(cb,"Wear link error: "+err(e));}})
          .addOnFailureListener(e->safe(cb,"Wear link error: "+err(e)));
        }catch(Throwable e){safe(cb,"Wear link unavailable: "+err(e));}}
    public static void message(Context c,final String path,final String data,final Cb cb){
        try{Wearable.getNodeClient(c).getConnectedNodes().addOnSuccessListener(ns->{
            try{if(ns.isEmpty()){safe(cb,"No watch/phone connected");return;}
            for(Node n:ns)Wearable.getMessageClient(c)
                .sendMessage(n.getId(),path,data==null?new byte[0]:data.getBytes(java.nio.charset.StandardCharsets.UTF_8))
                .addOnSuccessListener(i->safe(cb,"Sent to "+n.getDisplayName()))
                .addOnFailureListener(e->safe(cb,"Send failed: "+err(e)));
            }catch(Throwable e){safe(cb,"Send failed: "+err(e));}
        }).addOnFailureListener(e->safe(cb,"Wear link error: "+err(e)));
        }catch(Throwable e){safe(cb,"Wear link unavailable: "+err(e));}}
    public static void sendStream(final Context c,final String path,final Uri uri,final File file,final Cb cb){
        try{Wearable.getNodeClient(c).getConnectedNodes().addOnSuccessListener(ns->{
            try{if(ns.isEmpty()){safe(cb,"No watch/phone connected");return;}
            final Node node=ns.get(0);
            Wearable.getChannelClient(c).openChannel(node.getId(),path)
              .addOnSuccessListener(ch->new Thread(()->{
                  OutputStream out=null;InputStream in=null;
                  try{out=Tasks.await(Wearable.getChannelClient(c).getOutputStream(ch));
                      in=file!=null?new FileInputStream(file):c.getContentResolver().openInputStream(uri);
                      if(in==null)throw new IOException("Could not open file");
                      byte[] buf=new byte[32768];int n;long total=0;
                      while((n=in.read(buf))>0){out.write(buf,0,n);total+=n;}
                      out.flush();
                      final long t=total;
                      new android.os.Handler(android.os.Looper.getMainLooper()).post(()->safe(cb,"Sent "+(t/1024)+" KB to "+node.getDisplayName()));
                  }catch(Throwable e){new android.os.Handler(android.os.Looper.getMainLooper())
                      .post(()->safe(cb,"Transfer failed: "+err(e)));}
                  finally{try{if(out!=null)out.close();}catch(Throwable ignored){}
                      try{if(in!=null)in.close();}catch(Throwable ignored){}
                      try{Wearable.getChannelClient(c).close(ch);}catch(Throwable ignored){}}
              }).start())
              .addOnFailureListener(e->safe(cb,"Channel failed: "+err(e)));
            }catch(Throwable e){safe(cb,"Transfer failed: "+err(e));}
        }).addOnFailureListener(e->safe(cb,"Wear link error: "+err(e)));
        }catch(Throwable e){safe(cb,"Wear link unavailable: "+err(e));}}
    public static File receiveDir(Context c){File d=new File(c.getExternalFilesDir(null),"received");
        if(!d.exists())d.mkdirs();return d;}
    public static String safeName(String path,String prefix){
        String n=path==null?"":path.substring(Math.min(prefix.length(),path.length()));
        try{n=java.net.URLDecoder.decode(n,"UTF-8");}catch(Exception ignored){}
        n=n.replaceAll("[^A-Za-z0-9._-]","_");return n.isEmpty()?"file":n;}
    public static String enc(String n){try{return java.net.URLEncoder.encode(n==null?"file":n,"UTF-8");}catch(Exception e){return "file";}}
}
