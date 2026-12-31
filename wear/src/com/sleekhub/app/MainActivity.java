package com.sleekhub.app;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;

// Sleek Wear v0.1.0 — watch companion for Sleek Hub (same package/signer).
// Check/update phone Sleek apps, transfer files phone<->watch, install APKs both ways.
public class MainActivity extends Activity {
    static final int BG=0xFF000000,SURFACE=0xFF120A24,CARD1=0xFF1A0B26,CARD2=0xFF0D0618,
        PINK=0xFFFF6BCE,VIOLET=0xFFA86BFF,LAV=0xFFE8B7FF,TEXT=0xFFF5F0FF,MUTED=0xFFB8ADD1;
    static final String CATALOG="https://example.com/hub/catalog.json";
    Typeface poppins; LinearLayout content; BroadcastReceiver rx;
    int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    GradientDrawable cardBg(){GradientDrawable g=new GradientDrawable(
        GradientDrawable.Orientation.TL_BR,new int[]{CARD1,CARD2});
        g.setCornerRadius(dp(24));g.setStroke(1,0x33E8B7FF);return g;}
    GradientDrawable gradBg(){GradientDrawable g=new GradientDrawable(
        GradientDrawable.Orientation.LEFT_RIGHT,new int[]{PINK,VIOLET});g.setCornerRadius(dp(20));return g;}
    TextView tv(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);
        t.setTextColor(color);t.setGravity(Gravity.CENTER);if(poppins!=null)t.setTypeface(poppins);return t;}
    Button btn(String s,boolean primary){Button b=new Button(this);b.setText(s);b.setAllCaps(false);
        b.setTextSize(13);if(poppins!=null)b.setTypeface(poppins);
        b.setTextColor(primary?0xFFFFFFFF:TEXT);b.setBackground(primary?gradBg():cardBg());
        b.setPadding(dp(12),dp(6),dp(12),dp(6));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0,dp(4),0,dp(4));b.setLayoutParams(lp);return b;}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    String myVersion(){try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName;}
        catch(Exception e){return "?";}}

    @Override protected void onCreate(Bundle b){super.onCreate(b);
        try{poppins=Typeface.createFromAsset(getAssets(),"fonts/poppins_regular.ttf");}catch(Exception ignored){}
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},7);
        ScrollView sv=new ScrollView(this);sv.setBackgroundColor(BG);sv.setFillViewport(true);
        content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        content.setPadding(dp(28),dp(36),dp(28),dp(48)); // round-screen safe inset
        sv.addView(content);setContentView(sv);
        rx=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){render();}};
        IntentFilter f=new IntentFilter("com.sleekhub.WEAR_STATUS");
        if(Build.VERSION.SDK_INT>=33)registerReceiver(rx,f,Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(rx,f);
        render();handleIntent(getIntent());
        WearLink.message(this,"/sleek/check","",m->{});
    }
    @Override protected void onDestroy(){try{if(rx!=null)unregisterReceiver(rx);}catch(Exception ignored){}super.onDestroy();}
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);handleIntent(i);}
    void handleIntent(Intent i){if(i==null)return;String f=i.getStringExtra("installFile");
        if(f!=null)installFile(new File(f),i.getStringExtra("installName"));}

    void render(){
        content.removeAllViews();
        content.addView(tv("Sleek Wear",20,TEXT));
        TextView sub=tv("v"+myVersion()+" · Hub companion",11,MUTED);
        sub.setPadding(0,dp(2),0,dp(12));content.addView(sub);
        // Phone app updates (status pushed by phone Hub)
        String status=getSharedPreferences("wear",MODE_PRIVATE).getString("status","");
        int updates=0;JSONArray list=null;
        try{JSONObject o=new JSONObject(status);updates=o.optInt("updates");list=o.optJSONArray("apps");}
        catch(Exception ignored){}
        content.addView(tv(list==null?"Tap Check — phone Hub replies with update status":
            updates>0?updates+" phone update(s) ready":"Phone apps up to date",13,updates>0?PINK:MUTED));
        Button check=btn("Check for updates",true);
        check.setOnClickListener(v->{toast("Asking phone…");
            WearLink.message(this,"/sleek/check","",m->toast(m));});
        content.addView(check);
        if(updates>0){Button all=btn("Update all on phone",true);
            all.setOnClickListener(v->WearLink.message(this,"/sleek/update-all","",m->toast(m)));
            content.addView(all);}
        if(list!=null)for(int i=0;i<list.length();i++){try{JSONObject a=list.getJSONObject(i);
            String line=a.optString("name")+" · "+(a.optString("installed").isEmpty()?"not on phone":
                "v"+a.optString("installed"))+(a.optBoolean("update")?" → v"+a.optString("latest"):"");
            TextView t=tv(line,11,a.optBoolean("update")?PINK:MUTED);t.setPadding(0,dp(6),0,0);content.addView(t);
            if(a.optBoolean("update")){final String pkg=a.optString("pkg"),nm=a.optString("name");
                Button u=btn("Update "+nm,false);
                u.setOnClickListener(v->WearLink.message(this,"/sleek/update",pkg,m->toast(m)));
                content.addView(u);}
        }catch(Exception ignored){}}
        // Own update (direct catalog, works on watch Wi-Fi too)
        Button self=btn("Update Sleek Wear",false);
        self.setOnClickListener(v->selfUpdate());content.addView(self);
        // Transfers + installs
        TextView h=tv("Files + installs",14,TEXT);h.setPadding(0,dp(16),0,dp(4));content.addView(h);
        Button bf=btn("Send file to phone",false);bf.setOnClickListener(v->pick(41,"*/*"));content.addView(bf);
        Button ba=btn("Install APK on phone",false);
        ba.setOnClickListener(v->pick(42,"application/vnd.android.package-archive"));content.addView(ba);
        File[] files=WearLink.receiveDir(this).listFiles();
        if(files!=null&&files.length>0){TextView rh=tv("Received",14,TEXT);
            rh.setPadding(0,dp(14),0,dp(4));content.addView(rh);
            for(File f:files){content.addView(tv(f.getName()+" · "+(f.length()/1024)+" KB",11,MUTED));
                if(f.getName().toLowerCase().endsWith(".apk")){Button ib=btn("Install on watch",true);
                    ib.setOnClickListener(v->installFile(f,f.getName()));content.addView(ib);}}}
        TextView foot=tv("Phone side: Sleek Hub → Wear tab",10,MUTED);
        foot.setPadding(0,dp(16),0,0);content.addView(foot);
    }
    void pick(int req,String type){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(type);
        try{startActivityForResult(i,req);}catch(Exception e){toast("No file picker on watch");}}
    @Override protected void onActivityResult(int req,int res,Intent data){
        super.onActivityResult(req,res,data);
        if(res!=RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();String name="file";
        try{android.database.Cursor cur=getContentResolver().query(uri,null,null,null,null);
            if(cur!=null&&cur.moveToFirst()){int idx=cur.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                if(idx>=0&&cur.getString(idx)!=null)name=cur.getString(idx);cur.close();}}catch(Exception ignored){}
        boolean apk=req==42||name.toLowerCase().endsWith(".apk");
        toast("Sending "+name+" to phone…");
        WearLink.sendStream(this,(apk?"/sleek/apk/":"/sleek/file/")+WearLink.enc(name),uri,null,m->toast(m));}

    void selfUpdate(){
        toast("Checking catalog…");
        new Thread(()->{try{
            HttpURLConnection c=(HttpURLConnection)new URL(CATALOG).openConnection();
            c.setConnectTimeout(15000);c.setReadTimeout(30000);
            ByteArrayOutputStream o=new ByteArrayOutputStream();InputStream in=c.getInputStream();
            byte[] buf=new byte[8192];int n;while((n=in.read(buf))>0)o.write(buf,0,n);in.close();
            JSONArray arr=new JSONObject(o.toString("UTF-8")).optJSONArray("apps");
            JSONObject wear=null;
            for(int i=0;arr!=null&&i<arr.length();i++)
                if(arr.getJSONObject(i).optBoolean("wear"))wear=arr.getJSONObject(i);
            if(wear==null)throw new Exception("No Wear entry in catalog");
            long mine=Build.VERSION.SDK_INT>=28?
                getPackageManager().getPackageInfo(getPackageName(),0).getLongVersionCode():100;
            if(wear.optLong("code")<=mine){runOnUiThread(()->toast("Sleek Wear up to date"));return;}
            File out=new File(getCacheDir(),"sleek-wear.apk");
            HttpURLConnection d=(HttpURLConnection)new URL(wear.optString("apkUrl")).openConnection();
            InputStream din=d.getInputStream();FileOutputStream fos=new FileOutputStream(out);
            while((n=din.read(buf))>0)fos.write(buf,0,n);fos.close();din.close();
            String want=wear.optString("sha256");
            if(!want.isEmpty()&&!sha256(out).equalsIgnoreCase(want))throw new Exception("Hash mismatch — blocked");
            final JSONObject w2=wear;runOnUiThread(()->installFile(out,"Sleek Wear v"+w2.optString("version")));
        }catch(Exception e){runOnUiThread(()->toast("Update check failed: "+e.getMessage()
            +" — or push it from Hub → Wear"));}}).start();}
    static String sha256(File f)throws Exception{MessageDigest md=MessageDigest.getInstance("SHA-256");
        InputStream in=new FileInputStream(f);byte[] buf=new byte[16384];int n;
        while((n=in.read(buf))>0)md.update(buf,0,n);in.close();
        StringBuilder sb=new StringBuilder();for(byte b:md.digest())sb.append(String.format("%02x",b));
        return sb.toString();}
    void installFile(File apk,String name){
        if(Build.VERSION.SDK_INT>=26&&!getPackageManager().canRequestPackageInstalls()){
            toast("Allow Sleek Wear to install apps, then try again");
            try{startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:"+getPackageName())));}catch(Exception ignored){}return;}
        new Thread(()->{try{
            PackageInstaller pi=getPackageManager().getPackageInstaller();
            PackageInstaller.SessionParams params=new PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            int sid=pi.createSession(params);PackageInstaller.Session session=pi.openSession(sid);
            OutputStream out=session.openWrite("apk",0,apk.length());
            InputStream in=new FileInputStream(apk);byte[] buf=new byte[16384];int n;
            while((n=in.read(buf))>0)out.write(buf,0,n);
            session.fsync(out);out.close();in.close();
            Intent intent=new Intent(this,InstallReceiver.class);
            intent.setAction("com.sleekhub.INSTALL_DONE");
            intent.putExtra("name",name==null?apk.getName():name);
            PendingIntent pending=PendingIntent.getBroadcast(this,sid,intent,
                PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=31?PendingIntent.FLAG_MUTABLE:0));
            session.commit(pending.getIntentSender());session.close();
        }catch(Exception e){runOnUiThread(()->toast("Install failed: "+e.getMessage()));}}).start();}
}
