package com.sleekhub.app;
import android.content.Context;
import android.net.wifi.WifiManager;
import android.os.Build;
import io.github.muntashirakon.adb.AbsAdbConnectionManager;
import io.github.muntashirakon.adb.AdbStream;
import io.github.muntashirakon.adb.android.AdbMdns;
import java.io.*;
import java.security.PrivateKey;
import java.security.cert.Certificate;
import java.util.*;
import java.util.concurrent.*;

// Real phone->watch install route, same method Wear Installer 2 uses:
// wireless ADB. The Data Layer channel can only reach Sleek Wear if it is
// already on the watch, so a first install can never go that way. Here Hub
// pairs with the watch's wireless-debugging adbd (6-digit code, SPAKE2+TLS
// via libadb-android), then streams the APK to `cmd package install -S`,
// exactly like `adb install`. Pairing is one-time; the host key persists.
public class WearAdb {
    public interface Log{void line(String s);}
    static void log(Log l,String s){try{if(l!=null)l.line(s);}catch(Throwable ignored){}}

    static class Mgr extends AbsAdbConnectionManager {
        final AdbIdentity id;
        Mgr(AdbIdentity id){this.id=id; setApi(Build.VERSION.SDK_INT);
            setTimeout(30,TimeUnit.SECONDS);}
        @Override protected PrivateKey getPrivateKey(){return id.key;}
        @Override protected Certificate getCertificate(){return id.cert;}
        @Override protected String getDeviceName(){return "Sleek Hub";}
    }
    static Mgr mgr(Context c) throws Exception {
        // Conscrypt provides the TLS 1.3 stack pairing needs on-device.
        try{java.security.Security.insertProviderAt(
            new org.conscrypt.OpenSSLProvider(),1);}catch(Throwable ignored){}
        return new Mgr(AdbIdentity.loadOrCreate(c.getFilesDir()));
    }

    public static boolean pair(Context c,String host,int pairPort,String code,Log l){
        Mgr m=null;
        try{log(l,"Pairing with "+host+":"+pairPort+"…");
            m=mgr(c);
            boolean ok=m.pair(host,pairPort,code.trim());
            log(l,ok?"Paired ✓ — now enter the connect port from the watch's main Wireless debugging screen"
                    :"Pairing rejected — check the code/port, keep the watch screen awake, retry");
            return ok;
        }catch(Throwable e){log(l,"Pairing failed: "+msg(e));return false;}
        finally{close(m);}
    }

    public static boolean install(Context c,String host,int port,File apk,Log l){
        Mgr m=null;
        try{
            if(apk==null||!apk.exists()){log(l,"APK missing on phone");return false;}
            log(l,"Connecting to watch "+host+":"+port+"…");
            m=mgr(c);
            if(!m.connect(host,port)){log(l,"Watch refused the connection — is Wireless debugging on, same Wi-Fi, and paired?");return false;}
            log(l,"Connected. Installing "+apk.getName()+" ("+(apk.length()/1024)+" KB)…");
            String out=streamInstall(m,apk);
            boolean ok=out.contains("Success");
            log(l,ok?"Installed on watch ✓":("Install failed: "+out.trim()));
            return ok;
        }catch(Throwable e){log(l,"ADB install failed: "+msg(e));return false;}
        finally{close(m);}
    }

    static String streamInstall(Mgr m,File apk) throws Exception {
        AdbStream st=m.openStream("exec:cmd package install -r -S "+apk.length());
        try{
            OutputStream out=st.openOutputStream();
            InputStream in=new FileInputStream(apk);
            byte[] buf=new byte[32768]; int n;
            while((n=in.read(buf))>0)out.write(buf,0,n);
            in.close(); out.flush();
            // Package manager reads exactly -S bytes, then prints the result.
            InputStream rin=st.openInputStream();
            ByteArrayOutputStream res=new ByteArrayOutputStream();
            long deadline=System.currentTimeMillis()+120000;
            byte[] rb=new byte[4096];
            while(System.currentTimeMillis()<deadline){
                int avail=0; try{avail=st.available();}catch(Throwable ignored){}
                if(avail>0){int r=rin.read(rb,0,Math.min(rb.length,avail));
                    if(r>0){res.write(rb,0,r);
                        String s=res.toString("UTF-8");
                        if(s.contains("Success")||s.contains("Failure"))break;}}
                else if(st.isClosed())break;
                else Thread.sleep(100);
            }
            return res.toString("UTF-8");
        }finally{try{st.close();}catch(Throwable ignored){}}
    }

    // mDNS discovery of wireless-debugging endpoints (connect + pairing),
    // so the user usually only types the pairing code. Returns entries
    // like "connect 192.168.1.7:37123" / "pairing 192.168.1.7:41234".
    public static List<String> discover(Context c,long waitMs){
        final List<String> found=Collections.synchronizedList(new ArrayList<String>());
        WifiManager.MulticastLock lock=null;
        List<AdbMdns> scanners=new ArrayList<>();
        try{
            WifiManager wm=(WifiManager)c.getApplicationContext()
                .getSystemService(Context.WIFI_SERVICE);
            if(wm!=null){lock=wm.createMulticastLock("sleek-hub-adb");
                lock.setReferenceCounted(false); lock.acquire();}
            String[][] types={{AdbMdns.SERVICE_TYPE_TLS_CONNECT,"connect"},
                              {AdbMdns.SERVICE_TYPE_TLS_PAIRING,"pairing"}};
            for(final String[] t:types){
                AdbMdns mdns=new AdbMdns(c,t[0],(host,port)->{
                    String e=t[1]+" "+host.getHostAddress()+":"+port;
                    if(!found.contains(e))found.add(e);});
                mdns.start(); scanners.add(mdns);
            }
            Thread.sleep(waitMs);
        }catch(Throwable ignored){}
        finally{
            for(AdbMdns s:scanners)try{s.stop();}catch(Throwable ignored){}
            try{if(lock!=null&&lock.isHeld())lock.release();}catch(Throwable ignored){}
        }
        return found;
    }
    static void close(Mgr m){try{if(m!=null)m.close();}catch(Throwable ignored){}}
    static String msg(Throwable e){String s=e==null?null:e.getMessage();
        return (s==null||s.isEmpty())?e.getClass().getSimpleName():s;}
}
