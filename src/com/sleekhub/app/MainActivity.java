package com.sleekhub.app;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.*;

public class MainActivity extends Activity {
    static final int BG=0xFF000000, SURFACE=0xFF120A24, CARD1=0xFF1A0B26, CARD2=0xFF0D0618;
    static final int PINK=0xFFFF6BCE, VIOLET=0xFFA86BFF, LAV=0xFFE8B7FF, TEXT=0xFFF5F0FF, MUTED=0xFFB8ADD1;
    Typeface poppins;
    SharedPreferences prefs;
    List<App> apps=new ArrayList<>();
    LinearLayout content, dock;
    String tab="Home";
    boolean busy=false;
    static final String DEFAULT_MANIFEST="https://example.com/hub/catalog.json";
    String manifestUrl(){String u=prefs.getString("manifestUrl","").trim();return u.isEmpty()?DEFAULT_MANIFEST:u;}
    BroadcastReceiver resultReceiver;
    ArrayDeque<App> updateQueue=new ArrayDeque<>();
    Set<String> autoTried=new HashSet<>();
    boolean autoMode(){return prefs.getString("updateMode","manual").equals("auto");}

    static class App{String name,pkg,version,desc,changelog,apkUrl,sha256,size; long code;
        App(JSONObject o){name=o.optString("name");pkg=o.optString("pkg");version=o.optString("version");
            code=o.optLong("code");desc=o.optString("desc");changelog=o.optString("changelog");
            apkUrl=o.optString("apkUrl");sha256=o.optString("sha256");size=o.optString("size");}}

    int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    GradientDrawable cardBg(int r){GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{CARD1,CARD2});
        g.setCornerRadius(dp(r));g.setStroke(1,0x33E8B7FF);return g;}
    GradientDrawable gradBg(int r){GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{PINK,VIOLET});
        g.setCornerRadius(dp(r));return g;}
    TextView tv(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);
        t.setTextColor(color);if(poppins!=null)t.setTypeface(poppins);return t;}
    Button btn(String s,boolean primary){Button b=new Button(this);b.setText(s);b.setAllCaps(false);
        b.setTextSize(14);if(poppins!=null)b.setTypeface(poppins);
        b.setTextColor(primary?0xFFFFFFFF:TEXT);
        b.setBackground(primary?gradBg(20):cardBg(20));
        b.setPadding(dp(16),dp(8),dp(16),dp(8));return b;}
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    void notify(String title,String body){
        if(!prefs.getBoolean("notify",true))return;
        NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(new NotificationChannel("hub","Sleek Hub",NotificationManager.IMPORTANCE_DEFAULT));
        Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,"hub"):new Notification.Builder(this);
        b.setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle(title).setContentText(body).setAutoCancel(true);
        try{nm.notify((int)System.currentTimeMillis(),b.build());}catch(Exception ignored){}}

    long installedCode(String pkg){try{PackageInfo pi=getPackageManager().getPackageInfo(pkg,0);
        return Build.VERSION.SDK_INT>=28?pi.getLongVersionCode():pi.versionCode;}catch(Exception e){return -1;}}
    String installedVersion(String pkg){try{return getPackageManager().getPackageInfo(pkg,0).versionName;}catch(Exception e){return null;}}
    boolean hasUpdate(App a){long i=installedCode(a.pkg);return i>=0&&a.code>i;}
    int updateCount(){int n=0;for(App a:apps)if(hasUpdate(a))n++;return n;}

    @Override protected void onCreate(Bundle b){super.onCreate(b);
        prefs=getSharedPreferences("hub",MODE_PRIVATE);
        try{poppins=Typeface.createFromAsset(getAssets(),"fonts/poppins_regular.ttf");}catch(Exception ignored){}
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},7);
        loadCatalog();
        FrameLayout root=new FrameLayout(this);root.setBackgroundColor(BG);
        ScrollView sv=new ScrollView(this);sv.setFillViewport(true);
        content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20),dp(24),dp(20),dp(110));
        sv.addView(content);root.addView(sv);
        dock=new LinearLayout(this);dock.setOrientation(LinearLayout.HORIZONTAL);
        dock.setBackground(cardBg(28));dock.setPadding(dp(6),dp(6),dp(6),dp(6));
        FrameLayout.LayoutParams dlp=new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT,Gravity.BOTTOM);
        dlp.setMargins(dp(16),0,dp(16),dp(16));root.addView(dock,dlp);
        setContentView(root);
        resultReceiver=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){
            busy=false;render();
            if(!updateQueue.isEmpty())nextInQueue();
            else if(prefs.getBoolean("autocheck",true))refresh(false);}};
        if(Build.VERSION.SDK_INT>=33)registerReceiver(resultReceiver,new IntentFilter("com.sleekhub.INSTALL_RESULT"),Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(resultReceiver,new IntentFilter("com.sleekhub.INSTALL_RESULT"));
        render();
        if(prefs.getBoolean("autocheck",true))refresh(false);
    }
    @Override protected void onDestroy(){try{if(resultReceiver!=null)unregisterReceiver(resultReceiver);}catch(Exception ignored){}super.onDestroy();}
    @Override protected void onResume(){super.onResume();if(content!=null)render();}

    void loadCatalog(){
        String json=null;
        File cache=new File(getFilesDir(),"catalog-cache.json");
        try{if(cache.exists())json=readAll(new FileInputStream(cache));}catch(Exception ignored){}
        if(json==null)try{json=readAll(getAssets().open("catalog.json"));}catch(Exception ignored){}
        parseCatalog(json);
    }
    void parseCatalog(String json){apps.clear();if(json==null)return;
        try{JSONArray arr=new JSONObject(json).optJSONArray("apps");if(arr==null)return;
            for(int i=0;i<arr.length();i++)apps.add(new App(arr.getJSONObject(i)));}catch(Exception ignored){}}
    static String readAll(InputStream in)throws Exception{ByteArrayOutputStream o=new ByteArrayOutputStream();
        byte[] buf=new byte[8192];int n;while((n=in.read(buf))>0)o.write(buf,0,n);in.close();return o.toString("UTF-8");}

    void render(){
        content.removeAllViews();dock.removeAllViews();
        for(String t:new String[]{"Home","Apps","Bugs","Settings"}){
            Button b=btn(t,t.equals(tab));b.setTextSize(13);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1);
            lp.setMargins(dp(2),0,dp(2),0);dock.addView(b,lp);
            b.setOnClickListener(v->{tab=t;render();});}
        if(tab.equals("Home"))renderHome();
        else if(tab.equals("Apps"))renderApps();
        else if(tab.equals("Bugs"))renderBugs();
        else renderSettings();
    }
    void header(String title,String sub){
        content.addView(tv(title,28,TEXT));
        TextView s=tv(sub,14,MUTED);s.setPadding(0,dp(2),0,dp(16));content.addView(s);}
    LinearLayout card(){LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(cardBg(24));c.setPadding(dp(18),dp(16),dp(18),dp(16));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0,0,0,dp(12));c.setLayoutParams(lp);content.addView(c);return c;}

    void renderHome(){
        header("Sleek Hub","All your Sleek apps, one place");
        LinearLayout hero=card();
        int up=updateCount();
        hero.addView(tv(up>0?up+" update"+(up==1?"":"s")+" ready":"Everything up to date",20,TEXT));
        TextView sub=tv(apps.size()+" apps in catalog · "+(autoMode()?"Auto updates on":"Manual updates")+" · tap an app for details",13,MUTED);
        sub.setPadding(0,dp(4),0,dp(12));hero.addView(sub);
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
        Button all=btn("Update all",true);all.setEnabled(up>0&&!busy);
        all.setOnClickListener(v->updateAll());
        Button ref=btn("Refresh",false);ref.setOnClickListener(v->refresh(true));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1);
        lp.setMargins(0,0,dp(8),0);row.addView(all,lp);
        row.addView(ref,new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1));
        hero.addView(row);
        for(App a:apps)appRow(a);
    }
    void renderApps(){
        header("Apps","Get, update, open or uninstall");
        for(App a:apps)appRow(a);
    }
    void appRow(App a){
        LinearLayout c=card();c.setOrientation(LinearLayout.HORIZONTAL);c.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout mid=new LinearLayout(this);mid.setOrientation(LinearLayout.VERTICAL);
        mid.addView(tv(a.name,17,TEXT));
        long inst=installedCode(a.pkg);
        String state=inst<0?"Not installed · v"+a.version:hasUpdate(a)?
            "v"+installedVersion(a.pkg)+" → v"+a.version+" available":"v"+installedVersion(a.pkg)+" · up to date";
        mid.addView(tv(state,13,hasUpdate(a)?PINK:MUTED));
        c.addView(mid,new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1));
        String label=inst<0?"Get":hasUpdate(a)?"Update":"Open";
        Button b=btn(label,!label.equals("Open"));
        b.setOnClickListener(v->{if(label.equals("Open"))openApp(a);else showSheet(a);});
        c.addView(b);
        c.setOnClickListener(v->showSheet(a));
    }

    void showSheet(App a){
        Dialog d=new Dialog(this);d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(cardBg(28));c.setPadding(dp(22),dp(20),dp(22),dp(20));
        c.addView(tv(a.name,22,TEXT));
        long inst=installedCode(a.pkg);
        TextView meta=tv((inst<0?"Not installed":"Installed v"+installedVersion(a.pkg))+" · Latest v"+a.version
            +(a.size.isEmpty()?"":" · "+a.size),13,MUTED);meta.setPadding(0,dp(4),0,dp(10));c.addView(meta);
        if(!a.desc.isEmpty()){TextView t=tv(a.desc,14,TEXT);t.setPadding(0,0,0,dp(8));c.addView(t);}
        if(!a.changelog.isEmpty()){TextView t=tv("What's new: "+a.changelog,13,MUTED);t.setPadding(0,0,0,dp(12));c.addView(t);}
        // Icon option: OFF by default, per install, only when user selects it.
        CheckBox iconBox=new CheckBox(this);iconBox.setText("Add icon to home screen after install");
        iconBox.setTextColor(MUTED);iconBox.setTextSize(13);iconBox.setChecked(false);
        if(poppins!=null)iconBox.setTypeface(poppins);
        c.addView(iconBox);
        TextView note=tv("Off by default — Hub never adds icons unless you tick this.",12,MUTED);
        note.setPadding(dp(36),0,0,dp(14));c.addView(note);
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
        String label=inst<0?"Get":hasUpdate(a)?"Update":"Reinstall";
        Button main=btn(label,true);
        main.setOnClickListener(v->{d.dismiss();install(a,iconBox.isChecked());});
        row.addView(main,new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1));
        if(inst>=0){Button open=btn("Open",false);open.setOnClickListener(v->{d.dismiss();openApp(a);});
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1);
            lp.setMargins(dp(8),0,0,0);row.addView(open,lp);}
        c.addView(row);
        LinearLayout row2=new LinearLayout(this);row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setPadding(0,dp(10),0,0);
        Button report=btn("Report bug",false);
        report.setOnClickListener(v->{d.dismiss();tab="Bugs";prefs.edit().putString("bugApp",a.name).apply();render();});
        row2.addView(report,new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1));
        if(inst>=0){Button un=btn("Uninstall",false);
            un.setOnClickListener(v->{d.dismiss();uninstall(a);});
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1);
            lp.setMargins(dp(8),0,0,0);row2.addView(un,lp);}
        c.addView(row2);
        d.setContentView(c);
        Window w=d.getWindow();if(w!=null){w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.BOTTOM);}
        d.show();
    }

    void openApp(App a){Intent i=getPackageManager().getLaunchIntentForPackage(a.pkg);
        if(i==null){toast(a.name+" has no launcher screen");return;}
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);}
    void uninstall(App a){try{startActivity(new Intent(Intent.ACTION_DELETE,Uri.parse("package:"+a.pkg)));}
        catch(Exception e){toast("Couldn't open uninstaller");}}

    void updateAll(){updateQueue.clear();App self=null;
        for(App a:apps)if(hasUpdate(a)){if(a.pkg.equals(getPackageName()))self=a;else updateQueue.add(a);}
        if(self!=null)updateQueue.add(self); // self-update last: it restarts Hub
        if(updateQueue.isEmpty()){toast("Nothing to update");return;}
        toast(updateQueue.size()+" update(s) queued");nextInQueue();}
    void nextInQueue(){App a=updateQueue.poll();if(a!=null)install(a,false);}

    void install(App a,boolean addIcon){
        if(busy){toast("Already working on an install");return;}
        if(a.apkUrl==null||a.apkUrl.isEmpty()){
            toast("No download in catalog yet for "+a.name+" — set a manifest URL in Settings and Refresh");return;}
        if(Build.VERSION.SDK_INT>=26&&!getPackageManager().canRequestPackageInstalls()){
            toast("Allow Hub to install apps, then try again");
            try{startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())));}catch(Exception ignored){}
            return;}
        busy=true;toast("Downloading "+a.name+"…");
        new Thread(()->{
            try{
                File out=new File(getCacheDir(),a.pkg+".apk");
                download(a.apkUrl,out);
                if(a.sha256!=null&&!a.sha256.isEmpty()){
                    String got=sha256(out);
                    if(!got.equalsIgnoreCase(a.sha256.trim()))
                        throw new Exception("Hash mismatch — download blocked");
                }
                prefs.edit().putBoolean("pin_"+a.pkg,addIcon).apply();
                runOnUiThread(()->{try{sessionInstall(a,out);}
                    catch(Exception e){busy=false;toast("Install failed: "+e.getMessage());
                        notify(a.name+" install failed",e.getMessage());nextInQueue();}});
            }catch(Exception e){runOnUiThread(()->{busy=false;
                toast(a.name+" failed: "+e.getMessage());notify(a.name+" failed",e.getMessage());nextInQueue();});}
        }).start();
    }
    void download(String url,File out)throws Exception{
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
        c.setConnectTimeout(15000);c.setReadTimeout(60000);
        c.setRequestProperty("User-Agent","SleekHub/0.1.1");
        if(c.getResponseCode()/100!=2)throw new Exception("HTTP "+c.getResponseCode());
        InputStream in=c.getInputStream();FileOutputStream fos=new FileOutputStream(out);
        byte[] buf=new byte[16384];int n;while((n=in.read(buf))>0)fos.write(buf,0,n);
        fos.close();in.close();}
    static String sha256(File f)throws Exception{MessageDigest md=MessageDigest.getInstance("SHA-256");
        InputStream in=new FileInputStream(f);byte[] buf=new byte[16384];int n;
        while((n=in.read(buf))>0)md.update(buf,0,n);in.close();
        StringBuilder sb=new StringBuilder();for(byte b:md.digest())sb.append(String.format("%02x",b));return sb.toString();}

    void sessionInstall(App a,File apk)throws Exception{
        PackageInstaller pi=getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params=new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(a.pkg);
        int sid=pi.createSession(params);
        PackageInstaller.Session session=pi.openSession(sid);
        OutputStream out=session.openWrite("apk",0,apk.length());
        InputStream in=new FileInputStream(apk);byte[] buf=new byte[16384];int n;
        while((n=in.read(buf))>0)out.write(buf,0,n);
        session.fsync(out);out.close();in.close();
        Intent intent=new Intent(this,InstallReceiver.class);
        intent.setAction("com.sleekhub.INSTALL_DONE");
        intent.putExtra("pkg",a.pkg);intent.putExtra("name",a.name);
        PendingIntent pending=PendingIntent.getBroadcast(this,sid,intent,
            PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=31?PendingIntent.FLAG_MUTABLE:0));
        session.commit(pending.getIntentSender());session.close();
        // busy stays true until InstallReceiver reports the result, then queue continues
    }

    void refresh(boolean manual){
        String url=manifestUrl();
        if(manual)toast("Checking for updates…");
        new Thread(()->{try{
            HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
            c.setConnectTimeout(15000);c.setReadTimeout(30000);
            if(c.getResponseCode()/100!=2)throw new Exception("HTTP "+c.getResponseCode());
            String json=readAll(c.getInputStream());
            JSONObject check=new JSONObject(json);
            if(check.optJSONArray("apps")==null)throw new Exception("Manifest has no apps list");
            FileOutputStream fos=new FileOutputStream(new File(getFilesDir(),"catalog-cache.json"));
            fos.write(json.getBytes("UTF-8"));fos.close();
            runOnUiThread(()->{parseCatalog(json);render();
                int up=updateCount();
                if(manual)toast(up>0?up+" update(s) ready":"Everything up to date");
                if(up>0)notify("Sleek Hub",up+" update(s) ready");
                if(autoMode()&&up>0&&!busy){
                    boolean fresh=false;
                    for(App a:apps)if(hasUpdate(a)&&autoTried.add(a.pkg+"@"+a.code))fresh=true;
                    if(fresh){toast("Auto-updating "+up+" app(s)…");updateAll();}
                }});
        }catch(Exception e){runOnUiThread(()->{if(manual)toast("Refresh failed: "+e.getMessage());});}}).start();
    }

    void renderBugs(){
        header("Bugs & Suggestions","Pick an app — version fills itself in");
        LinearLayout c=card();
        Spinner spinner=new Spinner(this);
        List<String> names=new ArrayList<>();for(App a:apps)names.add(a.name);
        ArrayAdapter<String> ad=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,names);
        spinner.setAdapter(ad);
        String pre=prefs.getString("bugApp","");
        for(int i=0;i<names.size();i++)if(names.get(i).equals(pre))spinner.setSelection(i);
        c.addView(spinner);
        final String[] kind={"Bug"};
        LinearLayout kinds=new LinearLayout(this);kinds.setOrientation(LinearLayout.HORIZONTAL);
        kinds.setPadding(0,dp(12),0,dp(12));
        Button bug=btn("Bug",true),sug=btn("Suggestion",false);
        bug.setOnClickListener(v->{kind[0]="Bug";bug.setBackground(gradBg(20));sug.setBackground(cardBg(20));});
        sug.setOnClickListener(v->{kind[0]="Suggestion";sug.setBackground(gradBg(20));bug.setBackground(cardBg(20));});
        kinds.addView(bug,new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1);
        lp.setMargins(dp(8),0,0,0);kinds.addView(sug,lp);c.addView(kinds);
        EditText text=new EditText(this);text.setHint("What happened? Steps help a lot.");
        text.setTextColor(TEXT);text.setHintTextColor(MUTED);text.setBackground(cardBg(16));
        text.setPadding(dp(14),dp(12),dp(14),dp(12));text.setMinLines(4);
        text.setGravity(Gravity.TOP);if(poppins!=null)text.setTypeface(poppins);
        c.addView(text);
        Button send=btn("Send report",true);
        LinearLayout.LayoutParams slp=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.setMargins(0,dp(12),0,0);send.setLayoutParams(slp);c.addView(send);
        send.setOnClickListener(v->{
            String body=text.getText().toString().trim();
            if(body.isEmpty()){toast("Write something first");return;}
            App a=apps.get(spinner.getSelectedItemPosition());
            String ver=installedVersion(a.pkg);
            String report=kind[0]+" · "+a.name+" v"+(ver==null?a.version+" (not installed)":ver)+"\n"+body;
            String old=prefs.getString("reports","");
            prefs.edit().putString("reports",report+"\n---\n"+old).apply();
            Intent share=new Intent(Intent.ACTION_SEND);share.setType("text/plain");
            share.putExtra(Intent.EXTRA_SUBJECT,"Sleek Hub "+kind[0]+": "+a.name);
            share.putExtra(Intent.EXTRA_TEXT,report);
            try{startActivity(Intent.createChooser(share,"Send report"));}
            catch(Exception e){toast("Report saved in Hub");}
            text.setText("");render();});
        String reports=prefs.getString("reports","");
        if(!reports.isEmpty()){LinearLayout rc=card();rc.addView(tv("Past reports",16,TEXT));
            TextView t=tv(reports.trim(),13,MUTED);t.setPadding(0,dp(8),0,0);rc.addView(t);}
    }

    void renderSettings(){
        header("Settings","Manifest, checks, notifications");
        LinearLayout c=card();
        c.addView(tv("Update manifest URL",16,TEXT));
        TextView hint=tv("JSON catalog Hub checks for new versions + APK links. Empty = Sleek default catalog.",13,MUTED);
        hint.setPadding(0,dp(4),0,dp(10));c.addView(hint);
        EditText url=new EditText(this);url.setHint("https://example.com/sleek-manifest.json");
        url.setText(prefs.getString("manifestUrl",""));url.setTextColor(TEXT);url.setHintTextColor(MUTED);
        url.setBackground(cardBg(16));url.setPadding(dp(14),dp(12),dp(14),dp(12));
        url.setInputType(InputType.TYPE_TEXT_VARIATION_URI);url.setSingleLine(true);
        if(poppins!=null)url.setTypeface(poppins);c.addView(url);
        Button save=btn("Save + refresh",true);
        LinearLayout.LayoutParams slp=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.setMargins(0,dp(12),0,0);save.setLayoutParams(slp);c.addView(save);
        save.setOnClickListener(v->{prefs.edit().putString("manifestUrl",url.getText().toString().trim()).apply();
            toast("Saved");refresh(true);});
        LinearLayout cm=card();
        cm.addView(tv("Updates",16,TEXT));
        TextView mh=tv(autoMode()?"Auto: Hub checks, downloads and starts installing updates itself. Android may still ask you to confirm each install."
            :"Manual: Hub checks and tells you, but nothing downloads until you tap Update.",13,MUTED);
        mh.setPadding(0,dp(4),0,dp(10));cm.addView(mh);
        LinearLayout mrow=new LinearLayout(this);mrow.setOrientation(LinearLayout.HORIZONTAL);
        Button man=btn("Manual",!autoMode()),aut=btn("Auto",autoMode());
        man.setOnClickListener(v->{prefs.edit().putString("updateMode","manual").apply();toast("Manual updates");render();});
        aut.setOnClickListener(v->{prefs.edit().putString("updateMode","auto").apply();toast("Auto updates on");render();refresh(true);});
        mrow.addView(man,new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1));
        LinearLayout.LayoutParams mlp=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1);
        mlp.setMargins(dp(8),0,0,0);mrow.addView(aut,mlp);cm.addView(mrow);
        LinearLayout c2=card();
        c2.addView(switchRow("Auto-check on open","autocheck",true));
        c2.addView(switchRow("Notify on updates + installs","notify",true));
        LinearLayout c3=card();
        c3.addView(tv("Home-screen icons",16,TEXT));
        TextView t=tv("Hub never adds icons anywhere by default. The only way is ticking “Add icon to home screen after install” on an app's install sheet, per app, per install.",13,MUTED);
        t.setPadding(0,dp(6),0,0);c3.addView(t);
        LinearLayout c4=card();
        c4.addView(tv("About",16,TEXT));
        TextView a=tv("Sleek Hub v0.1.1 · by Cali\nDownloads are SHA-256 checked when the manifest provides a hash.",13,MUTED);
        a.setPadding(0,dp(6),0,0);c4.addView(a);
    }
    LinearLayout switchRow(String label,String key,boolean def){
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(0,dp(6),0,dp(6));
        row.addView(tv(label,15,TEXT),new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1));
        Switch sw=new Switch(this);sw.setChecked(prefs.getBoolean(key,def));
        sw.setOnCheckedChangeListener((v,checked)->prefs.edit().putBoolean(key,checked).apply());
        row.addView(sw);return row;}
}
