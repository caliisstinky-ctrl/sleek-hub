package com.sleekhub.app;
import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import io.github.muntashirakon.adb.AbsAdbConnectionManager;
import io.github.muntashirakon.adb.AdbStream;
import java.io.*;
import java.net.*;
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

    // mDNS discovery of wireless-debugging endpoints (connect + pairing).
    // NOTE: libadb-android's AdbMdns cannot be used here — it only reports
    // a service whose resolved IP equals one of THIS device's own interface
    // addresses (it is built for pairing a phone with itself), so a watch
    // on another IP on the same Wi-Fi was silently dropped and Find never
    // found it. This is our own NSD discovery (serialized resolves, since
    // NsdManager rejects concurrent resolveService calls) plus a raw mDNS
    // multicast query fallback for ROMs where NSD is flaky. Entries look
    // like "connect 192.168.1.7:37123" / "pairing 192.168.1.7:41234";
    // services advertised by this phone itself are tagged "-self" so the
    // UI never mistakes the phone for the watch.
    static final String[][] SVC={{"_adb-tls-connect._tcp","connect"},
                                 {"_adb-tls-pairing._tcp","pairing"},
                                 {"_adb._tcp","connect"}};
    public static List<String> discover(Context c,long waitMs){return discover(c,waitMs,null);}
    public static List<String> discover(Context c,long waitMs,Log l){
        final List<String> found=Collections.synchronizedList(new ArrayList<String>());
        final Set<String> self=ownIps();
        String phoneIp=phoneWifiIp(c);
        log(l,phoneIp!=null?("Phone Wi-Fi IP "+phoneIp+" — searching for watch…")
                           :"Phone Wi-Fi IP unknown (Wi-Fi off?) — searching anyway…");
        WifiManager.MulticastLock lock=null;
        final NsdManager nsd=(NsdManager)c.getApplicationContext()
            .getSystemService(Context.NSD_SERVICE);
        final List<NsdManager.DiscoveryListener> listeners=new ArrayList<>();
        final java.util.concurrent.atomic.AtomicBoolean stop=
            new java.util.concurrent.atomic.AtomicBoolean(false);
        // Serialized resolve queue: concurrent resolves fail ALREADY_ACTIVE.
        final java.util.concurrent.BlockingQueue<Object[]> resolveQ=
            new java.util.concurrent.LinkedBlockingQueue<>();
        Thread resolver=new Thread(()->{
            while(!stop.get()){
                Object[] job;
                try{job=resolveQ.poll(300,TimeUnit.MILLISECONDS);}catch(Exception e){continue;}
                if(job==null)continue;
                final String kind=(String)job[0];
                final NsdServiceInfo info=(NsdServiceInfo)job[1];
                final java.util.concurrent.CountDownLatch done=
                    new java.util.concurrent.CountDownLatch(1);
                try{
                    nsd.resolveService(info,new NsdManager.ResolveListener(){
                        public void onResolveFailed(NsdServiceInfo i,int err){
                            if(err==NsdManager.FAILURE_ALREADY_ACTIVE)
                                resolveQ.offer(job); // retry after current resolve
                            done.countDown();}
                        public void onServiceResolved(NsdServiceInfo i){
                            try{InetAddress h=i.getHost();
                                if(h!=null)addFound(found,self,kind,
                                    h.getHostAddress(),i.getPort(),l);
                            }catch(Throwable ignored){}
                            done.countDown();}
                    });
                }catch(Throwable e){done.countDown();}
                try{done.await(4,TimeUnit.SECONDS);}catch(Exception ignored){}
            }});
        resolver.setDaemon(true);resolver.start();
        Thread raw=new Thread(()->rawMdns(found,self,stop,l));
        raw.setDaemon(true);
        try{
            WifiManager wm=(WifiManager)c.getApplicationContext()
                .getSystemService(Context.WIFI_SERVICE);
            if(wm!=null){lock=wm.createMulticastLock("sleek-hub-adb");
                lock.setReferenceCounted(false); lock.acquire();}
            if(nsd!=null)for(final String[] t:SVC){
                NsdManager.DiscoveryListener dl=new NsdManager.DiscoveryListener(){
                    public void onDiscoveryStarted(String s){}
                    public void onDiscoveryStopped(String s){}
                    public void onStartDiscoveryFailed(String s,int e){
                        log(l,"NSD start failed for "+t[0]+" ("+e+") — raw mDNS still running");}
                    public void onStopDiscoveryFailed(String s,int e){}
                    public void onServiceFound(NsdServiceInfo i){
                        resolveQ.offer(new Object[]{t[1],i});}
                    public void onServiceLost(NsdServiceInfo i){}
                };
                try{nsd.discoverServices(t[0],NsdManager.PROTOCOL_DNS_SD,dl);
                    listeners.add(dl);}catch(Throwable e){
                    log(l,"NSD unavailable for "+t[0]+": "+msg(e));}
            }
            raw.start();
            long t0=System.currentTimeMillis(),deadline=t0+waitMs;
            while(System.currentTimeMillis()<deadline){
                Thread.sleep(250);
                boolean conn=hasKind(found,"connect"),pair=hasKind(found,"pairing");
                long elapsed=System.currentTimeMillis()-t0;
                if(conn&&pair)break;
                // Pairing service only exists while the watch's Pair screen
                // is open; don't make the user wait the full window for it.
                if(conn&&elapsed>4500)break;
            }
        }catch(Throwable ignored){}
        finally{
            stop.set(true);
            if(nsd!=null)for(NsdManager.DiscoveryListener dl:listeners)
                try{nsd.stopServiceDiscovery(dl);}catch(Throwable ignored){}
            try{if(lock!=null&&lock.isHeld())lock.release();}catch(Throwable ignored){}
        }
        return found;
    }
    static boolean hasKind(List<String> found,String kind){
        synchronized(found){for(String e:found)if(e.startsWith(kind+" "))return true;}
        return false;}
    static void addFound(List<String> found,Set<String> self,String kind,
                         String ip,int port,Log l){
        if(ip==null||port<=0)return;
        String e=(self.contains(ip)?kind+"-self":kind)+" "+ip+":"+port;
        if(!found.contains(e)){found.add(e);
            log(l,"Found "+e+(e.contains("-self")?" (this phone, ignoring)":""));}}
    static Set<String> ownIps(){
        Set<String> out=new HashSet<>();
        try{Enumeration<NetworkInterface> nis=NetworkInterface.getNetworkInterfaces();
            while(nis.hasMoreElements()){NetworkInterface ni=nis.nextElement();
                Enumeration<InetAddress> as=ni.getInetAddresses();
                while(as.hasMoreElements()){InetAddress a=as.nextElement();
                    if(a instanceof Inet4Address)out.add(a.getHostAddress());}}
        }catch(Throwable ignored){}
        return out;}
    // Phone's Wi-Fi IPv4, for "are we even on the same subnet" diagnostics.
    public static String phoneWifiIp(Context c){
        try{WifiManager wm=(WifiManager)c.getApplicationContext()
                .getSystemService(Context.WIFI_SERVICE);
            if(wm!=null&&wm.getConnectionInfo()!=null){
                int ip=wm.getConnectionInfo().getIpAddress();
                if(ip!=0)return (ip&0xff)+"."+((ip>>8)&0xff)+"."
                    +((ip>>16)&0xff)+"."+((ip>>24)&0xff);}
        }catch(Throwable ignored){}
        try{NetworkInterface ni=NetworkInterface.getByName("wlan0");
            if(ni!=null){Enumeration<InetAddress> as=ni.getInetAddresses();
                while(as.hasMoreElements()){InetAddress a=as.nextElement();
                    if(a instanceof Inet4Address&&!a.isLoopbackAddress())
                        return a.getHostAddress();}}
        }catch(Throwable ignored){}
        return null;}
    // Quick TCP reachability check for manual IP/port entry.
    public static String probe(String host,int port){
        Socket s=new Socket();
        try{s.connect(new InetSocketAddress(host,port),3000);
            return "Reachable ✓ "+host+":"+port+" answered — pair/install can use it";
        }catch(Exception e){
            return "Not reachable: "+host+":"+port+" ("+msg(e)
                +") — check watch Wireless debugging is on, IP/port copied "
                +"exactly, same Wi-Fi, no VPN/AP isolation";
        }finally{try{s.close();}catch(Throwable ignored){}}}

    // Raw mDNS fallback: PTR queries to 224.0.0.251:5353, parse SRV+A from
    // responses. Covers ROMs/routers where Android NSD discovery stalls.
    static void rawMdns(List<String> found,Set<String> self,
                        java.util.concurrent.atomic.AtomicBoolean stop,Log l){
        MulticastSocket sock=null;
        try{
            sock=new MulticastSocket(5353);
            sock.setReuseAddress(true);
            sock.setSoTimeout(700);
            try{sock.joinGroup(InetAddress.getByName("224.0.0.251"));}
            catch(Throwable ignored){}
            long nextQuery=0;
            byte[] buf=new byte[4096];
            while(!stop.get()){
                long now=System.currentTimeMillis();
                if(now>=nextQuery){nextQuery=now+2000;
                    for(String[] t:SVC)try{
                        byte[] q=mdnsQuery(t[0]+".local");
                        sock.send(new DatagramPacket(q,q.length,
                            InetAddress.getByName("224.0.0.251"),5353));
                    }catch(Throwable ignored){}}
                DatagramPacket p=new DatagramPacket(buf,buf.length);
                try{sock.receive(p);}catch(SocketTimeoutException e){continue;}
                try{parseMdns(p.getData(),p.getLength(),found,self,l);}
                catch(Throwable ignored){}
            }
        }catch(Throwable e){
            // Port 5353 may be held by the system mDNS daemon; NSD above is
            // the primary path, so this fallback failing is not fatal.
        }finally{try{if(sock!=null)sock.close();}catch(Throwable ignored){}}
    }
    static byte[] mdnsQuery(String name)throws Exception{
        ByteArrayOutputStream o=new ByteArrayOutputStream();
        o.write(new byte[]{0,0,0,0,0,1,0,0,0,0,0,0}); // id,flags,qd=1
        for(String label:name.split("\\.")){o.write(label.length());
            o.write(label.getBytes("UTF-8"));}
        o.write(0);o.write(new byte[]{0,12,(byte)0x80,1}); // PTR, IN+QU
        return o.toByteArray();}
    static String dnsName(byte[] d,int[] pos){
        StringBuilder sb=new StringBuilder();int p=pos[0];boolean jumped=false;
        for(int guard=0;guard<64;guard++){
            if(p>=d.length)break;
            int len=d[p]&0xff;
            if(len==0){p++;break;}
            if((len&0xc0)==0xc0){if(p+1>=d.length)break;
                int ptr=((len&0x3f)<<8)|(d[p+1]&0xff);
                if(!jumped)pos[0]=p+2;jumped=true;p=ptr;continue;}
            p++;
            if(p+len>d.length)break;
            if(sb.length()>0)sb.append('.');
            try{sb.append(new String(d,p,len,"UTF-8"));}catch(Exception ignored){}
            p+=len;
        }
        if(!jumped)pos[0]=p;
        return sb.toString();}
    static void parseMdns(byte[] d,int len,List<String> found,Set<String> self,Log l){
        if(len<12)return;
        int qd=u16(d,4),an=u16(d,6),ns=u16(d,8),ar=u16(d,10);
        int[] pos={12};
        for(int i=0;i<qd;i++){dnsName(d,pos);pos[0]+=4;}
        Map<String,String> aRec=new HashMap<>();
        List<Object[]> srv=new ArrayList<>(); // kind, target, port
        int total=an+ns+ar;
        for(int i=0;i<total;i++){
            if(pos[0]+10>len)break;
            String name=dnsName(d,pos);
            if(pos[0]+10>len)break;
            int type=u16(d,pos[0]),rdlen=u16(d,pos[0]+8);
            int rd=pos[0]+10;pos[0]=rd+rdlen;
            if(rd+rdlen>len)break;
            if(type==1&&rdlen==4){ // A
                aRec.put(name,(d[rd]&0xff)+"."+(d[rd+1]&0xff)+"."
                    +(d[rd+2]&0xff)+"."+(d[rd+3]&0xff));}
            else if(type==33&&rdlen>=7){ // SRV
                int port=u16(d,rd+4);int[] tp={rd+6};
                String target=dnsName(d,tp);
                String kind=name.contains("adb-tls-pairing")?"pairing"
                    :(name.contains("adb-tls-connect")||name.contains("._adb.")
                        ||name.startsWith("_adb."))?"connect":null;
                if(kind!=null)srv.add(new Object[]{kind,target,port});}
        }
        for(Object[] s:srv){String ip=aRec.get((String)s[1]);
            if(ip!=null)addFound(found,self,(String)s[0],ip,(Integer)s[2],l);}
    }
    static int u16(byte[] d,int p){return ((d[p]&0xff)<<8)|(d[p+1]&0xff);}
    static void close(Mgr m){try{if(m!=null)m.close();}catch(Throwable ignored){}}
    static String msg(Throwable e){String s=e==null?null:e.getMessage();
        return (s==null||s.isEmpty())?e.getClass().getSimpleName():s;}
}
