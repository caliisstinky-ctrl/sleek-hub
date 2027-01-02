package com.sleekhub.app;
import android.Manifest;
import android.app.*;
import android.content.*;
import android.provider.MediaStore;
import android.os.Environment;
import android.content.ContentValues;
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
    // Dynamic color engine: theme + fade + Monet feed every surface.
    int BG=0xFF000000, SURFACE=0xFF120A24, CARD1=0xFF1A0B26, CARD2=0xFF0D0618;
    int PINK=0xFFFF6BCE, VIOLET=0xFFA86BFF, LAV=0xFFE8B7FF, TEXT=0xFFF5F0FF, MUTED=0xFFB8ADD1;
    int[] monetCols=null; int monetPrimary=0;
    FrameLayout rootView; ScrollView scrollView; BannerView bannerView; LinearLayout searchBoxRef;
    Handler animHandler=new Handler(Looper.getMainLooper()); int animFrame=0; boolean animRunning=false;
    // name, bg, card, accent, accent2, muted (same family as SleekGisk)
    static final String[][] THEMES={
        {"Sleek","#000000","#120A24","#FF6BCE","#A86BFF","#E8B7FF"},
        {"Phantom Violet","#000000","#120A24","#8B5CF6","#EC4899","#B8A8D8"},
        {"Cyber Mask","#000000","#08131A","#22D3EE","#EC407A","#A8C8D8"},
        {"Mono AMOLED","#000000","#0A0A0A","#F5F0FF","#9E9E9E","#B8B8B8"},
        {"Monet","#000000","#101016","#A78BFA","#F0ABFC","#C4B5FD"},
        {"Ultraviolet","#050208","#1A1033","#A78BFA","#6D28D9","#C4B5FD"},
        {"Ember","#0D0508","#241016","#FF7043","#EC407A","#D8A8B8"},
        {"Sakura Night","#0A0510","#1E0F24","#FF8FAB","#B388FF","#E8C8D8"},
        {"Aurora","#020A0A","#0A1F1E","#34D399","#22D3EE","#A8D8CC"},
        {"Glacier","#020810","#0A1826","#7DD3FC","#818CF8","#A8BCD8"},
        {"Nebula","#05030F","#150E2E","#818CF8","#E879F9","#B8B8E8"}};
    static final int MONET_THEME=4;
    static final String[] FADES={"Theme","Sleek","Phantom","Sunset","Ocean","Aurora","Mono","Monet"};
    static final String[] BANNERS={"Sleek Blocks","Terminal Fox","BBS Login","Starfield","Matrix Rain",
        "Waveform","Sakura Drift","Cassette","Moon Post","Heartbeat","Grid Scan","Minimal Prompt"};
    static int blend(int a,int b,float t){t=Math.max(0,Math.min(1,t));
        int r=Math.round(((a>>16)&255)*(1-t)+((b>>16)&255)*t),
            g=Math.round(((a>>8)&255)*(1-t)+((b>>8)&255)*t),
            bl=Math.round((a&255)*(1-t)+(b&255)*t);
        return 0xFF000000|(r<<16)|(g<<8)|bl;}
    static int alpha(int c,int a){a=Math.max(0,Math.min(255,a));return (a<<24)|(c&0xFFFFFF);}
    static int[] fadeSet(int mode,int acc,int acc2,int[] monet){
        switch(mode){
            case 1:return new int[]{0xFFFF6BCE,0xFFA86BFF,0xFFE8B7FF};
            case 2:return new int[]{0xFF8B5CF6,0xFFEC4899,0xFF312E81};
            case 3:return new int[]{0xFFFFC107,0xFFFF7043,0xFFEC407A};
            case 4:return new int[]{0xFF22D3EE,0xFF3B82F6,0xFF8B5CF6};
            case 5:return new int[]{0xFF34D399,0xFF22D3EE,0xFFA78BFA};
            case 6:return new int[]{0xFFF5F0FF,0xFF9E9E9E,0xFF3A3A3A};
            case 7:return monet!=null&&monet.length>=2?monet:new int[]{acc,acc2,blend(acc,acc2,0.5f)};
            default:return new int[]{acc,acc2,blend(acc,0xFFFFFFFF,0.35f)};}}
    int fadeMode(){return Math.max(0,Math.min(FADES.length-1,prefs.getInt("fade",0)));}
    int[] activeFade(){return fadeSet(fadeMode(),PINK,VIOLET,monetCols);}
    int[] loadMonet(){ // wallpaper colors first, system dynamic fallback
        try{WallpaperManager wm=(WallpaperManager)getSystemService(WALLPAPER_SERVICE);
            WallpaperColors wc=wm==null?null:wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM);
            if(wc!=null){int pr=wc.getPrimaryColor().toArgb();monetPrimary=pr;
                int sec=wc.getSecondaryColor()!=null?wc.getSecondaryColor().toArgb():blend(pr,0xFFFFFFFF,0.35f);
                int ter=wc.getTertiaryColor()!=null?wc.getTertiaryColor().toArgb():blend(pr,0xFF000000,0.25f);
                return new int[]{blend(pr,0xFFFFFFFF,0.25f),blend(sec,0xFFFFFFFF,0.2f),blend(ter,0xFFFFFFFF,0.3f)};}
        }catch(Exception ignored){}
        if(Build.VERSION.SDK_INT>=31){try{int a=getColor(android.R.color.system_accent1_200),
            b=getColor(android.R.color.system_accent2_200),c=getColor(android.R.color.system_accent3_200);
            monetPrimary=a;return new int[]{a,b,c};}catch(Exception ignored){}}
        return null;}
    void applyTheme(){
        int i=Math.max(0,Math.min(THEMES.length-1,prefs.getInt("theme",0)));
        BG=Color.parseColor(THEMES[i][1]);SURFACE=Color.parseColor(THEMES[i][2]);
        PINK=Color.parseColor(THEMES[i][3]);VIOLET=Color.parseColor(THEMES[i][4]);
        LAV=Color.parseColor(THEMES[i][5]);MUTED=blend(LAV,0xFFB8ADD1,0.35f);
        CARD1=blend(SURFACE,0xFFFFFFFF,0.05f);CARD2=blend(SURFACE,0xFF000000,0.35f);
        monetCols=loadMonet();
        if(i==MONET_THEME&&monetCols!=null){PINK=monetCols[0];VIOLET=monetCols[1];
            BG=blend(0xFF000000,monetCols[0],0.07f);SURFACE=blend(0xFF0B0B12,monetCols[0],0.16f);
            CARD1=blend(SURFACE,0xFFFFFFFF,0.05f);CARD2=blend(SURFACE,0xFF000000,0.35f);
            LAV=blend(monetCols[2],0xFFFFFFFF,0.45f);MUTED=blend(LAV,0xFFB8ADD1,0.35f);}
        if(rootView!=null)rootView.setBackgroundColor(BG);}
    int cornerDp(){int[] c={8,24,32};return c[Math.max(0,Math.min(2,prefs.getInt("corners",1)))];}
    boolean compact(){return prefs.getBoolean("compact",false);}
    Typeface poppins;
    SharedPreferences prefs;
    List<App> apps=new ArrayList<>();
    LinearLayout content, dock;
    static final String[] QUOTES={
        "Stay sleek, stay dangerous.","Built different, updated daily.",
        "No icons, no clutter, no mercy.","Phantom mode: quiet, then everywhere.",
        "Clean UI, dirty work ethic.","If it ain't sleek, it ain't shipped.",
        "Fox ears up, bugs down.","Dark glass, bright future.",
        "Update everything, trust nothing stale.","Small app, big main-character energy.",
        "Violet nights, verified hashes.","We don't do scuffed around here.",
        "One tap, every app handled.","Loyalty to the build, always.",
        "Move silent, ship loud.","Cali made it, so it slaps."};
    String openQuote="";
    String tab="Home"; String navSel="Home"; String query=""; String catFilter="Apps"; boolean updatesOnly=false;
    java.util.List<View> animViews=new ArrayList<>(); View bgView;
    int layoutPreset(){return Math.max(0,Math.min(2,prefs.getInt("layoutPreset",0)));} // 0 Game Shelf (default pick), 1 Bento Library, 2 Catalog Radar
    boolean busy=false;
    static final String DEFAULT_MANIFEST="https://murder.pics/hub/catalog.json";
    String manifestUrl(){String u=prefs.getString("manifestUrl","").trim();return u.isEmpty()?DEFAULT_MANIFEST:u;}
    BroadcastReceiver resultReceiver;
    ArrayDeque<App> updateQueue=new ArrayDeque<>();
    String currentPkg=null; boolean advancing=false;
    final android.os.Handler queueHandler=new android.os.Handler(android.os.Looper.getMainLooper());
    Set<String> autoTried=new HashSet<>();
    boolean autoMode(){return prefs.getString("updateMode","manual").equals("auto");}

    static class Extra{String label,url,sha256,note,file;
        Extra(JSONObject o){label=o.optString("label");url=o.optString("url");sha256=o.optString("sha256");
            note=o.optString("note");file=o.optString("file");}}
    static class App{String name,pkg,version,desc,changelog,apkUrl,sha256,size,category,updated; long code; boolean wear;
        java.util.List<Extra> extras=new java.util.ArrayList<>();
        App(JSONObject o){name=o.optString("name");pkg=o.optString("pkg");version=o.optString("version");
            code=o.optLong("code");desc=o.optString("desc");changelog=o.optString("changelog");
            apkUrl=o.optString("apkUrl");sha256=o.optString("sha256");size=o.optString("size");wear=o.optBoolean("wear");
            category=o.optString("category");updated=o.optString("updated",o.optString("date"));
            JSONArray ex=o.optJSONArray("extraDownloads");
            if(ex!=null)for(int i=0;i<ex.length();i++){JSONObject e=ex.optJSONObject(i);
                if(e!=null&&!e.optString("url").isEmpty())extras.add(new Extra(e));}}}

    int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    GradientDrawable cardBg(int r){
        int style=prefs==null?0:Math.max(0,Math.min(2,prefs.getInt("cardStyle",0)));
        GradientDrawable g;
        if(style==1){g=new GradientDrawable();g.setColor(CARD1);}                 // Flat
        else if(style==2){g=new GradientDrawable();g.setColor(alpha(CARD2,0x66));} // Outline
        else g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{CARD1,CARD2}); // Glass
        g.setCornerRadius(dp(r));g.setStroke(style==2?dp(1):1,alpha(LAV,style==2?0x88:0x33));return g;}
    GradientDrawable gradBg(int r){int[] f=activeFade();
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{f[0],f[1]});
        g.setCornerRadius(dp(r));return g;}
    TextView tv(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);
        t.setTextColor(color);if(poppins!=null)t.setTypeface(poppins);return t;}
    Button btn(String s,boolean primary){Button b=new Button(this);b.setText(s);b.setAllCaps(false);
        b.setTextSize(14);if(poppins!=null)b.setTypeface(poppins);
        b.setTextColor(primary?0xFFFFFFFF:TEXT);
        b.setBackground(primary?gradBg(20):cardBg(20));
        b.setPadding(dp(16),dp(8),dp(16),dp(8));return b;}
    void toast(String s){try{Toast.makeText(getApplicationContext(),s,Toast.LENGTH_LONG).show();}catch(Throwable ignored){}}
    void notify(String title,String body){try{
        if(!prefs.getBoolean("notify",true))return;
        NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        if(nm==null)return;
        if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(new NotificationChannel("hub","Sleek Hub",NotificationManager.IMPORTANCE_DEFAULT));
        Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,"hub"):new Notification.Builder(this);
        b.setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle(title).setContentText(body).setAutoCancel(true);
        try{nm.notify((int)System.currentTimeMillis(),b.build());}catch(Throwable ignored){}}catch(Throwable ignored){}}

    long installedCode(String pkg){try{PackageInfo pi=getPackageManager().getPackageInfo(pkg,0);
        return Build.VERSION.SDK_INT>=28?pi.getLongVersionCode():pi.versionCode;}catch(Exception e){return -1;}}
    String installedVersion(String pkg){try{return getPackageManager().getPackageInfo(pkg,0).versionName;}catch(Exception e){return null;}}
    boolean hasUpdate(App a){if(a.wear)return false;long i=installedCode(a.pkg);return i>=0&&a.code>i;}
    App wearApp(){for(App a:apps)if(a.wear)return a;return null;}
    App selfApp(){for(App a:apps)if(!a.wear&&a.pkg.equals(getPackageName()))return a;return null;}
    // Wear OS send state: once this exact Sleek Wear version has been sent
    // AND a watch is connected, every Send button becomes greyed "Sent".
    // A newer catalog version (or a disconnected watch) re-enables Send.
    boolean wearConnected=false; long lastWearCheck=0;
    boolean wearSent(App a){return a!=null&&a.wear&&wearConnected
        &&prefs.getLong("wearSentCode",-1)==a.code
        &&prefs.getString("wearSentVersion","").equals(a.version);}
    void markWearSent(App a){if(a==null)return;
        prefs.edit().putLong("wearSentCode",a.code)
            .putString("wearSentVersion",a.version)
            .putLong("wearSentAt",System.currentTimeMillis()).apply();
        wearConnected=true;render();}
    void checkWearConn(){
        long now=System.currentTimeMillis();
        if(now-lastWearCheck<10000)return;lastWearCheck=now;
        WearLink.nodes(this,m->{wearStatus=m;
            boolean c=!m.startsWith("No watch")&&!m.startsWith("Wear link");
            if(c!=wearConnected){wearConnected=c;
                if(!tab.equals("Wear"))render();}});}
    void greyOut(Button b){b.setEnabled(false);b.setClickable(false);
        b.setTextColor(0xFF8B93B8);b.setAlpha(0.55f);
        GradientDrawable gd=new GradientDrawable();gd.setCornerRadius(dp(20));
        gd.setColor(0xFF23202E);gd.setStroke(1,0xFF3A3648);b.setBackground(gd);}
    int updateCount(){int n=0;for(App a:apps)if(hasUpdate(a))n++;return n;}

    // Auto-send crash log to Muse: POST stack + Hub/Android version to
    // the Sleek server on next open (toggle in Settings, on by default).
    // Hash-deduped so the same log is never sent twice; file stays until
    // dismissed. Only the stack trace + versions — no personal data.
    void uploadCrashLog(){
        try{if(!prefs.getBoolean("crashAutoSend",true))return;
            File f=new File(getFilesDir(),"crash.log");
            if(!f.exists()||f.length()==0)return;
            String log=readAll(new FileInputStream(f));
            if(log.length()>60000)log=log.substring(log.length()-60000);
            String hash=sha256(f);
            if(hash.equals(prefs.getString("crashSentHash","")))return;
            final String body="Sleek Hub v"+installedVersion(getPackageName())
                +" Android "+Build.VERSION.RELEASE+" (SDK "+Build.VERSION.SDK_INT+") "
                +Build.MANUFACTURER+" "+Build.MODEL+"\n"+log;
            new Thread(()->{try{
                HttpURLConnection c=(HttpURLConnection)new URL(
                    "https://murder.pics/hub/api/crash").openConnection();
                c.setRequestMethod("POST");c.setDoOutput(true);
                c.setConnectTimeout(10000);c.setReadTimeout(15000);
                c.setRequestProperty("Content-Type","text/plain; charset=utf-8");
                c.setRequestProperty("User-Agent","SleekHub/"+installedVersion(getPackageName()));
                OutputStream os=c.getOutputStream();
                os.write(body.getBytes("UTF-8"));os.close();
                if(c.getResponseCode()/100==2){
                    prefs.edit().putString("crashSentHash",hash).apply();
                    runOnUiThread(()->toast("Crash log sent to Muse ✓"));}
            }catch(Throwable ignored){}}).start();
        }catch(Throwable ignored){}}
    boolean crashShown=false;
    void showLastCrash(){
        if(crashShown||isFinishing())return;
        try{File f=new File(getFilesDir(),"crash.log");if(!f.exists()||f.length()==0)return;
            crashShown=true;
            String log=readAll(new FileInputStream(f));
            if(log.length()>6000)log=log.substring(log.length()-6000);
            final String full=log;
            String[] lines=log.split("\n");StringBuilder sb=new StringBuilder();
            for(int i=0;i<Math.min(lines.length,16);i++)sb.append(lines[i]).append('\n');
            // File is deleted ONLY on Dismiss — showing must never destroy
            // the evidence (old code deleted before show; a failed show or
            // a missed dialog lost the only crash record).
            new AlertDialog.Builder(this).setTitle("Hub crashed last time")
                .setMessage(sb.toString().trim())
                .setPositiveButton("Dismiss",(d,w)->{try{f.delete();}catch(Throwable ignored){}})
                .setNeutralButton("Copy",(d,w)->{try{
                    android.content.ClipboardManager cm=(android.content.ClipboardManager)
                        getSystemService(CLIPBOARD_SERVICE);
                    if(cm!=null)cm.setPrimaryClip(android.content.ClipData.newPlainText("Sleek Hub crash",full));
                    toast("Crash log copied");}catch(Throwable ignored){}})
                .setNegativeButton("Share",(d,w)->{try{
                    Intent share=new Intent(Intent.ACTION_SEND);share.setType("text/plain");
                    share.putExtra(Intent.EXTRA_SUBJECT,"Sleek Hub crash log");
                    share.putExtra(Intent.EXTRA_TEXT,full);
                    startActivity(Intent.createChooser(share,"Share crash log"));
                }catch(Throwable ignored){}})
                .show();
        }catch(Throwable ignored){}}

    // ---- BBS Haunt splash (fresh/cold open only) ----
    // Small true-ASCII Phantom ghost: black back, blonde spots/muzzle,
    // Akita curled tail + Shepherd muzzle/ears. Two fake loading bars;
    // the text above each bar cycles randomly through things Hub really
    // loads on open (catalog, font, prefs, wallpaper colors, queue...).
    static boolean splashShownThisProcess=false;
    static final String[] SPLASH_GHOST={"     -                      -","     |-\\                 -/#|","     |#*#\\-            /-*##      ----","     |##++*-\\       //#+++#|    /-@@@@@\\\\","     |##++++##\\-----#+++++#|   /@@@---@##\\","      |#++##*##########*+##|  /@@@/   \\###\\","      |###*##########*#####|  @@@|     |##|","      |#*##########*######|   @*#|     |#*|","      |##########*#########\\  \\###\\   /*##/","     /####+++##*####++++##*\\   \\###---###/","     |###+++++######++++*###    \\##*###-/","     |####+++########++#####\\     -----","   //####*#@*@@@@@@@@*#######\\","  |###@@@###@@@###**@@#######*||","    \\@@@*@##@@@#*##@@####@**|","     @*@@@###@@*#@@@@###*@@@|","     \\-----#*##@@@#/--\\*@@@@|","            -------    -----"};
    static final String[] SPLASH_GHOST_CLS={"     V                      V","     VVV                 VVKV","     VKKKVV            VVVKK      VVVV","     VKKPPVVV       VVKPPPKV    VVBBBBBVV","     VKKPPPPKKVVVVVVKPPPPPKV   VBBBVVVBKKV","      VKPPKKKKKKKKKKKKKVPKKV  VBBBV   VKKKV","      VKKKKKKKKKKKKKKKKKKKKV  BBBV     VKKV","      VKKKKKKKKKKKKKKKKKKKV   BBKV     VKKV","      VKKKKKKKKKKKKKKKKKKKKV  VKKKV   VKKKV","     VKKKKPPPKKKKKKKPPPPKKKV   VKKKVVVKKKV","     VKKKPPPPPKKKKKKPPPPKKKK    VKKKKKKVV","     VKKKKPPPKKKKKKKKPPKKKKKV     VVVVV","   VVKKKKKKBBBBBBBBBBBKKKKKKKV","  VKKKBBBKKKBBBKKKKBBBKKKKKKKKVV","    VBBBBBKKBBBKKKKBBKKKKBBKV","     BBBBBKKKBBBKBBBBKKKBBBBV","     VVVVVVKKKKBBBKVVVVKBBBBV","            VVVVVVV    VVVVV",""};
    static final String[] SPLASH_LINES={
        "loading catalog-cache.json","reading assets/catalog.json",
        "loading fonts/poppins_regular.ttf","reading shared_prefs/hub.xml",
        "applying theme + color fade","reading wallpaper colors (Monet)",
        "checking installed Sleek apps","scanning drawer icons",
        "restoring update queue","checking crash.log",
        "arming ascii banner presets","warming animated background",
        "fetching catalog.json for updates","counting updates ready",
        "loading wear link service","reading layout preset",
        "polishing dark glass","waking the phantom ghost"};
    class SplashView extends View{
        final long t0=System.currentTimeMillis();
        final Random rnd=new Random();
        String lineA,lineB; long nextA=0,nextB=0; boolean done=false;
        SplashView(Context c){super(c);setClickable(true);
            lineA=pick(null);lineB=pick(lineA);
            setOnClickListener(v->finish());}
        String pick(String avoid){String s;do{s=SPLASH_LINES[rnd.nextInt(SPLASH_LINES.length)];}
            while(s.equals(avoid));return s;}
        void finish(){if(done)return;done=true;
            animate().alpha(0f).setDuration(220).withEndAction(()->{
                ViewGroup parent=(ViewGroup)getParent();
                if(parent!=null)parent.removeView(this);}).start();}
        protected void onDraw(Canvas cv){super.onDraw(cv);
            int W=getWidth(),H=getHeight();if(W<=0||H<=0)return;
            long now=System.currentTimeMillis();long el=now-t0;
            if(el>1750){finish();return;}
            if(now>=nextA){lineA=pick(lineB);nextA=now+240+rnd.nextInt(220);}
            if(now>=nextB){lineB=pick(lineA);nextB=now+300+rnd.nextInt(260);}
            Paint pt=new Paint(Paint.ANTI_ALIAS_FLAG);pt.setTypeface(Typeface.MONOSPACE);
            cv.drawColor(0xFF03020A);
            float m=dp(22);RectF win=new RectF(m,dp(54),W-m,H-dp(54));
            Paint fill=new Paint(Paint.ANTI_ALIAS_FLAG);fill.setColor(0xFF07040F);
            cv.drawRoundRect(win,dp(26),dp(26),fill);
            Paint stroke=new Paint(Paint.ANTI_ALIAS_FLAG);stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(dp(1));stroke.setColor(alpha(VIOLET,0xAA));
            cv.drawRoundRect(win,dp(26),dp(26),stroke);
            float x=win.left+dp(22);float y=win.top+dp(40);
            pt.setTextSize(dp(13));
            pt.setColor(0xFF78F0D2);cv.drawText("+--------------------------------+",x,y,pt);y+=dp(24);
            pt.setColor(TEXT);cv.drawText("|  S L E E K   H U B   B B S     |",x,y,pt);y+=dp(24);
            pt.setColor(0xFF78F0D2);
            String carrier="|  CONNECT 14400 "+new String[]{".  ",".. ","...","   "}[(int)(el/280)%4]+" CARRIER OK  |";
            cv.drawText(carrier,x,y,pt);y+=dp(24);
            cv.drawText("+--------------------------------+",x,y,pt);y+=dp(18);
            // ghost (smaller): bob + blink, black fur / blonde spots
            int cols=44,rows=SPLASH_GHOST.length;
            float gw=W-2*m-dp(70);float cellW=gw/cols;float cellH=cellW*1.72f;
            float gx=(W-gw)/2;float gy=y+dp(8)+(float)Math.sin(el/260.0)*dp(5);
            boolean blink=(el%2400)>2180;
            pt.setTextSize(cellH*0.92f);
            for(int r=0;r<rows;r++){String line=SPLASH_GHOST[r];
                String cls=r<SPLASH_GHOST_CLS.length?SPLASH_GHOST_CLS[r]:"";
                for(int cix=0;cix<line.length();cix++){char ch=line.charAt(cix);
                    if(ch==' ')continue;
                    char k=cix<cls.length()?cls.charAt(cix):'K';
                    if(blink&&k=='P'&&r>=8&&r<=10)ch='-';
                    pt.setColor(k=='B'?0xFFE8C07A:k=='P'?0xFFFF8CCD:
                        k=='V'?alpha(VIOLET,0xDD):0xFF62587C);
                    cv.drawText(String.valueOf(ch),gx+cix*cellW,gy+(r+0.85f)*cellH,pt);}}
            float sy=gy+rows*cellH+dp(16);
            pt.setTextSize(dp(13));pt.setColor(0xFF7A6EAA);
            cv.drawText("~   ~   ~   ~   ~",W/2f-dp(62),sy,pt);
            // two fake bars, random real-loading text above each
            float by=Math.max(sy+dp(46),win.bottom-dp(150));
            drawBar(cv,pt,x,by,lineA,Math.min(1f,el/1250f),0xFFFF6BCE,el);
            drawBar(cv,pt,x,by+dp(64),lineB,Math.min(1f,el/1600f),VIOLET,el+400);
            pt.setTextSize(dp(11));pt.setColor(MUTED);
            cv.drawText("tap to skip",W/2f-dp(30),win.bottom-dp(18),pt);
            postInvalidateDelayed(50);}
        void drawBar(Canvas cv,Paint pt,float x,float y,String line,float prog,int col,long el){
            pt.setTextSize(dp(13));pt.setColor(0xFFE8C07A);
            cv.drawText("> "+line+((el/420)%2==0?"_":""),x,y,pt);
            int cells=26;int filled=Math.round(prog*cells);
            StringBuilder sb=new StringBuilder("[");
            for(int i=0;i<cells;i++)sb.append(i<filled?'=':(i==filled&&prog<1f?'>':'-'));
            sb.append("] ").append(Math.round(prog*100)).append('%');
            pt.setColor(col);cv.drawText(sb.toString(),x,y+dp(26),pt);}}
    void showSplashIfFresh(Bundle b){
        if(splashShownThisProcess||b!=null)return;
        splashShownThisProcess=true;
        if(!prefs.getBoolean("splash",true))return;
        try{SplashView sv=new SplashView(this);
            rootView.addView(sv,new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));
        }catch(Throwable ignored){}}

    @Override protected void onCreate(Bundle b){super.onCreate(b);
        prefs=getSharedPreferences("hub",MODE_PRIVATE);
        try{long vc=installedCode(getPackageName());
            if(prefs.getLong("lastVersionCode",0)!=vc){
                // New Hub build = previous self-update finished (or a
                // sideload replaced a wedged build). Any in-flight
                // marker belongs to the dead old process; clear it so
                // Update/Update All can never wedge as busy forever.
                // The saved queue itself is kept and resumes.
                prefs.edit().putLong("lastVersionCode",vc)
                    .remove("currentPkg").remove("currentSince")
                    .remove("pendingPkg").remove("currentSessionId").commit();
            }}catch(Throwable ignored){}
        int qi=(int)(Math.random()*QUOTES.length);
        if(qi==prefs.getInt("lastQuote",-1))qi=(qi+1)%QUOTES.length;
        prefs.edit().putInt("lastQuote",qi).apply();openQuote=QUOTES[qi];
        try{poppins=Typeface.createFromAsset(getAssets(),"fonts/poppins_regular.ttf");}catch(Exception ignored){}
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},7);
        applyTheme();
        loadCatalog();
        FrameLayout root=new FrameLayout(this);rootView=root;root.setBackgroundColor(BG);
        bgView=new AnimView(this,3);root.addView(bgView,new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));
        ScrollView sv=new ScrollView(this);scrollView=sv;sv.setFillViewport(true);
        content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20),dp(24),dp(20),dp(110));
        sv.addView(content);root.addView(sv);
        dock=new LinearLayout(this);dock.setOrientation(LinearLayout.HORIZONTAL);
        dock.setBackground(cardBg(cornerDp()+4));dock.setPadding(dp(6),dp(6),dp(6),dp(6));
        FrameLayout.LayoutParams dlp=new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT,Gravity.BOTTOM);
        dlp.setMargins(dp(16),0,dp(16),dp(16));root.addView(dock,dlp);
        setContentView(root);
        showSplashIfFresh(b);
        resultReceiver=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){
          try{
            String pkg=i.getStringExtra("pkg");
            // A result with no package must NEVER advance the queue: doing
            // so started the next install while this session was still
            // pending confirmation, and that install abandoned it
            // (INSTALL_FAILED_ABORTED: Session was abandoned).
            if(pkg==null||pkg.isEmpty())return;
            // Duplicate/stale results (pending-action + final, or a session
            // abandoned earlier) must not advance the queue twice: that
            // started overlapping installs and crashed Update All past 2 apps.
            if(currentPkg!=null&&!pkg.equals(currentPkg))return;
            if(!busy&&currentPkg==null)return;
            int status=i.getIntExtra("status",0);
            boolean pendingShown=i.getBooleanExtra("pendingShown",false);
            // Root fallback: system session failed (aborted / verification /
            // blocked — e.g. system installer disabled by a takeover, so the
            // confirm UI never appears). Retry the cached APK once via root
            // pm install, which needs no confirm UI at all. A user cancel
            // (dialog was shown, then ABORTED) is respected — no root retry.
            // When root-first is ON the session only ran because root was
            // already unavailable, so retrying root would just re-prompt.
            boolean userCancel=status==PackageInstaller.STATUS_FAILURE_ABORTED&&pendingShown;
            if(status!=PackageInstaller.STATUS_SUCCESS&&!userCancel&&!rootInstallOn()
                    &&prefs.getInt("rootFallback_"+pkg,0)<1){
                File cached=new File(getCacheDir(),pkg+".apk");
                if(cached.exists()&&cached.length()>0)for(App a:apps)if(a.pkg.equals(pkg)&&!a.wear){
                    prefs.edit().putInt("rootFallback_"+pkg,1)
                        .putString("currentPkg",pkg)
                        .putLong("currentSince",System.currentTimeMillis()).commit();
                    busy=true;currentPkg=pkg;
                    toast(a.name+" system install failed — retrying with root");
                    new Thread(()->{String[] err={null};
                        int r=rootInstall(a,cached,err);
                        if(r==0)finishInstall(a,true,null);
                        else if(r==2&&err[0]!=null&&err[0].contains("VERIFICATION")
                                &&installerPresent()){
                            try{installApk(a,cached);}
                            catch(Throwable e){finishInstall(a,false,err[0]);}}
                        else finishInstall(a,false,r==2?err[0]
                            :"system install failed and root is unavailable");
                    }).start();
                    return;}}
            busy=false;currentPkg=null;
            // System abandoned the session before any confirm dialog was
            // shown (not a user cancel): retry that one app once, with
            // user action explicitly required, instead of failing it.
            if(status==PackageInstaller.STATUS_FAILURE_ABORTED&&!pendingShown
                    &&prefs.getInt("abortRetry_"+pkg,0)<1){
                for(App a:apps)if(a.pkg.equals(pkg)&&!a.wear){
                    prefs.edit().putInt("abortRetry_"+pkg,1).commit();
                    toast(a.name+" session was abandoned — retrying");
                    queueHandler.postDelayed(()->installRetry(a),900);
                    return;}}
            if(status==PackageInstaller.STATUS_SUCCESS){
                prefs.edit().remove("abortRetry_"+pkg).commit();
                for(App a:apps)if(a.pkg.equals(pkg)&&a.code>0&&installedCode(pkg)<a.code)
                    toast(a.name+" reported installed but v"+a.version+" isn't there — tap Update again");
                logInstall("session success "+pkg+" installedCode="+installedCode(pkg));}
            else logInstall("session result "+pkg+" status="+status+" pendingShown="+pendingShown);
            prefs.edit().remove("currentPkg").remove("currentSince").commit();saveQueue();
            try{render();}catch(Throwable ignored){}
            if(!updateQueue.isEmpty())queueHandler.postDelayed(()->nextInQueue(),900);
            else if(prefs.getBoolean("autocheck",true))refresh(false);
          }catch(Throwable ignored){busy=false;currentPkg=null;}}};
        if(Build.VERSION.SDK_INT>=33)registerReceiver(resultReceiver,new IntentFilter("com.sleekhub.INSTALL_RESULT"),Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(resultReceiver,new IntentFilter("com.sleekhub.INSTALL_RESULT"));
        render();restoreQueue();
        if(prefs.getBoolean("autocheck",true))refresh(false);
        handleIntent(getIntent());
    }
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);handleIntent(i);}
    void handleIntent(Intent i){if(i==null)return;
        String pkg=i.getStringExtra("wearUpdate");
        if(pkg!=null){for(App a:apps)if(a.pkg.equals(pkg)&&!a.wear){toast("Watch: updating "+a.name);install(a,false);return;}
            toast("Watch update: app not in catalog");}
        if(i.getStringExtra("wearUpdateAll")!=null){toast("Watch: update all");updateAll();}
        String f=i.getStringExtra("installFile");
        if(f!=null)installFile(new File(f),i.getStringExtra("installName"));}
    void installFile(File apk,String name){
        if(!rootInstallOn()&&!installerPresent()){
            toast("Grant Hub root or install Sleek Installer, then try again");return;}
        if(busy){toast("Already working on an install");return;}
        busy=true;new Thread(()->{try{App a=new App(new JSONObject());
            PackageInfo pi=getPackageManager().getPackageArchiveInfo(apk.getAbsolutePath(),0);
            if(pi==null)throw new Exception("not a valid APK");
            a.pkg=pi.packageName;
            a.code=Build.VERSION.SDK_INT>=28?pi.getLongVersionCode():pi.versionCode;
            a.version=pi.versionName==null?"":pi.versionName;
            a.name=name==null?apk.getName():name;
            currentPkg=a.pkg;
            prefs.edit().putString("currentPkg",a.pkg)
                .putLong("currentSince",System.currentTimeMillis()).commit();
            logInstall("file install "+a.pkg+" code="+a.code);
            installApk(a,apk);
        }catch(Throwable e){runOnUiThread(()->{busy=false;currentPkg=null;
            prefs.edit().remove("currentPkg").remove("currentSince").commit();
            toast("Install failed: "+e.getMessage());});}}).start();}
    @Override protected void onDestroy(){stopAnim();try{if(resultReceiver!=null)unregisterReceiver(resultReceiver);}catch(Exception ignored){}super.onDestroy();}
    @Override protected void onPause(){stopAnim();super.onPause();}
    @Override protected void onResume(){super.onResume();if(content!=null)render();uploadCrashLog();showLastCrash();}
    int animDelayMs(){int[] d={240,140,80};return d[Math.max(0,Math.min(2,prefs.getInt("bannerSpeed",1)))];}
    void startAnim(){stopAnim();
        if(!prefs.getBoolean("bannerAnim",true))return; // settings preview animates even if banner hidden
        animRunning=true;
        animHandler.postDelayed(new Runnable(){public void run(){
            if(!animRunning)return;animFrame++;
            if(bannerView!=null&&bannerView.isShown())bannerView.invalidate();
            if(bgView!=null)bgView.invalidate();
            for(View av:new ArrayList<>(animViews))if(av.isShown())av.invalidate();
            animHandler.postDelayed(this,animDelayMs());}},animDelayMs());}
    void stopAnim(){animRunning=false;animHandler.removeCallbacksAndMessages(null);}
    void renderKeepScroll(){final int y=scrollView==null?0:scrollView.getScrollY();render();
        if(scrollView!=null)scrollView.post(()->scrollView.scrollTo(0,y));}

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

    void render(){try{renderInner();}catch(Throwable e){
        // Never crash-loop on render: leave a readable fallback + log.
        try{java.io.StringWriter sw=new java.io.StringWriter();
            e.printStackTrace(new java.io.PrintWriter(sw));
            FileOutputStream fos=new FileOutputStream(new File(getFilesDir(),"crash.log"),true);
            fos.write((new java.util.Date()+" render\n"+sw+"\n---\n").getBytes("UTF-8"));
            fos.flush();fos.getFD().sync();fos.close();}catch(Throwable ignored){}
        try{content.removeAllViews();
            content.addView(tv("Hub hit a display bug — reopen the app. Crash log saved.",16,TEXT));
            content.addView(tv(String.valueOf(e),13,MUTED));}catch(Throwable ignored){}}}
    void renderInner(){
        int preset=layoutPreset();
        BG=preset==2?0xFF030B1A:preset==1?0xFF04070D:0xFF050208;
        if(rootView!=null)rootView.setBackgroundColor(BG);
        content.setPadding(dp(compact()?14:20),dp(compact()?14:18),dp(compact()?14:20),dp(132));
        // Animated ASCII banner takeover: pause the animated background
        // behind it so the banner displays clean (nothing competing).
        if(bgView!=null)bgView.setVisibility(bannerTakeover()?View.GONE:View.VISIBLE);
        content.removeAllViews();dock.removeAllViews();bannerView=null;animViews.clear();
        // Navigation exactly per concept: Game Shelf floating dock,
        // Bento Library bottom text tabs (no dock), Catalog Radar tab bar.
        FrameLayout.LayoutParams dlp=(FrameLayout.LayoutParams)dock.getLayoutParams();
        if(preset==1){dock.setBackground(null);dock.setPadding(dp(24),dp(4),dp(24),dp(10));
            dlp.setMargins(0,0,0,0);}
        else if(preset==2){GradientDrawable gd=new GradientDrawable();
            gd.setColor(0xE60A1830);gd.setCornerRadius(dp(22));
            gd.setStroke(1,0xFF1E3A5F);dock.setBackground(gd);
            dock.setPadding(dp(6),dp(6),dp(6),dp(6));dlp.setMargins(dp(14),0,dp(14),dp(14));}
        else{GradientDrawable gd=new GradientDrawable();
            gd.setColor(0xF2140A24);gd.setCornerRadius(dp(28));
            gd.setStroke(1,0x33E8B7FF);dock.setBackground(gd);
            dock.setPadding(dp(6),dp(6),dp(6),dp(6));dlp.setMargins(dp(14),0,dp(14),dp(14));}
        dock.setLayoutParams(dlp);
        if(preset==0){
            dock.addView(navItem("\u2302","Home","Home"),navLp());
            dock.addView(navItem("\u27F3","Updates","Updates"),navLp());
            dock.addView(navItem("\u25A4","Library","Library"),navLp());
            dock.addView(navItem("\u25F7","Wear OS","Wear"),navLp());
            dock.addView(navItem("\u25CB","Profile","Profile"),navLp());
        }else if(preset==1){
            dock.addView(navItem(null,"Home","Home"),navLp());
            dock.addView(navItem(null,"Updates","Updates"),navLp());
            dock.addView(navItem(null,"Library","Library"),navLp());
            dock.addView(navItem(null,"Wear OS","Wear"),navLp());
        }else{
            dock.addView(navItem("\u25A6","Catalog","Home"),navLp());
            dock.addView(navItem("◎","Radar","Radar"),navLp());
            dock.addView(navItem("\u25A4","Library","Library"),navLp());
            dock.addView(navItem("\u25F7","Wear OS","Wear"),navLp());
            dock.addView(navItem("\u25CB","Profile","Profile"),navLp());
        }
        checkWearConn();
        if(tab.equals("Home"))renderHome();
        else if(tab.equals("Apps"))renderApps();
        else if(tab.equals("Wear"))renderWear();
        else if(tab.equals("Bugs"))renderBugs();
        else renderSettings();
        startAnim();
    }
    LinearLayout.LayoutParams navLp(){return new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1);}
    void goNav(String sel){
        navSel=sel;
        if(sel.equals("Home")){tab="Home";updatesOnly=false;}
        else if(sel.equals("Updates")){tab="Apps";updatesOnly=true;}
        else if(sel.equals("Library")){tab="Apps";updatesOnly=false;}
        else if(sel.equals("Radar")){tab="Home";refresh(true);}
        else if(sel.equals("Wear")){tab="Wear";}
        else if(sel.equals("Profile")){tab="Settings";}
        render();}
    View navItem(String icon,String label,String sel){
        int preset=layoutPreset();boolean selected=sel.equals(navSel)||(sel.equals("Wear")&&tab.equals("Wear"))
            ||(sel.equals("Home")&&tab.equals("Home")&&!navSel.equals("Radar"));
        LinearLayout item=new LinearLayout(this);item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);item.setPadding(dp(4),dp(7),dp(4),dp(7));
        item.setClickable(true);item.setFocusable(true);
        if(preset==0&&selected){GradientDrawable gd=new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xFF6D28D9,0xFF9333EA});
            gd.setCornerRadius(dp(22));item.setBackground(gd);}
        if(preset==2&&selected){GradientDrawable gd=new GradientDrawable();
            gd.setColor(0xFF12315E);gd.setCornerRadius(dp(16));
            gd.setStroke(dp(1),0xFF2563EB);item.setBackground(gd);}
        if(icon!=null){
            FrameLayout f=new FrameLayout(this);
            TextView ic=tv(icon,19,selected?0xFFFFFFFF:0xFFB8ADD1);
            ic.setGravity(Gravity.CENTER);f.addView(ic);
            if(sel.equals("Updates")&&updateCount()>0){
                TextView badge=tv(""+updateCount(),10,0xFFFFFFFF);badge.setGravity(Gravity.CENTER);
                GradientDrawable bd=new GradientDrawable();bd.setShape(GradientDrawable.OVAL);
                bd.setColor(0xFFEC4899);badge.setBackground(bd);
                badge.setPadding(dp(5),0,dp(5),0);
                FrameLayout.LayoutParams bl=new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,dp(16),Gravity.TOP|Gravity.RIGHT);
                bl.setMargins(0,0,dp(14),0);f.addView(badge,bl);}
            item.addView(f);}
        TextView lb=tv(label+(preset==1&&sel.equals("Updates")&&updateCount()>0?" "+updateCount():""),
            preset==1?15:11,selected?0xFFFFFFFF:0xFF9A8FB8);
        lb.setGravity(Gravity.CENTER);item.addView(lb);
        if(preset==1){View under=new View(this);
            under.setBackgroundColor(selected?0xFF22D3EE:0x00000000);
            LinearLayout.LayoutParams ul=new LinearLayout.LayoutParams(dp(34),dp(2));
            ul.setMargins(0,dp(5),0,0);ul.gravity=Gravity.CENTER_HORIZONTAL;
            item.addView(under,ul);}
        item.setOnClickListener(v->goNav(sel));
        return item;}
    boolean bannerTakeover(){return prefs.getBoolean("bannerOn",true)&&prefs.getBoolean("bannerAll",false);}
    // Banner replaces whatever header/hero was in its place.
    void homeBannerHeader(int up){
        bannerView=new BannerView(this);
        LinearLayout.LayoutParams blp=new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.setMargins(0,0,0,dp(12));content.addView(bannerView,blp);
        Button all=btn(busy?"Updating\u2026":up>0?"Update All ("+up+")":"Check for updates",true);
        all.setOnClickListener(v->{if(up>0)updateAll();else refresh(true);});
        LinearLayout.LayoutParams alp=new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.setMargins(0,0,0,dp(6));all.setLayoutParams(alp);content.addView(all);}
    void header(String title,String sub){
        boolean showBanner=bannerTakeover()&&!tab.equals("Home");
        if(showBanner){
            bannerView=new BannerView(this);
            LinearLayout.LayoutParams blp=new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.setMargins(0,0,0,dp(16));content.addView(bannerView,blp);
            return;} // banner is the header — no white title/subtitle under it
        if(title.isEmpty())return;
        content.addView(tv(title,28,TEXT));
        TextView s=tv(sub,14,MUTED);s.setPadding(0,dp(2),0,dp(16));content.addView(s);}
    LinearLayout card(){LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(cardBg(cornerDp()));
        c.setPadding(dp(compact()?14:18),dp(compact()?11:16),dp(compact()?14:18),dp(compact()?11:16));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0,0,0,dp(compact()?8:12));c.setLayoutParams(lp);content.addView(c);return c;}

    void renderHome(){ if(layoutPreset()==1)renderBento(); else if(layoutPreset()==2)renderRadar(); else renderGameShelf(); }

    // ---- Installed + icon detection / removal ----
    // Honest Android limits: Hub can see installed state, launcher (drawer)
    // entry + whether it's disabled, and pinned shortcuts Hub itself created.
    // It CANNOT enumerate/remove icons another launcher placed on the home
    // screen (only the default launcher can), and hiding a drawer icon
    // without root isn't possible (disabling the whole app kills it).
    // Root route: pm disable/enable the launcher component (reversible).
    ComponentName launcherComponent(String pkg){
        try{Intent i=new Intent(Intent.ACTION_MAIN);i.addCategory(Intent.CATEGORY_LAUNCHER);i.setPackage(pkg);
            List<ResolveInfo> r=getPackageManager().queryIntentActivities(i,PackageManager.MATCH_DISABLED_COMPONENTS);
            if(r!=null&&!r.isEmpty())return new ComponentName(pkg,r.get(0).activityInfo.name);
        }catch(Exception ignored){}
        return null;}
    boolean drawerIconShown(String pkg){ComponentName cn=launcherComponent(pkg);if(cn==null)return false;
        try{int st=getPackageManager().getComponentEnabledSetting(cn);
            if(st==PackageManager.COMPONENT_ENABLED_STATE_DISABLED
              ||st==PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER
              ||st==PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED)return false;
            return getPackageManager().getActivityInfo(cn,0).enabled;
        }catch(Exception e){return false;}}
    boolean hubPinnedShortcut(String pkg){
        try{ShortcutManager sm=getSystemService(ShortcutManager.class);if(sm==null)return false;
            for(ShortcutInfo si:sm.getPinnedShortcuts())if(si.getId().equals("pin_"+pkg))return true;
        }catch(Exception ignored){}
        return false;}
    String defaultLauncherPkg(){
        try{Intent i=new Intent(Intent.ACTION_MAIN);i.addCategory(Intent.CATEGORY_HOME);
            ResolveInfo r=getPackageManager().resolveActivity(i,PackageManager.MATCH_DEFAULT_ONLY);
            return r==null||r.activityInfo==null?"":r.activityInfo.packageName;
        }catch(Exception e){return "";}}
    String iconState(App a){
        if(a.wear)return "on watch";
        if(installedCode(a.pkg)<0)return "not installed";
        if(launcherComponent(a.pkg)==null)return "no drawer icon (no launcher entry)";
        String d=drawerIconShown(a.pkg)?"drawer icon shown":"drawer icon hidden";
        if(hubPinnedShortcut(a.pkg))d+=" · Hub home shortcut";
        return d;}
    void rootPmComponent(App a,boolean hide){
        ComponentName cn=launcherComponent(a.pkg);
        if(cn==null){toast(a.name+" has no launcher entry to "+(hide?"hide":"show"));return;}
        if(hide&&a.pkg.equals(getPackageName())){toast("Not hiding Hub itself — you'd lose your way back in");return;}
        new AlertDialog.Builder(this)
            .setTitle((hide?"Hide ":"Show ")+a.name+(hide?" from drawer?":" in drawer?"))
            .setMessage(hide?"Uses root to disable only its launcher icon (pm disable). The app keeps working and updates normally; open it from Hub. Reversible anytime with Show. Home-screen icons your launcher placed may stay as dead shortcuts — long-press those to remove."
                             :"Uses root to re-enable its launcher icon (pm enable).")
            .setNegativeButton("Cancel",null)
            .setPositiveButton(hide?"Hide icon":"Show icon",(d,w)->{
                toast("Asking root…");
                new Thread(()->{
                    String out="";boolean ok=false;
                    try{java.lang.Process pr=Runtime.getRuntime().exec(new String[]{"su","-c",
                            "pm "+(hide?"disable":"enable")+" "+cn.flattenToString()});
                        BufferedReader br=new BufferedReader(new InputStreamReader(pr.getInputStream()));
                        String line;StringBuilder sb=new StringBuilder();
                        while((line=br.readLine())!=null)sb.append(line).append(' ');
                        ok=pr.waitFor()==0;out=sb.toString().trim();
                    }catch(Exception e){out=e.getMessage()==null?"root unavailable":e.getMessage();}
                    final boolean fok=ok;final String fout=out;
                    runOnUiThread(()->{
                        boolean now=drawerIconShown(a.pkg);
                        if(fok&&(hide?!now:now)){toast(a.name+(hide?" hidden from drawer":" back in drawer"));
                            notify("Sleek Hub",a.name+(hide?" drawer icon hidden":" drawer icon shown"));}
                        else toast("Couldn't "+(hide?"hide":"show")+" — root denied or failed"+(fout.isEmpty()?"":": "+fout));
                        render();});
                }).start();})
            .show();}
    void removeHubShortcut(App a){
        try{ShortcutManager sm=getSystemService(ShortcutManager.class);
            if(sm==null||!hubPinnedShortcut(a.pkg)){toast("No Hub home shortcut for "+a.name);return;}
            sm.disableShortcuts(Collections.singletonList("pin_"+a.pkg),"Removed in Sleek Hub");
            toast("Hub shortcut disabled — if a greyed icon stays, long-press it to remove");
            notify("Sleek Hub",a.name+" home shortcut disabled");
        }catch(Exception e){toast("Couldn't remove shortcut: "+e.getMessage());}
        render();}
    void openAppInfo(App a){try{startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:"+a.pkg)));}catch(Exception e){toast("Couldn't open app info");}}
    void renderIconsCard(){
        LinearLayout c=card();c.addView(tv("Installed + icons",16,TEXT));
        int inst=0,shown=0,hidden=0,pinned=0;
        for(App a:apps){if(a.wear||installedCode(a.pkg)<0)continue;inst++;
            if(launcherComponent(a.pkg)!=null){if(drawerIconShown(a.pkg))shown++;else hidden++;}
            if(hubPinnedShortcut(a.pkg))pinned++;}
        TextView t=tv(inst+" Sleek app(s) installed · "+shown+" drawer icon(s) shown · "+hidden+" hidden · "
            +pinned+" Hub home shortcut(s)\nDefault launcher: "+defaultLauncherPkg()
            +"\nTap an app → Icons to hide/show its drawer icon (root) or remove a Hub shortcut. "
            +"Android won't let Hub see or remove home icons your launcher placed — long-press those, or hide the drawer icon and they go dead.",13,MUTED);
        t.setPadding(0,dp(6),0,0);c.addView(t);}

    void renderApps(){
        header(updatesOnly?"Updates":"Library",
            updatesOnly?"New versions ready to install":"Every Sleek app in the catalog");
        LinearLayout listBox=new LinearLayout(this);listBox.setOrientation(LinearLayout.VERTICAL);
        content.addView(searchPill(()->fillLibrary(listBox)));
        if(updatesOnly){Button all=btn(busy?"Updating\u2026":"Update All ("+updateCount()+")",true);
            all.setOnClickListener(v->updateAll());
            LinearLayout.LayoutParams alp=new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
            alp.setMargins(0,0,0,dp(12));all.setLayoutParams(alp);content.addView(all);}
        content.addView(categoryChips(()->fillLibrary(listBox)));
        content.addView(listBox);
        fillLibrary(listBox);
        if(!updatesOnly){renderIconsCard();renderUpdateSection();}
    }
    void fillLibrary(LinearLayout box){
        box.removeAllViews();
        java.util.List<App> list=filteredApps();
        if(list.isEmpty()){TextView e=tv(updatesOnly
            ?"No updates ready \u2014 everything installed is up to date. Tap Radar / Refresh to check again."
            :"Nothing matches \u2014 try a different search or category.",14,MUTED);
            e.setPadding(0,dp(14),0,dp(14));box.addView(e);return;}
        for(App a:list)box.addView(presetRow(a,layoutPreset()==0?3:layoutPreset()));
    }
    void appRow(App a){
        LinearLayout c=card();c.setOrientation(LinearLayout.HORIZONTAL);c.setGravity(Gravity.CENTER_VERTICAL);
        c.addView(appIcon(a,44,14));
        LinearLayout mid=new LinearLayout(this);mid.setOrientation(LinearLayout.VERTICAL);
        mid.setPadding(dp(12),0,dp(8),0);
        mid.addView(tv(a.name,17,TEXT));
        long inst=a.wear?-2:installedCode(a.pkg);
        String state=a.wear?(wearSent(a)?"Wear OS companion · v"+a.version+" · sent to connected watch":"Wear OS companion · latest v"+a.version+" · sends to watch"):inst<0?"Not installed · v"+a.version:hasUpdate(a)?
            "v"+installedVersion(a.pkg)+" → v"+a.version+" available":"v"+installedVersion(a.pkg)+" · up to date";
        mid.addView(tv(state+(inst>=0?" · "+iconState(a):""),13,hasUpdate(a)?PINK:MUTED));
        c.addView(mid,new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1));
        String label=a.wear?(wearSent(a)?"Sent":"Send"):inst<0?"Get":hasUpdate(a)?"Update":"Open";
        Button b=btn(label,!label.equals("Open")&&!label.equals("Sent"));
        if(label.equals("Sent"))greyOut(b);
        else b.setOnClickListener(v->{if(a.wear)sendWearUpdate(a);else if(label.equals("Open"))openApp(a);else showSheet(a);});
        c.addView(b);
        c.setOnClickListener(v->showSheet(a));
    }

    void showSheet(App a){
        Dialog d=new Dialog(this);d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(cardBg(cornerDp()+4));c.setPadding(dp(22),dp(20),dp(22),dp(20));
        LinearLayout sheetHead=new LinearLayout(this);sheetHead.setOrientation(LinearLayout.HORIZONTAL);
        sheetHead.setGravity(Gravity.CENTER_VERTICAL);
        sheetHead.addView(appIcon(a,48,14));
        TextView sheetName=tv(a.name,22,TEXT);sheetName.setPadding(dp(12),0,0,0);
        sheetHead.addView(sheetName);c.addView(sheetHead);
        long inst=installedCode(a.pkg);
        TextView meta=tv((a.wear?"Wear OS companion":inst<0?"Not installed":"Installed v"+installedVersion(a.pkg))+" · Latest v"+a.version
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
        if(!a.extras.isEmpty()){
            TextView eh=tv("Extra downloads",15,TEXT);eh.setPadding(0,dp(2),0,dp(6));c.addView(eh);
            for(Extra e:a.extras){
                Button eb=btn(e.label.isEmpty()?"Download extra":e.label,false);
                eb.setOnClickListener(v->{d.dismiss();downloadExtra(a,e);});
                c.addView(eb);
                if(!e.note.isEmpty()){TextView en=tv(e.note,12,MUTED);
                    en.setPadding(0,dp(4),0,dp(10));c.addView(en);}
            }
        }
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
        String label=a.wear?(wearSent(a)?"Sent \u2713":"Send to watch"):inst<0?"Get":hasUpdate(a)?"Update":"Reinstall";
        Button main=btn(label,!label.startsWith("Sent"));
        if(label.startsWith("Sent"))greyOut(main);
        else main.setOnClickListener(v->{d.dismiss();if(a.wear)sendWearUpdate(a);else install(a,iconBox.isChecked());});
        row.addView(main,new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1));
        if(inst>=0){Button open=btn("Open",false);open.setOnClickListener(v->{d.dismiss();openApp(a);});
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1);
            lp.setMargins(dp(8),0,0,0);row.addView(open,lp);}
        c.addView(row);

        if(inst>=0&&!a.wear){
            TextView ih=tv("Icons — "+iconState(a),15,TEXT);ih.setPadding(0,dp(4),0,dp(6));c.addView(ih);
            LinearLayout irow=new LinearLayout(this);irow.setOrientation(LinearLayout.HORIZONTAL);
            boolean shownIcon=drawerIconShown(a.pkg);
            Button hideBtn=btn(shownIcon?"Hide drawer icon":"Show drawer icon",false);
            hideBtn.setOnClickListener(v->{d.dismiss();rootPmComponent(a,shownIcon);});
            irow.addView(hideBtn,new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1));
            if(hubPinnedShortcut(a.pkg)){Button rm=btn("Remove Hub shortcut",false);
                rm.setOnClickListener(v->{d.dismiss();removeHubShortcut(a);});
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1);
                lp.setMargins(dp(8),0,0,0);irow.addView(rm,lp);}
            c.addView(irow);
            TextView inote=tv("Hide/show uses root (reversible, app keeps working). Home icons your launcher placed can't be removed by Hub — long-press them. No root? App info can disable the whole app (that stops it working).",12,MUTED);
            inote.setPadding(0,dp(8),0,dp(2));c.addView(inote);
            Button info=btn("App info",false);info.setOnClickListener(v->{d.dismiss();openAppInfo(a);});
            c.addView(info);
        }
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

    void updateAll(){try{
        if(busy){toast("Already working on an install");return;}
        updateQueue.clear();App self=null;
        for(App a:new java.util.ArrayList<>(apps))try{if(hasUpdate(a)){if(a.pkg.equals(getPackageName()))self=a;else updateQueue.add(a);}}catch(Throwable ignored){}
        if(self!=null)updateQueue.add(self); // self-update last: it restarts Hub
        saveQueue();
        if(updateQueue.isEmpty()){toast("Nothing to update");return;}
        toast(updateQueue.size()+" update(s) queued");nextInQueue();
        }catch(Throwable e){busy=false;updateQueue.clear();toast("Update all failed: "+e.getMessage());}}
    void saveQueue(){try{StringBuilder sb=new StringBuilder();for(App a:updateQueue){if(sb.length()>0)sb.append(',');sb.append(a.pkg);}
        // commit(), not apply(): a self-update kills this process, and an
        // async apply() that never flushed loses the queue with it.
        prefs.edit().putString("updateQueuePkgs",sb.toString()).commit();}catch(Throwable ignored){}}
    void restoreQueue(){try{if(busy||!updateQueue.isEmpty())return;
        String cur=prefs.getString("currentPkg","");
        if(cur!=null&&!cur.isEmpty()){
            long since=prefs.getLong("currentSince",0);
            boolean stale=since>0&&System.currentTimeMillis()-since>15*60*1000;
            // Own package = the self-update already replaced us (or died):
            // its result broadcast went to the dead process and will never
            // arrive here. Waiting on it wedged busy=true forever — every
            // later Update tap dead-ended. Clear it and resume the queue.
            if(cur.equals(getPackageName())||stale){
                prefs.edit().remove("currentPkg").remove("currentSince").commit();
            }else{currentPkg=cur;busy=true;return;} // install still in flight; its result advances us
        }
        String q=prefs.getString("updateQueuePkgs","");if(q==null||q.isEmpty())return;
        for(String pkg:q.split(","))for(App a:apps)if(a.pkg.equals(pkg)&&!a.wear&&hasUpdate(a))updateQueue.add(a);
        if(!updateQueue.isEmpty()){toast(updateQueue.size()+" update(s) resumed");queueHandler.postDelayed(()->nextInQueue(),900);}}catch(Throwable ignored){}}
    void nextInQueue(){if(advancing)return;
        if(busy){queueHandler.postDelayed(()->nextInQueue(),1500);return;}
        advancing=true;
        try{App a=updateQueue.poll();saveQueue();if(a!=null)install(a,false);}
        catch(Throwable e){busy=false;currentPkg=null;try{toast("Update failed: "+e.getMessage());}catch(Throwable ignored){}
            if(!updateQueue.isEmpty())queueHandler.postDelayed(()->nextInQueue(),900);}
        finally{advancing=false;}}

    void install(App a,boolean addIcon){
        try{prefs.edit().remove("abortRetry_"+a.pkg).remove("rootFallback_"+a.pkg).commit();}catch(Throwable ignored){}
        installInner(a,addIcon);}
    void installRetry(App a){installInner(a,false);}
    void installInner(App a,boolean addIcon){
        if(busy){toast("Already working on an install");return;}
        if(a.apkUrl==null||a.apkUrl.isEmpty()){
            toast("No download in catalog yet for "+a.name+" — set a manifest URL in Settings and Refresh");
            currentPkg=null;if(!updateQueue.isEmpty())queueHandler.postDelayed(()->nextInQueue(),400);return;}
        if(!rootInstallOn()&&!installerPresent()){
            toast("Grant Hub root or install Sleek Installer, then try again");
            updateQueue.clear();saveQueue();currentPkg=null;return;}
        busy=true;currentPkg=a.pkg;
        // commit() before anything can kill us (self-update replaces Hub).
        prefs.edit().putString("currentPkg",a.pkg)
            .putLong("currentSince",System.currentTimeMillis()).commit();
        try{toast(a.pkg.equals(getPackageName())
            ?"Updating Hub — it will restart itself to finish"
            :"Downloading "+a.name+"…");}catch(Throwable ignored){}
        new Thread(()->{
            try{
                File out=new File(getCacheDir(),a.pkg+".apk");
                download(a.apkUrl,out);
                if(a.sha256!=null&&!a.sha256.isEmpty()){
                    String got=sha256(out);
                    if(!got.equalsIgnoreCase(a.sha256.trim()))
                        throw new Exception("Hash mismatch — download blocked");
                }
                verifyApk(a,out);
                prefs.edit().putBoolean("pin_"+a.pkg,addIcon).apply();
                // Write/commit the session on this background thread, never
                // the UI thread (APK copy+fsync there froze/crashed Hub).
                try{installApk(a,out);}
                catch(Throwable e){runOnUiThread(()->{busy=false;currentPkg=null;
                    prefs.edit().remove("currentPkg").remove("currentSince").commit();
                    try{toast("Install failed: "+e.getMessage());}catch(Throwable ignored){}
                    notify(a.name+" install failed",e.getMessage());
                    if(!updateQueue.isEmpty())queueHandler.postDelayed(()->nextInQueue(),900);});}
            // Throwable, not Exception: an Error escaping this thread kills
            // the whole process — that reads as "Hub crashed on update".
            }catch(Throwable e){runOnUiThread(()->{busy=false;currentPkg=null;
                prefs.edit().remove("currentPkg").remove("currentSince").commit();
                try{toast(a.name+" failed: "+e.getMessage());}catch(Throwable ignored){}
                notify(a.name+" failed",e.getMessage());
                if(!updateQueue.isEmpty())queueHandler.postDelayed(()->nextInQueue(),900);});}
        }).start();
    }
    void download(String url,File out)throws Exception{
        // Download to .part and rename only on a complete, length-checked
        // transfer: a dropped connection used to clobber the last good
        // cached APK, so the root-fallback retry installed a truncated file.
        File part=new File(out.getParentFile(),out.getName()+".part");
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
        c.setConnectTimeout(15000);c.setReadTimeout(60000);
        c.setInstanceFollowRedirects(true);
        c.setRequestProperty("User-Agent","SleekHub");
        if(c.getResponseCode()/100!=2)throw new Exception("HTTP "+c.getResponseCode());
        long want=c.getContentLengthLong();long got=0;
        try(InputStream in=c.getInputStream();FileOutputStream fos=new FileOutputStream(part)){
            byte[] buf=new byte[16384];int n;
            while((n=in.read(buf))>0){fos.write(buf,0,n);got+=n;}
            fos.flush();fos.getFD().sync();
        }
        if(got==0||(want>0&&got!=want)){part.delete();
            throw new Exception("download incomplete ("+got+"/"+want+" bytes) — retry");}
        if(out.exists())out.delete();
        if(!part.renameTo(out))throw new Exception("couldn't save download");
        logInstall("downloaded "+out.getName()+" "+got+" bytes");}
    // Pre-flight: the APK must really be the catalog app at >= catalog
    // version, and (when already installed) signed by the same key —
    // otherwise both install paths fail opaquely after a long wait.
    void verifyApk(App a,File apk)throws Exception{
        PackageInfo pi=getPackageManager().getPackageArchiveInfo(apk.getAbsolutePath(),
            Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES);
        if(pi==null)throw new Exception("downloaded file is not a valid APK");
        if(a.pkg!=null&&!a.pkg.isEmpty()&&!a.pkg.equals(pi.packageName))
            throw new Exception("APK is "+pi.packageName+", catalog says "+a.pkg+" — blocked");
        long code=Build.VERSION.SDK_INT>=28?pi.getLongVersionCode():pi.versionCode;
        if(a.code>0&&code<a.code)
            throw new Exception("APK version "+code+" is older than catalog "+a.code+" — blocked");
        if(installedCode(pi.packageName)>=0){
            try{PackageInfo cur=getPackageManager().getPackageInfo(pi.packageName,
                    Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES);
                java.util.Set<String> oldS=signerHashes(cur),newS=signerHashes(pi);
                if(!oldS.isEmpty()&&!newS.isEmpty()&&java.util.Collections.disjoint(oldS,newS))
                    throw new Exception("signature mismatch vs installed app — uninstall it first, then Get");
            }catch(PackageManager.NameNotFoundException ignored){}}
        logInstall("verified "+pi.packageName+" code="+code);}
    java.util.Set<String> signerHashes(PackageInfo pi){
        java.util.Set<String> out=new java.util.HashSet<>();
        try{android.content.pm.Signature[] sigs=null;
            if(Build.VERSION.SDK_INT>=28&&pi.signingInfo!=null)
                sigs=pi.signingInfo.hasMultipleSigners()
                    ?pi.signingInfo.getApkContentsSigners():pi.signingInfo.getSigningCertificateHistory();
            else sigs=pi.signatures;
            if(sigs!=null)for(android.content.pm.Signature sg:sigs){
                MessageDigest md=MessageDigest.getInstance("SHA-256");
                StringBuilder sb=new StringBuilder();
                for(byte b:md.digest(sg.toByteArray()))sb.append(String.format("%02x",b));
                out.add(sb.toString());}
        }catch(Throwable ignored){}
        return out;}
    void logInstall(String m){try{
        File f=new File(getFilesDir(),"install.log");
        if(f.exists()&&f.length()>256*1024)f.delete();
        FileOutputStream fos=new FileOutputStream(f,true);
        fos.write((new java.util.Date()+" "+m+"\n").getBytes("UTF-8"));
        fos.flush();fos.getFD().sync();fos.close();
    }catch(Throwable ignored){}}
    static String sha256(File f)throws Exception{MessageDigest md=MessageDigest.getInstance("SHA-256");
        InputStream in=new FileInputStream(f);byte[] buf=new byte[16384];int n;
        while((n=in.read(buf))>0)md.update(buf,0,n);in.close();
        StringBuilder sb=new StringBuilder();for(byte b:md.digest())sb.append(String.format("%02x",b));return sb.toString();}

    // ---- Root install (primary) + system session (fallback) ----
    // Session installs depend on the system package-installer confirm UI.
    // If that UI is disabled/broken (installer takeover, Play Protect
    // verification block, aborted sessions) EVERY update fails, Hub's own
    // included — v0.3.12-v0.3.14 all hit some form of this. Root
    // `pm install` needs no confirm UI and no silent-update permission
    // (that permission is what Play Protect flagged in v0.3.13 — it stays
    // removed). Root-first is ON by default (Settings -> Updates); if root
    // is missing/denied Hub falls back to the normal system session, and
    // if root-first is OFF a failed session still retries once via root.
    boolean rootInstallOn(){return prefs.getBoolean("rootInstall",true);}
    static String shQuote(String s){return "'"+s.replace("'","'\\''")+"'";}
    // Returns 0 = installed, 1 = root unavailable (caller falls back to
    // session), 2 = pm hard failure (err[0] set; session would fail too).
    int rootInstall(App a,File apk,String[] err){
        // v0.5.4 verification fix, round 2. v0.5.2 added
        // --skip-verification + a verifier-paused retry, but updates
        // STILL died with INSTALL_FAILED_VERIFICATION_FAILURE on-device
        // (Jan 2, 2027). Two things in the old command made Hub look
        // like a flagged app installer instead of a shell install:
        //   1. `-i com.sleekhub.app` named Hub itself as installer of
        //      record — Play Protect has Hub flagged as a downloader,
        //      so installs *by Hub* get verification-blocked even with
        //      --skip-verification. Dropped: installer is now the root
        //      shell, same as adb / Sleek Installer's working route.
        //   2. stdin-streamed `pm install -S` — switched to staging the
        //      verified APK in /data/local/tmp and `pm install <path>`,
        //      exactly the route Sleek Installer uses successfully.
        // Ladder (only a verification failure advances it):
        //   1. --skip-verification
        //   2. verifier settings paused for this install + skip flag
        //   3. verifier paused, no skip flag (in case the flag itself
        //      is what a ROM build chokes on)
        // Hub already SHA-256/package/version/signer-verified the
        // download and the user tapped Update. If all three are still
        // verification-blocked, installApk hands the APK to Sleek
        // Installer instead of dead-ending.
        int r=rootAttempt(a,apk,err,false,true);
        if(r==2&&err[0]!=null&&err[0].contains("VERIFICATION")){
            logInstall("root verification-blocked "+a.pkg+" — retrying verifier paused");
            runOnUiThread(()->toast(a.name+" verification blocked — retrying…"));
            r=rootAttempt(a,apk,err,true,true);
        }
        if(r==2&&err[0]!=null&&err[0].contains("VERIFICATION")){
            logInstall("root still verification-blocked "+a.pkg+" — retrying verifier paused, no skip flag");
            r=rootAttempt(a,apk,err,true,false);
        }
        return r;
    }
    int rootAttempt(App a,File apk,String[] err,boolean verifierOff,boolean skipVerification){
        // Stage the verified APK to /data/local/tmp (root cp out of
        // Hub's private cache) and pm install the file path. Also
        // re-enable the system installer: a takeover that disabled it
        // breaks session confirm dialogs.
        String stage="/data/local/tmp/sleekhub-"+a.pkg.replaceAll("[^A-Za-z0-9._-]","_")+".apk";
        String cmd="pm enable com.google.android.packageinstaller >/dev/null 2>&1;"
            +"pm enable com.android.packageinstaller >/dev/null 2>&1;";
        if(verifierOff)cmd+="OLD1=$(settings get global package_verifier_enable);"
            +"OLD2=$(settings get global verifier_verify_adb_installs);"
            +"restore_verifier(){ "
            +"if [ \"$OLD1\" = null ] || [ -z \"$OLD1\" ]; then settings delete global package_verifier_enable >/dev/null 2>&1; "
            +"else settings put global package_verifier_enable \"$OLD1\" >/dev/null 2>&1; fi; "
            +"if [ \"$OLD2\" = null ] || [ -z \"$OLD2\" ]; then settings delete global verifier_verify_adb_installs >/dev/null 2>&1; "
            +"else settings put global verifier_verify_adb_installs \"$OLD2\" >/dev/null 2>&1; fi; };"
            +"trap restore_verifier EXIT;"
            +"settings put global package_verifier_enable 0;"
            +"settings put global verifier_verify_adb_installs 0;";
        cmd+="cp "+shQuote(apk.getAbsolutePath())+" "+shQuote(stage)
            +" && chmod 644 "+shQuote(stage)
            +" && pm install -r -d"+(skipVerification?" --skip-verification":"")
            +" --user 0 "+shQuote(stage)+"; RC=$?; rm -f "+shQuote(stage)+"; exit $RC";
        try{
            runOnUiThread(()->toast("Installing "+a.name+" via root…"));
            logInstall("root install "+a.pkg+" "+apk.length()+" bytes verifierOff="+verifierOff
                +" skipVerification="+skipVerification);
            java.lang.Process pr=new ProcessBuilder("su","-c",cmd)
                .redirectErrorStream(true).start();
            StringBuilder sb=new StringBuilder();
            Thread reader=new Thread(()->{try{
                BufferedReader br=new BufferedReader(new InputStreamReader(pr.getInputStream()));
                String line;while((line=br.readLine())!=null)sb.append(line).append('\n');
            }catch(Throwable ignored){}});
            reader.start();
            // Long timeout: first run waits on the Magisk grant prompt.
            boolean done=pr.waitFor(180,java.util.concurrent.TimeUnit.SECONDS);
            if(!done){try{pr.destroyForcibly();}catch(Throwable ignored){}
                err[0]="root install timed out";logInstall("root timeout "+a.pkg);return 1;}
            reader.join(2000);
            String out=sb.toString().trim();
            logInstall("root result "+a.pkg+": "+out);
            if(out.contains("Success"))return 0;
            int fi=out.indexOf("Failure [");
            if(fi>=0){
                String code=out.substring(fi+9);
                int end=code.indexOf(']');
                if(end>0)code=code.substring(0,end);
                if(code.contains("UPDATE_INCOMPATIBLE")||code.contains("VERSION_DOWNGRADE")
                        ||code.contains("INSUFFICIENT_STORAGE")||code.contains("INVALID_APK")
                        ||code.contains("VERIFICATION")||code.contains("DUPLICATE_PACKAGE")
                        ||code.contains("CONFLICTING_PROVIDER")){
                    err[0]=code;return 2;}
                err[0]=code;return 1;
            }
            err[0]=out.isEmpty()?"root unavailable":out;
            return 1;
        }catch(Throwable e){
            err[0]=e.getMessage()==null?"root unavailable":e.getMessage();
            return 1;
        }
    }
    // Synchronous install completion (root path): mirror what the session
    // result receiver does — clear busy/markers, toast/notify, optional
    // home icon, advance the queue. For Hub self-update the process may be
    // replaced before this runs; ReplacedReceiver + restoreQueue cover it.
    void finishInstall(App a,boolean ok,String msg){
        // Never claim success blind: the installed version must actually
        // be there at >= the expected code (self-update may kill us first;
        // ReplacedReceiver covers that case).
        if(ok&&a.pkg!=null&&!a.pkg.isEmpty()&&a.code>0
                &&!a.pkg.equals(getPackageName())){
            long inst=installedCode(a.pkg);
            if(inst<a.code){ok=false;
                msg="installer said success but v"+a.version+" isn't installed (found code "+inst+")";}}
        logInstall("finish "+a.pkg+" ok="+ok+(msg==null?"":" "+msg));
        final boolean fok=ok;final String fmsg=msg;
        runOnUiThread(()->{try{
            busy=false;currentPkg=null;
            if(fok&&a.pkg!=null&&!a.pkg.isEmpty())
                prefs.edit().remove("abortRetry_"+a.pkg).remove("rootFallback_"+a.pkg).commit();
            prefs.edit().remove("currentPkg").remove("currentSince").commit();saveQueue();
            toast(fok?a.name+" installed":a.name+" install failed"+(fmsg==null?"":": "+fmsg));
            notify(a.name+(fok?" installed":" install failed"),fok?"Done":(fmsg==null?"Failed":fmsg));
            if(fok&&a.pkg!=null&&!a.pkg.isEmpty()&&prefs.getBoolean("pin_"+a.pkg,false)){
                prefs.edit().remove("pin_"+a.pkg).apply();
                try{ShortcutManager sm=getSystemService(ShortcutManager.class);
                    Intent launch=getPackageManager().getLaunchIntentForPackage(a.pkg);
                    if(sm!=null&&sm.isRequestPinShortcutSupported()&&launch!=null){
                        ShortcutInfo info=new ShortcutInfo.Builder(this,"pin_"+a.pkg)
                            .setShortLabel(a.name)
                            .setIcon(android.graphics.drawable.Icon.createWithResource(this,bundledIcon(a)!=0?bundledIcon(a):R.mipmap.ic_launcher))
                            .setIntent(launch).build();
                        sm.requestPinShortcut(info,null);}
                }catch(Throwable ignored){}
            }else if(a.pkg!=null&&!a.pkg.isEmpty())
                prefs.edit().remove("pin_"+a.pkg).apply();
            try{render();}catch(Throwable ignored){}
            if(!updateQueue.isEmpty())queueHandler.postDelayed(()->nextInQueue(),900);
            else if(prefs.getBoolean("autocheck",true))refresh(false);
        }catch(Throwable ignored){busy=false;currentPkg=null;}});
    }
    // Hub holds NO install permission (see manifest: INTERNET + install
    // permission = Play Protect "hostile downloader" hard block). Root
    // pm install needs no Android permission; without root the verified
    // APK is handed to Sleek Installer, which confirms + installs under
    // its own permission. No PackageInstaller session code at all.
    boolean installerPresent(){
        try{getPackageManager().getPackageInfo("com.sleekinstallerreborn.app",0);return true;}
        catch(Throwable e){return false;}}
    void installApk(App a,File apk)throws Exception{
        if(rootInstallOn()){
            String[] err={null};
            int r=rootInstall(a,apk,err);
            if(r==0){finishInstall(a,true,null);return;}
            if(r==2&&!(err[0]!=null&&err[0].contains("VERIFICATION"))){
                finishInstall(a,false,err[0]);return;}
            // Still verification-blocked after the whole root ladder (or
            // root unavailable): hand the verified APK to Sleek Installer
            // — its staged root route is a different install path and
            // gets a real shot instead of a dead-end failure toast.
            final String why=r==2?"Verification blocked — handing to Sleek Installer"
                :"Root unavailable — handing to Sleek Installer";
            runOnUiThread(()->toast(why));
        }
        if(!installerPresent()){
            finishInstall(a,false,"install blocked and Sleek Installer isn't installed as backup \u2014 get Sleek Installer or grant Hub root in Magisk/SleekGisk");
            return;
        }
        // ShareProvider serves cache/<name>.apk; catalog downloads already
        // land there as <pkg>.apk, file installs may live elsewhere.
        File shared=new File(getCacheDir(),a.pkg+".apk");
        if(!shared.getAbsolutePath().equals(apk.getAbsolutePath())){
            try(InputStream in=new FileInputStream(apk);
                FileOutputStream out=new FileOutputStream(shared)){
                byte[] buf=new byte[65536];int n;
                while((n=in.read(buf))>0)out.write(buf,0,n);
                out.flush();out.getFD().sync();
            }
        }
        logInstall("handoff to Sleek Installer "+a.pkg);
        runOnUiThread(()->{
            try{
                Uri u=Uri.parse("content://com.sleekhub.app.fileprovider/"+a.pkg+".apk");
                Intent i=new Intent(Intent.ACTION_VIEW);
                i.setDataAndType(u,"application/vnd.android.package-archive");
                i.setPackage("com.sleekinstallerreborn.app");
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
                // Installer owns the confirm + result from here; Hub can't
                // see the outcome, so don't claim success and don't fire
                // the rest of an Update All queue into it one by one.
                busy=false;currentPkg=null;
                prefs.edit().remove("currentPkg").remove("currentSince").commit();
                if(!updateQueue.isEmpty()){
                    toast("Finish "+a.name+" in Sleek Installer — remaining updates paused, tap Update All again after");
                    updateQueue.clear();saveQueue();
                }else toast("Finish "+a.name+" in Sleek Installer");
                try{render();}catch(Throwable ignored){}
            }catch(Throwable e){
                busy=false;currentPkg=null;
                prefs.edit().remove("currentPkg").remove("currentSince").commit();
                toast("Couldn't open Sleek Installer: "+e.getMessage());
            }
        });
    }

    void armWatchdog(String wpkg,int wsid,int tries){
        // Re-arming watchdog: the one-shot version gave up after 4 min if
        // the session still existed, so a result lost after that wedged
        // busy forever. Check every 2 min for up to ~30 min; a session
        // that still exists is pending confirmation — never abandon it.
        queueHandler.postDelayed(()->{
            try{if(wpkg==null||!wpkg.equals(currentPkg))return;
                boolean exists=false;
                try{exists=getPackageManager().getPackageInstaller()
                        .getSessionInfo(wsid)!=null;}catch(Throwable ignored){}
                if(exists&&tries<15){armWatchdog(wpkg,wsid,tries+1);return;}
                if(exists)return; // user still deciding; result will arrive
                busy=false;currentPkg=null;
                prefs.edit().remove("currentPkg").remove("currentSince").commit();
                logInstall("watchdog cleared stuck install "+wpkg);
                toast("Install timed out — queue resumed");
                try{render();}catch(Throwable ignored){}
                if(!updateQueue.isEmpty())queueHandler.postDelayed(()->nextInQueue(),900);
            }catch(Throwable ignored){}},2*60*1000);}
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


    // ---- Updates section: Hub self-update + Wear companion ----
    void renderUpdateSection(){
        LinearLayout c=card();c.addView(tv("Hub + Wear updates",16,TEXT));
        App self=selfApp();
        String cur=installedVersion(getPackageName());
        TextView t=tv("Sleek Hub v"+cur+(self==null?"":" · latest v"+self.version)
            +(self!=null&&hasUpdate(self)?" · update ready":" · up to date"),13,MUTED);
        t.setPadding(0,dp(6),0,dp(10));c.addView(t);
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
        Button chk=btn("Check now",false);chk.setOnClickListener(v->refresh(true));
        Button upd=btn(self!=null&&hasUpdate(self)?"Update Hub":"Reinstall Hub",true);
        upd.setOnClickListener(v->{if(self!=null)install(self,false);else toast("Hub not in catalog yet");});
        row.addView(chk,new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1);
        lp.setMargins(dp(8),0,0,0);row.addView(upd,lp);c.addView(row);
        App w=wearApp();
        TextView wt=tv(w==null?"Sleek Wear: not in catalog yet":
            "Sleek Wear v"+w.version+" · watch companion — check/update apps, transfer files, install APKs from your wrist",13,MUTED);
        wt.setPadding(0,dp(12),0,dp(10));c.addView(wt);
        Button send=btn(wearSent(w)?"Sent \u2713":"Install / update on watch",!wearSent(w));
        if(wearSent(w))greyOut(send);
        else send.setOnClickListener(v->{if(w!=null)sendWearUpdate(w);else toast("No Wear entry in catalog");});
        c.addView(send);
        Button all=btn(busy?"Updating\u2026":"Update All ("+updateCount()+" ready)",false);
        all.setOnClickListener(v->updateAll());
        LinearLayout.LayoutParams allLp=new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        allLp.setMargins(0,dp(8),0,0);all.setLayoutParams(allLp);c.addView(all);
    }
    void sendWearUpdate(App w){
        if(w==null){toast("No Wear entry in catalog");return;}
        if(w.apkUrl==null||w.apkUrl.isEmpty()){toast("No Wear download in catalog yet");return;}
        toast("Downloading Sleek Wear v"+w.version+"…");
        new Thread(()->{try{File out=new File(getCacheDir(),"sleek-wear.apk");download(w.apkUrl,out);
            if(w.sha256!=null&&!w.sha256.isEmpty()&&!sha256(out).equalsIgnoreCase(w.sha256.trim()))
                throw new Exception("Hash mismatch — blocked");
            // First install is chicken-and-egg: Data Layer channels only reach
            // the same app already on the watch. Always save a copy to
            // Downloads first so a failed transfer still leaves a usable APK
            // to sideload once; after that, updates flow over the channel.
            String saved=saveToDownloads(out,"sleek-wear-v"+w.version+".apk");
            prefs.edit().putString("pendingWearApk",out.getAbsolutePath()).apply();
            // Real install route = wireless ADB (Wear Installer method).
            // Data Layer cannot reach a watch without Sleek Wear already on it.
            String host=prefs.getString("adbHost","").trim();
            int port=prefs.getInt("adbPort",0);
            if(!host.isEmpty()&&port>0){
                boolean ok=WearAdb.install(this,host,port,out,
                    m->runOnUiThread(()->toast(m)));
                if(ok){runOnUiThread(()->{notify("Sleek Wear","Installed on watch ✓");markWearSent(w);});return;}
            }
            runOnUiThread(()->{tab="Wear";render();
                toast("Downloaded. Pair once below (Wireless debugging), then Install via ADB — saved "+(saved==null?"in Hub cache":saved));});
        }catch(Throwable e){runOnUiThread(()->toast("Wear download failed: "+e.getMessage()+" — check connection and retry"));}}).start();}
    // Extra downloads (e.g. SleekViper driver module zips): SHA-checked,
    // saved to Downloads for flashing in Magisk/SleekGisk. Never auto-flashed.
    void downloadExtra(App a,Extra e){
        if(busy){toast("Already working on a download");return;}
        busy=true;toast("Downloading "+e.label+"\u2026");
        new Thread(()->{try{
            String rawName=e.file.isEmpty()?e.url.substring(e.url.lastIndexOf('/')+1):e.file;
            final String fname=new File(rawName).getName();
            if(fname.isEmpty()||fname.equals(".")||fname.equals(".."))
                throw new Exception("bad extra-download filename in catalog");
            File out=new File(getCacheDir(),fname);
            download(e.url,out);
            if(e.sha256!=null&&!e.sha256.isEmpty()&&!sha256(out).equalsIgnoreCase(e.sha256.trim()))
                throw new Exception("Hash mismatch \u2014 download blocked");
            String saved=saveToDownloads(out,fname);
            runOnUiThread(()->{busy=false;
                toast(saved!=null?"Saved "+saved+" \u2014 flash ONE driver in Magisk/SleekGisk, then reboot"
                    :"Downloaded to Hub cache \u2014 couldn't save to Downloads");
                notify(a.name+" extra download",saved!=null?saved:fname);});
        }catch(Throwable ex){runOnUiThread(()->{busy=false;
            toast("Extra download failed: "+ex.getMessage());});}}).start();}
    String saveToDownloads(File src,String name){
        try{
            if(Build.VERSION.SDK_INT>=29){
                ContentValues cv=new ContentValues();
                cv.put(MediaStore.Downloads.DISPLAY_NAME,name);
                cv.put(MediaStore.Downloads.MIME_TYPE,name.endsWith(".zip")?"application/zip":"application/vnd.android.package-archive");
                Uri uri=getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,cv);
                if(uri==null)return null;
                OutputStream os=getContentResolver().openOutputStream(uri);
                InputStream is=new FileInputStream(src);byte[] b=new byte[16384];int n;
                while((n=is.read(b))>0)os.write(b,0,n);os.close();is.close();
                return "Downloads/"+name;
            }
            File dst=new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),name);
            InputStream is=new FileInputStream(src);OutputStream os=new FileOutputStream(dst);
            byte[] b=new byte[16384];int n;while((n=is.read(b))>0)os.write(b,0,n);
            os.close();is.close();return "Downloads/"+name;
        }catch(Throwable e){return null;}}
    String wearStatus="Checking watch…";
    void renderWear(){
        header("Wear OS","Watch companion, files + installs — everything Wear in one tab");
        LinearLayout c=card();c.addView(tv("Connected watch",16,TEXT));
        TextView st=tv(wearStatus,13,MUTED);st.setPadding(0,dp(6),0,dp(10));c.addView(st);
        WearLink.nodes(this,m->{wearStatus=m;
            boolean conn=!m.startsWith("No watch")&&!m.startsWith("Wear link");
            if(conn!=wearConnected){wearConnected=conn;render();return;}
            if(tab.equals("Wear"))st.setText(m);});
        Button ping=btn("Ping watch",false);
        ping.setOnClickListener(v->WearLink.message(this,"/sleek/note","Hub says hi 👋",m->toast(m)));
        c.addView(ping);
        App w=wearApp();
        LinearLayout c2=card();c2.addView(tv("Sleek Wear companion",16,TEXT));
        TextView wt=tv(w==null?"Not in catalog":"Latest v"+w.version+" · "+w.changelog,13,MUTED);
        wt.setPadding(0,dp(6),0,dp(10));c2.addView(wt);
        Button send=btn(wearSent(w)?"Sent \u2713":"Install / update on watch",!wearSent(w));
        if(wearSent(w)){greyOut(send);
            TextView sentNote=tv("Sleek Wear v"+w.version+" sent and watch connected. A newer version will re-enable Send.",13,MUTED);
            sentNote.setPadding(0,dp(8),0,0);c2.addView(send);c2.addView(sentNote);
            Button again=btn("Send again anyway",false);
            again.setOnClickListener(v->sendWearUpdate(w));
            LinearLayout.LayoutParams alp2=new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
            alp2.setMargins(0,dp(8),0,0);again.setLayoutParams(alp2);c2.addView(again);}
        else{send.setOnClickListener(v->{if(w!=null)sendWearUpdate(w);else toast("No Wear entry in catalog");});
            c2.addView(send);}
        // Every Wear OS catalog app, right in this tab.
        LinearLayout cw=card();cw.addView(tv("Wear OS apps",16,TEXT));
        boolean anyWear=false;
        for(App a:apps)if(a.wear){anyWear=true;
            LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(0,dp(10),0,0);
            row.addView(appIcon(a,40,12));
            LinearLayout mid=new LinearLayout(this);mid.setOrientation(LinearLayout.VERTICAL);
            mid.setPadding(dp(12),0,dp(8),0);
            mid.addView(tv(a.name,15,TEXT));
            mid.addView(tv(wearSent(a)?"v"+a.version+" · sent to connected watch":"v"+a.version+" · Wear OS",13,MUTED));
            row.addView(mid,new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1));
            Button sb=btn(wearSent(a)?"Sent":"Send",!wearSent(a));
            if(wearSent(a))greyOut(sb);else sb.setOnClickListener(v->sendWearUpdate(a));
            row.addView(sb);cw.addView(row);}
        if(!anyWear){TextView e=tv("No Wear OS apps in catalog yet",13,MUTED);
            e.setPadding(0,dp(6),0,0);cw.addView(e);}
        renderWearAdbCard(w);
        LinearLayout c3=card();c3.addView(tv("Transfer + install",16,TEXT));
        TextView hint=tv("Send any file to the watch, or pick an APK and the watch will prompt to install it. Files from the watch land in Hub's received folder below.",13,MUTED);
        hint.setPadding(0,dp(6),0,dp(10));c3.addView(hint);
        Button bf=btn("Send file to watch",false);bf.setOnClickListener(v->pickFile(41,"*/*"));
        Button ba=btn("Install APK on watch",true);ba.setOnClickListener(v->pickFile(42,"application/vnd.android.package-archive"));
        c3.addView(bf);LinearLayout.LayoutParams blp=new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.setMargins(0,dp(8),0,0);ba.setLayoutParams(blp);c3.addView(ba);
        LinearLayout c4=card();c4.addView(tv("Received from watch",16,TEXT));
        File[] files=WearLink.receiveDir(this).listFiles();
        if(files==null||files.length==0){TextView e=tv("Nothing yet",13,MUTED);e.setPadding(0,dp(6),0,0);c4.addView(e);}
        else for(File f:files){TextView t=tv(f.getName()+" · "+(f.length()/1024)+" KB",13,MUTED);
            t.setPadding(0,dp(8),0,0);c4.addView(t);
            if(f.getName().toLowerCase().endsWith(".apk")){Button ib=btn("Install "+f.getName(),false);
                ib.setOnClickListener(v->installFile(f,f.getName()));c4.addView(ib);}}
    }

    // ---- Wireless ADB install (Wear Installer method) ----
    EditText adbField(String hint,String val,boolean numeric){
        EditText e=new EditText(this);e.setHint(hint);e.setText(val);
        e.setTextColor(TEXT);e.setHintTextColor(MUTED);if(poppins!=null)e.setTypeface(poppins);
        e.setBackground(cardBg(16));e.setPadding(dp(14),dp(10),dp(14),dp(10));
        if(numeric)e.setInputType(InputType.TYPE_CLASS_NUMBER);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0,dp(8),0,0);e.setLayoutParams(lp);return e;}
    int parsePort(EditText e){try{return Integer.parseInt(e.getText().toString().trim());}catch(Exception x){return 0;}}
    // Manual fallback: watch shows "192.168.1.7:37123" as one string —
    // accept pasting that whole thing into the IP field and split it.
    String[] splitHostPort(EditText host,EditText portField){
        String h=host.getText().toString().trim();
        int i=h.lastIndexOf(':');
        if(i>0&&h.indexOf(':')==i){String p=h.substring(i+1).trim();
            if(p.matches("\\d{1,5}")){h=h.substring(0,i).trim();
                host.setText(h);
                if(portField!=null&&portField.getText().toString().trim().isEmpty())
                    portField.setText(p);}}
        return new String[]{h};}
    void renderWearAdbCard(App w){
        LinearLayout c=card();c.addView(tv("Install on watch (wireless ADB)",16,TEXT));
        TextView hint=tv("Same method as Wear Installer. On the watch: Settings → Developer options → turn on ADB debugging + Wireless debugging (same Wi-Fi as phone, watch awake). Tap Find watch. If it still can't see the watch, type it manually: the watch's main Wireless debugging screen shows IP address & port (e.g. 192.168.1.7:37123) — paste that whole thing into Watch IP and Hub splits it. Pair new device on the watch shows a different port + 6-digit code. Pairing is one-time.",13,MUTED);
        hint.setPadding(0,dp(6),0,dp(4));c.addView(hint);
        EditText host=adbField("Watch IP (e.g. 192.168.1.7)",prefs.getString("adbHost",""),false);
        EditText connPort=adbField("Connect port (main Wireless debugging screen)",
            prefs.getInt("adbPort",0)>0?""+prefs.getInt("adbPort",0):"",true);
        EditText pairPort=adbField("Pairing port (Pair new device screen)",
            prefs.getInt("adbPairPort",0)>0?""+prefs.getInt("adbPairPort",0):"",true);
        EditText pairCode=adbField("Pairing code (6 digits)","",true);
        c.addView(host);c.addView(connPort);c.addView(pairPort);c.addView(pairCode);
        TextView status=tv(prefs.getString("adbStatus",""),13,MUTED);
        status.setPadding(0,dp(10),0,0);
        Button find=btn("Find watch on Wi-Fi",false);
        find.setOnClickListener(v->{find.setEnabled(false);
            status.setText("Searching… (watch Wireless debugging on + awake)");
            new Thread(()->{List<String> found=WearAdb.discover(this,12000,
                    m->runOnUiThread(()->status.setText(m)));
                runOnUiThread(()->{find.setEnabled(true);
                    boolean any=false,selfOnly=false;
                    for(String e:found){String[] parts=e.split(" ");String[] hp=parts[1].split(":");
                        if(parts[0].endsWith("-self")){selfOnly=true;continue;}
                        any=true;host.setText(hp[0]);
                        if(parts[0].equals("connect"))connPort.setText(hp[1]);
                        else pairPort.setText(hp[1]);}
                    if(any){prefs.edit().putString("adbHost",host.getText().toString().trim())
                            .putInt("adbPort",parsePort(connPort))
                            .putInt("adbPairPort",parsePort(pairPort)).apply();
                        status.setText("Found watch: "+found+" — now Pair new device on watch, enter code, tap Pair.");}
                    else status.setText((selfOnly
                        ?"Only found this phone's own wireless debugging, not the watch. "
                        :"No watch found. ")
                        +"Check: watch Wireless debugging ON + screen awake, same Wi-Fi (not guest/VPN), "
                        +"then Find again — or type the IP:port from the watch's Wireless debugging screen manually below and tap Test connection.");});
            }).start();});
        Button test=btn("Test connection (manual IP/port)",false);
        test.setOnClickListener(v->{
            String[] hp=splitHostPort(host,connPort);
            if(hp[0].isEmpty()||parsePort(connPort)<=0){
                toast("Type watch IP + connect port first (or paste IP:port into Watch IP)");return;}
            prefs.edit().putString("adbHost",hp[0]).putInt("adbPort",parsePort(connPort)).apply();
            status.setText("Testing "+hp[0]+":"+connPort.getText().toString().trim()+"…");
            new Thread(()->{String r=WearAdb.probe(hp[0],parsePort(connPort));
                runOnUiThread(()->status.setText(r));}).start();});
        Button pair=btn("Pair with watch",false);
        pair.setOnClickListener(v->{
            String h=splitHostPort(host,null)[0];int pp=parsePort(pairPort);
            String code=pairCode.getText().toString().trim();
            if(h.isEmpty()||pp<=0||code.isEmpty()){toast("Need watch IP, pairing port + code");return;}
            prefs.edit().putString("adbHost",h).putInt("adbPairPort",pp).apply();
            status.setText("Pairing… keep watch screen awake");
            new Thread(()->{boolean ok=WearAdb.pair(this,h,pp,code,
                    m->runOnUiThread(()->status.setText(m)));
                if(ok)runOnUiThread(()->{prefs.edit().putString("adbStatus","Paired ✓").apply();
                    toast("Paired — check connect port, then Install via ADB");});
            }).start();});
        Button inst=btn("Install Sleek Wear via ADB",true);
        inst.setOnClickListener(v->{
            String h=splitHostPort(host,connPort)[0];int cp=parsePort(connPort);
            if(h.isEmpty()||cp<=0){toast("Need watch IP + connect port (Find watch fills them, or paste IP:port)");return;}
            prefs.edit().putString("adbHost",h).putInt("adbPort",cp).apply();
            String pending=prefs.getString("pendingWearApk","");
            File apk=pending.isEmpty()?null:new File(pending);
            if(apk==null||!apk.exists()){
                if(w!=null){toast("Downloading Sleek Wear first…");sendWearUpdate(w);}
                else toast("No Wear entry in catalog");
                return;}
            status.setText("Installing…");
            new Thread(()->{boolean ok=WearAdb.install(this,h,cp,apk,
                    m->runOnUiThread(()->status.setText(m)));
                runOnUiThread(()->{if(ok){notify("Sleek Wear","Installed on watch ✓");
                    prefs.edit().putString("adbStatus","Installed on watch ✓").apply();
                    markWearSent(w);}});
            }).start();});
        for(Button b:new Button[]{find,test,pair,inst}){
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0,dp(8),0,0);b.setLayoutParams(lp);c.addView(b);}
        c.addView(status);
    }
    void pickFile(int req,String type){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType(type);try{startActivityForResult(i,req);}catch(Exception e){toast("No file picker");}}
    @Override protected void onActivityResult(int req,int res,Intent data){
        super.onActivityResult(req,res,data);
        if(res!=RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();String name="file";try{
        try{android.database.Cursor cur=getContentResolver().query(uri,null,null,null,null);
            if(cur!=null&&cur.moveToFirst()){int idx=cur.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                if(idx>=0&&cur.getString(idx)!=null)name=cur.getString(idx);cur.close();}}catch(Exception ignored){}
        boolean apk=req==42||name.toLowerCase().endsWith(".apk");
        String adbHost=prefs.getString("adbHost","").trim();int adbPort=prefs.getInt("adbPort",0);
        if(apk&&!adbHost.isEmpty()&&adbPort>0){
            final String fname=name;
            toast("Installing "+name+" on watch via ADB…");
            new Thread(()->{try{
                File tmp=new File(getCacheDir(),"wear-pick.apk");
                InputStream is=getContentResolver().openInputStream(uri);
                OutputStream os=new FileOutputStream(tmp);byte[] b=new byte[32768];int n;
                while((n=is.read(b))>0)os.write(b,0,n);os.close();is.close();
                boolean ok=WearAdb.install(this,adbHost,adbPort,tmp,
                    m->runOnUiThread(()->toast(m)));
                runOnUiThread(()->notify("Sleek Wear",ok?fname+" installed on watch ✓":fname+" install failed — see Wear tab"));
            }catch(Throwable e){runOnUiThread(()->toast("ADB install failed: "+e.getMessage()));}}).start();
            return;}
        toast("Sending "+name+" to watch…");
        WearLink.sendStream(this,(apk?"/sleek/apk/":"/sleek/file/")+WearLink.enc(name),uri,null,
            m->{toast(m);notify("Sleek Wear",m);});
        }catch(Throwable e){toast("Wear send failed: "+e.getMessage());}}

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
            int sel=spinner.getSelectedItemPosition();
            if(sel<0||sel>=apps.size()){toast("Catalog is empty \u2014 Refresh first");return;}
            App a=apps.get(sel);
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

    void settingsHead(String icon,String title,String sub){
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView ic=tv(icon,16,0xFFF472B6);ic.setGravity(Gravity.CENTER);
        GradientDrawable gd=new GradientDrawable();gd.setShape(GradientDrawable.OVAL);
        gd.setColor(0xFF1E1238);gd.setStroke(1,0x44E8B7FF);ic.setBackground(gd);
        row.addView(ic,new LinearLayout.LayoutParams(dp(34),dp(34)));
        LinearLayout col=new LinearLayout(this);col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(10),0,0,0);
        col.addView(tv(title,17,TEXT));col.addView(tv(sub,12,MUTED));
        row.addView(col);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0,dp(18),0,dp(10));row.setLayoutParams(lp);content.addView(row);}
    void renderSettings(){
        header("Settings","Look, updates, tools + about");
        settingsHead("\u2699","Tools","Watch companion + report a bug");
        LinearLayout links=card();
        Button wearB=btn("\u25F7  Wear — watch companion",false);
        wearB.setOnClickListener(v->{tab="Wear";render();});
        LinearLayout.LayoutParams wlp=new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        wlp.setMargins(0,dp(10),0,0);wearB.setLayoutParams(wlp);links.addView(wearB);
        Button bugsB=btn("\u270E  Bugs & Suggestions",false);
        bugsB.setOnClickListener(v->{tab="Bugs";render();});
        LinearLayout.LayoutParams blp2=new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        blp2.setMargins(0,dp(8),0,0);bugsB.setLayoutParams(blp2);links.addView(bugsB);
        settingsHead("\u25D0","Look & feel","Layout, theme, animated banner + background");
        renderAppearance();
        settingsHead("\u27F3","Updates & installs","How Hub checks, downloads + installs");
        LinearLayout c=card();
        c.addView(tv("Custom catalog URL",16,TEXT));
        TextView hint=tv("Optional. Empty = Sleek default catalog.",13,MUTED);
        hint.setPadding(0,dp(4),0,dp(10));c.addView(hint);
        EditText url=new EditText(this);url.setHint("Custom catalog URL (optional)");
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
        TextView mh=tv(autoMode()?"Auto: Hub checks, downloads and installs updates itself (root install skips the confirm dialog; Sleek Installer handoff asks)."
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
        c2.addView(switchRow("Root install first (skip system confirm)","rootInstall",true));
        TextView rh=tv("On: updates install via root (pm install) — no confirm dialog, works even if the system installer is disabled/broken. Grant Hub root once in Magisk/SleekGisk. No root or denied? Hub hands the verified APK to Sleek Installer to confirm + install (Hub holds no install permission — that permission is what Play Protect blocks). Off: Sleek Installer first.",13,MUTED);
        rh.setPadding(0,dp(2),0,dp(8));c2.addView(rh);
        c2.addView(switchRow("Auto-check on open","autocheck",true));
        c2.addView(switchRow("Notify on updates + installs","notify",true));
        c2.addView(switchRow("Auto-send crash logs to Muse","crashAutoSend",true));
        Button ilog=btn("View install log",false);
        ilog.setOnClickListener(v->{try{
            File f=new File(getFilesDir(),"install.log");
            String txt=f.exists()?readAll(new FileInputStream(f)):"No installs logged yet.";
            if(txt.length()>8000)txt=txt.substring(txt.length()-8000);
            final String full=txt;
            new AlertDialog.Builder(this).setTitle("Install log").setMessage(txt)
                .setPositiveButton("Close",null)
                .setNeutralButton("Copy",(d,w)->{try{
                    android.content.ClipboardManager cb=(android.content.ClipboardManager)
                        getSystemService(CLIPBOARD_SERVICE);
                    if(cb!=null)cb.setPrimaryClip(android.content.ClipData.newPlainText("Sleek Hub install log",full));
                    toast("Install log copied");}catch(Throwable ignored){}})
                .show();
        }catch(Throwable e){toast("No install log");}});
        c2.addView(ilog);
        settingsHead("\u2139","About","Version + home-screen icons");
        LinearLayout c3=card();
        c3.addView(tv("\u2302  Home-screen icons",16,TEXT));
        TextView t=tv("Hub never adds icons anywhere by default — only if you tick it per install. Apps tab shows installed Sleek apps + icon state; tap an app to hide/show its drawer icon (root, reversible) or remove a Hub shortcut. Launcher-placed home icons are long-press to remove.",13,MUTED);
        t.setPadding(0,dp(6),0,0);c3.addView(t);
        LinearLayout c4=card();
        c4.addView(tv("\u2726  Sleek Hub",16,TEXT));
        TextView a=tv("Sleek Hub v"+installedVersion(getPackageName())+" · by Cali\nDownloads are SHA-256 checked when the manifest provides a hash.",13,MUTED);
        a.setPadding(0,dp(6),0,0);c4.addView(a);
    }

    // ---- Omarchy-style animated ASCII banner (original art, monospace) ----
    class BannerView extends View{
        BannerView(Context c){super(c);}
        protected void onMeasure(int w,int h){
            int[] hs={92,128,164};
            int desired=dp(hs[Math.max(0,Math.min(2,prefs.getInt("bannerSize",1)))]);
            int width=MeasureSpec.getMode(w)==MeasureSpec.UNSPECIFIED?dp(360):MeasureSpec.getSize(w);
            setMeasuredDimension(width,desired);}
        protected void onDraw(Canvas cv){super.onDraw(cv);
            int W=getWidth(),H=getHeight();if(W<=0||H<=0)return;
            int[] fade=activeFade();
            Paint bg=new Paint(Paint.ANTI_ALIAS_FLAG);
            bg.setShader(new LinearGradient(0,0,W,H,new int[]{CARD1,CARD2},null,Shader.TileMode.CLAMP));
            RectF rect=new RectF(1,1,W-1,H-1);float rad=dp(cornerDp());
            cv.drawRoundRect(rect,rad,rad,bg);
            Paint stroke=new Paint(Paint.ANTI_ALIAS_FLAG);stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeWidth(1);stroke.setColor(alpha(LAV,0x44));cv.drawRoundRect(rect,rad,rad,stroke);
            // soft drifting glow behind the art
            float gx=W*(0.5f+0.35f*(float)Math.sin(animFrame*0.11));
            Paint glow=new Paint(Paint.ANTI_ALIAS_FLAG);
            glow.setShader(new RadialGradient(gx,H*0.5f,W*0.55f,
                new int[]{alpha(fade[0],0x2E),0x00000000},null,Shader.TileMode.CLAMP));
            cv.save();Path clip=new Path();clip.addRoundRect(rect,rad,rad,Path.Direction.CW);
            cv.clipPath(clip);cv.drawRect(0,0,W,H,glow);
            String[] lines=asciiFrame(Math.max(0,Math.min(BANNERS.length-1,prefs.getInt("banner",0))),
                prefs.getBoolean("bannerAnim",true)?animFrame:0);
            int cols=1;for(String l:lines)cols=Math.max(cols,l.length());
            float padX=dp(14),padY=dp(10);
            float cellW=(W-2*padX)/cols,cellH=(H-2*padY)/lines.length;
            Paint pt=new Paint(Paint.ANTI_ALIAS_FLAG);
            pt.setTypeface(Typeface.MONOSPACE);
            pt.setTextSize(Math.min(cellH*0.94f,cellW*1.62f));
            float shineX=((animFrame*1.7f)%(cols+16))-8;
            for(int y=0;y<lines.length;y++){
                String line=lines[y];
                for(int x=0;x<line.length();x++){
                    char ch=line.charAt(x);if(ch==' ')continue;
                    float t=cols<=1?0:(float)x/(cols-1);
                    int col=t<0.5f?blend(fade[0],fade[1],t*2):blend(fade[1],fade[2],(t-0.5f)*2);
                    float d=Math.abs(x-shineX);
                    if(d<3)col=blend(col,0xFFFFFFFF,(3-d)/3*0.55f);
                    pt.setColor(col);
                    cv.drawText(String.valueOf(ch),padX+x*cellW,padY+(y+0.82f)*cellH,pt);}}
            cv.restore();}}
    static char[][] grid(int cols,int rows){char[][] g=new char[rows][cols];
        for(char[] r:g)Arrays.fill(r,' ');return g;}
    static void put(char[][] g,int x,int y,String s){if(y<0||y>=g.length)return;
        for(int i=0;i<s.length();i++){int xx=x+i;if(xx>=0&&xx<g[y].length)g[y][xx]=s.charAt(i);}}
    static String[] done(char[][] g){String[] out=new String[g.length];
        for(int i=0;i<g.length;i++)out[i]=new String(g[i]);return out;}
    static int hash(int x,int y){int h=x*374761393+y*668265263;h=(h^(h>>13))*1274126177;return h^(h>>16);}
    static String[] blockWord(String word){
        Map<Character,String[]> m=new HashMap<>();
        m.put('S',new String[]{" ███","█   "," ██ ","   █","███ "});
        m.put('L',new String[]{"█   ","█   ","█   ","█   ","████"});
        m.put('E',new String[]{"████","█   ","███ ","█   ","████"});
        m.put('K',new String[]{"█  █","█ █ ","██  ","█ █ ","█  █"});
        m.put('H',new String[]{"█  █","█  █","████","█  █","█  █"});
        m.put('U',new String[]{"█  █","█  █","█  █","█  █"," ███"});
        m.put('B',new String[]{"███ ","█  █","███ ","█  █","███ "});
        m.put(' ',new String[]{"    ","    ","    ","    ","    "});
        String[] rows={"","","","",""};
        for(char c:word.toCharArray()){String[] g=m.getOrDefault(c,m.get(' '));
            for(int i=0;i<5;i++)rows[i]+=g[i]+" ";}
        return rows;}
    String[] asciiFrame(int preset,int f){
        switch(preset){
        case 1:{ // Terminal Fox (blink + tail wag)
            String eyes=(f%28<2)?"-   -":"o   o";
            String tail=new String[]{"~~","~ ~"," ~~","~  "}[(f/2)%4];
            return new String[]{
                "  /\\_/\\        "+tail,
                " ( "+eyes+" )    /|",
                "  >  ^  <   _/ |",
                " /|     |\\_/   ",
                "  | SLEEKHUB |  ",
                "   \\_______/   ",
                "  > "+(f%10<5?"█":" ")};}
        case 2:{ // BBS Login
            String dots=new String[]{".  ",".. ","...","   "}[f%4];
            return new String[]{
                "+----------------------------+",
                "|       S L E E K H U B      |",
                "|  ------------------------  |",
                "|  [✦]        [♥]            |",
                "|  [♪]        [★]            |",
                "|  "+dots+"                         |",
                "|  > "+(f%10<5?"█":" ")+"                       |",
                "+----------------------------+ "};}
        case 3:{ // Starfield
            char[][] g=grid(46,10);
            for(int y=0;y<10;y++)for(int x=0;x<46;x++){
                int h=hash(x,y);
                if(Math.floorMod(h,23)==0){
                    int tw=Math.floorMod(h+f/3,4);
                    g[y][x]=tw==0?'.':tw==1?'+':tw==2?'*':'✦';}}
            put(g,15,4,"S L E E K H U B");
            return done(g);}
        case 4:{ // Matrix Rain
            char[][] g=grid(46,10);String chars="01<>/\\|=+*#%";
            for(int x=0;x<46;x+=2){
                int speed=1+Math.floorMod(hash(x,7),3);
                int head=Math.floorMod(hash(x,3)+f*speed,16)-3;
                for(int k=0;k<6;k++){int y=head-k;
                    if(y>=0&&y<10)g[y][x]=k==0?'#':chars.charAt(Math.floorMod(hash(x,y+f),chars.length()));}}
            put(g,18,4," SLEEKHUB ");
            return done(g);}
        case 5:{ // Waveform
            char[][] g=grid(46,10);
            for(int x=0;x<46;x++){
                int y=5+(int)Math.round(Math.sin(x*0.32+f*0.55)*3.2);
                if(y>=0&&y<10)g[y][x]='~';
                int y2=5+(int)Math.round(Math.sin(x*0.32+f*0.55+2.1)*2.0);
                if(y2>=0&&y2<10&&g[y2][x]==' ')g[y2][x]='.';}
            put(g,19,1,"SLEEKHUB");
            return done(g);}
        case 6:{ // Sakura Drift
            char[][] g=grid(46,10);
            put(g,0,1,"--.__.--.__.--.__.--.__.--.__.--.");
            for(int i=0;i<18;i++){
                int x=Math.floorMod(i*13+f*(1+i%3),46);
                int y=Math.floorMod(i*7+f/2,9)+1;
                g[y][x]=i%3==0?'✿':i%3==1?'*':'·';}
            put(g,19,5,"SLEEKHUB");
            return done(g);}
        case 7:{ // Cassette
            String[] reel={"o","O","x","+"};
            String r1=reel[f%4],r2=reel[(f+2)%4];
            String tape=new String[]{"- - -","- - - "," - - -","- - - "}[f%4];
            return new String[]{
                "  .--------------------------.",
                "  |  SLEEKHUB                |",
                "  |    ("+r1+")"+tape+"("+r2+")      |",
                "  |   /  \\________/  \\       |",
                "  '--------------------------'",
                "     > "+(f%10<5?"▶":"▷")};}
        case 8:{ // Moon Post
            String[] moons={"   _  ","  (  "," (   ","(    ","(o   ","(O   ","(    "," (   "};
            String moon=moons[(f/4)%moons.length];
            char[][] g=grid(44,9);
            put(g,4,1,".  *     .      *    .");
            put(g,4,2,moon+"        *      .");
            put(g,4,3,moon+"   .---------------.");
            put(g,4,4,moon+"   |\\   SLEEKHUB   /|");
            put(g,4,5,"        | \\___________/ |");
            put(g,4,6,"        '---------------'");
            put(g,4,7,"   *        .      *");
            return done(g);}
        case 9:{ // Heartbeat
            char[][] g=grid(46,9);
            for(int x=0;x<46;x++){
                int ph=Math.floorMod(x-f*2,18);
                int y=ph==8?2:ph==9?7:ph==10?4:5;
                g[y][x]=ph==8?'/':ph==9?'\\':'-';}
            put(g,18,1,(f%12<6?"♥":"♡")+" SLEEKHUB");
            return done(g);}
        case 10:{ // Grid Scan
            char[][] g=grid(46,10);
            int scan=Math.floorMod(f*2,52)-3;
            for(int y=0;y<10;y++)for(int x=0;x<46;x++){
                if(x%6==0&&y%3==0)g[y][x]='+';
                else if(y%3==0)g[y][x]='-';
                else if(x%6==0)g[y][x]='|';
                if(Math.abs(x-scan)<2)g[y][x]='#';}
            put(g,18,4,"[ SLEEKHUB ]");
            return done(g);}
        case 11:{ // Minimal Prompt
            String dots=new String[]{"   ",".  ",".. ","..."}[f%4];
            return new String[]{
                "",
                "   /\\_/\\",
                "  ( o.o )   SLEEKHUB",
                "   > ^ <    "+dots,
                "",
                "   > "+(f%10<5?"█":" ")};}
        default:{ // Sleek Blocks
            char[][] g=grid(46,9);
            String word="SLEEKHUB";
            for(int li=0;li<word.length();li++){
                String[] glyph=blockWord(String.valueOf(word.charAt(li)));
                int dy=(int)Math.round(Math.sin(f*0.45+li*0.9)); // wave bounce
                for(int i=0;i<5;i++)put(g,3+li*5,i+1+dy,glyph[i]);}
            for(int x=0;x<46;x+=3)if(Math.floorMod(hash(x,1)+f/3,5)==0)g[6][x]='*';
            put(g,1,7,"> "+(f%10<5?"█":" "));
            return done(g);}}}

    // ================= Concept presets (Jan 2, 2027 picks) =================
    // 1 Game Shelf = default, 2 Bento Library, 3 Catalog Radar.
    // Layout/colors/shapes/navigation/animation exactly as the concept
    // board; only the text is adapted to Sleek Hub's catalog.
    String greeting(){int h=java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        return h<12?"Good morning":h<18?"Good afternoon":"Good evening";}
    int installedCount(){int n=0;for(App a:apps)if(!a.wear&&installedCode(a.pkg)>=0)n++;return n;}
    int verifiedCount(){int n=0;for(App a:apps)if(a.sha256!=null&&!a.sha256.trim().isEmpty())n++;return n;}
    int moduleCount(){int n=0;for(App a:apps)n+=a.extras.size();
        if(n==0)for(App a:apps)if(isModule(a))n++;return n;}
    boolean isModule(App a){String t=(a.name+" "+a.pkg+" "+a.category).toLowerCase();
        return !a.extras.isEmpty()||t.contains("magisk")||t.contains("module")||t.contains("viper");}
    boolean isTool(App a){String t=(a.name+" "+a.pkg+" "+a.category).toLowerCase();
        return t.contains("installer")||t.contains("hub")||t.contains("tool");}
    String[] CATEGORIES={"Apps","Modules","Tools","Wear"};
    int categoryCount(String c){int n=0;for(App a:apps){
        if(c.equals("Apps"))n++;
        else if(c.equals("Modules")&&isModule(a))n++;
        else if(c.equals("Tools")&&isTool(a))n++;
        else if(c.equals("Wear")&&a.wear)n++;}return n;}
    int categoryUpdateCount(String c){int n=0;for(App a:apps)
        if(inCategory(a,c)&&hasUpdate(a))n++;return n;}
    boolean inCategory(App a,String c){
        if(c.equals("Apps"))return true;
        if(c.equals("Modules"))return isModule(a);
        if(c.equals("Tools"))return isTool(a);
        if(c.equals("Wear"))return a.wear;
        return true;}
    java.util.List<App> sortedApps(){ // recent updates first
        java.util.List<App> list=new ArrayList<>(apps);
        Collections.sort(list,(x,y)->{
            int ux=hasUpdate(x)?0:1,uy=hasUpdate(y)?0:1;
            if(ux!=uy)return ux-uy;
            if(!x.updated.isEmpty()&&!y.updated.isEmpty())
                return y.updated.compareTo(x.updated);
            return 0;});
        return list;}
    java.util.List<App> filteredApps(){
        java.util.List<App> out=new ArrayList<>();
        String q=query.trim().toLowerCase();
        for(App a:sortedApps()){
            if(updatesOnly&&!hasUpdate(a))continue;
            if(!inCategory(a,catFilter))continue;
            if(!q.isEmpty()&&!(a.name+" "+a.desc+" "+a.pkg+" "+a.category)
                .toLowerCase().contains(q))continue;
            out.add(a);}
        return out;}
    String appState(App a){
        if(a.wear)return wearSent(a)?"v"+a.version+" · Sent to watch":"v"+a.version+" · Wear OS";
        long inst=installedCode(a.pkg);
        if(inst<0)return "v"+a.version+" · Not installed";
        if(hasUpdate(a))return "v"+a.version+" · Update ready";
        return "v"+installedVersion(a.pkg)+" · Up to date";}
    String actionLabel(App a){
        if(a.wear)return wearSent(a)?"Sent":"Send";
        if(installedCode(a.pkg)<0)return "Get";
        return hasUpdate(a)?"Update":"Open";}
    void appAction(App a){
        if(a.wear){if(wearSent(a))toast("Already sent to your connected watch");else sendWearUpdate(a);}
        else if(actionLabel(a).equals("Open"))openApp(a);
        else showSheet(a);}
    String appGlyph(App a){
        if(a.wear)return "\u25F7";
        String t=(a.name+" "+a.pkg).toLowerCase();
        if(t.contains("mail"))return "\u2709";
        if(t.contains("board")||t.contains("keyboard"))return "\u2328";
        if(t.contains("installer"))return "\u2B07";
        if(t.contains("gisk")||t.contains("magisk"))return "\u265B";
        if(t.contains("launcher"))return "\u2302";
        if(t.contains("image"))return "\u25A3";
        if(t.contains("hub"))return "\u2726";
        if(t.contains("viper"))return "\u266A";
        if(t.contains("morphe")||t.contains("helper"))return "\u21E9";
        if(t.contains("tegrity"))return "\u2713";
        if(t.contains("wall"))return "\u25A6";
        if(t.contains("rc")||t.contains("drift"))return "\u25C9";
        return "\u2726";}
    // Proper bundled icon for every catalog app (real launcher artwork),
    // so uninstalled apps never show a letter/glyph tile.
    int bundledIcon(App a){
        if(a.wear)return R.drawable.ic_app_wear;
        switch(a.pkg==null?"":a.pkg){
            case "com.sleekmail.app":return R.drawable.ic_app_mail;
            case "com.sleekkeyboard.app":return R.drawable.ic_app_board;
            case "com.sleekinstallerreborn.app":return R.drawable.ic_app_installer;
            case "com.sleekmagisk.app":return R.drawable.ic_app_gisk;
            case "com.sleeklauncher.minimal":return R.drawable.ic_app_launcher;
            case "com.sleekimages.app":return R.drawable.ic_app_images;
            case "com.sleekhub.app":return R.mipmap.ic_launcher;
            case "com.llsl.viper4android":return R.drawable.ic_app_viper;
            case "com.sleekmorphehelper.app":return R.drawable.ic_app_morphe;
            case "com.sleektegrity.app":return R.drawable.ic_app_tegrity;
            case "com.rcdrifthub.app":return R.drawable.ic_app_rc;
            case "app.wallvault":return R.drawable.ic_app_walls;
            default:return 0;}}
    // Hub's own fox icon (top-left), never an "S" letter avatar.
    View hubIconView(int sizeDp){
        FrameLayout f=new FrameLayout(this);
        GradientDrawable gd=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xFF2A1060,0xFF160A33});gd.setCornerRadius(dp(sizeDp/3));
        gd.setStroke(1,0x44E8B7FF);f.setBackground(gd);
        try{ImageView iv=new ImageView(this);
            iv.setImageDrawable(getPackageManager().getApplicationIcon(getPackageName()));
            int pad=dp(3);iv.setPadding(pad,pad,pad,pad);
            f.addView(iv,new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));
        }catch(Exception e){TextView t=tv("\u2726",sizeDp/2,0xFFFFFFFF);
            t.setGravity(Gravity.CENTER);f.addView(t,new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));}
        f.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp),dp(sizeDp)));
        f.setClickable(true);
        f.setOnClickListener(v->{navSel="Profile";tab="Settings";render();});
        return f;}
    View appIcon(App a,int sizeDp,int radiusDp){
        FrameLayout f=new FrameLayout(this);
        GradientDrawable gd=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{blend(0xFF6D28D9,0xFFEC4899,(Math.abs(a.pkg.hashCode())%60)/100f),
                      blend(0xFF1E1B4B,0xFF0F766E,(Math.abs(a.name.hashCode())%60)/100f)});
        gd.setCornerRadius(dp(radiusDp));f.setBackground(gd);
        try{int bundled=bundledIcon(a);
            Drawable d=bundled!=0?getDrawable(bundled)
                :getPackageManager().getApplicationIcon(a.pkg);
            ImageView iv=new ImageView(this);iv.setImageDrawable(d);
            int pad=dp(4);iv.setPadding(pad,pad,pad,pad);
            f.addView(iv,new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));
        }catch(Exception e){
            TextView t=tv(appGlyph(a),Math.max(11,sizeDp/2),0xFFFFFFFF);
            t.setGravity(Gravity.CENTER);
            f.addView(t,new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));}
        f.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp),dp(sizeDp)));
        return f;}
    TextView pill(String text,int c1,int c2,int textColor){
        TextView t=tv(text,12,textColor);t.setGravity(Gravity.CENTER);
        GradientDrawable gd=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{c1,c2});gd.setCornerRadius(dp(20));t.setBackground(gd);
        t.setPadding(dp(14),dp(7),dp(14),dp(7));return t;}
    View circleBtn(String glyph,boolean dot,Runnable onTap){
        FrameLayout f=new FrameLayout(this);
        GradientDrawable gd=new GradientDrawable();gd.setShape(GradientDrawable.OVAL);
        gd.setColor(0xFF17102A);gd.setStroke(1,0x33E8B7FF);f.setBackground(gd);
        TextView t=tv(glyph,17,0xFFF5F0FF);t.setGravity(Gravity.CENTER);
        f.addView(t,new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));
        if(dot){View d=new View(this);GradientDrawable dd=new GradientDrawable();
            dd.setShape(GradientDrawable.OVAL);dd.setColor(0xFF38BDF8);d.setBackground(dd);
            FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(dp(8),dp(8),
                Gravity.TOP|Gravity.RIGHT);lp.setMargins(0,dp(6),dp(7),0);f.addView(d,lp);}
        f.setLayoutParams(new LinearLayout.LayoutParams(dp(42),dp(42)));
        f.setClickable(true);f.setOnClickListener(v->onTap.run());
        return f;}
    View searchPill(Runnable onChange){
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        EditText e=new EditText(this);
        e.setHint(layoutPreset()==2?"⌕  Search apps, modules…":"⌕  Search apps");
        e.setText(query);e.setSingleLine(true);e.setTextSize(14);
        e.setTextColor(TEXT);e.setHintTextColor(0xFF8B93B8);
        if(poppins!=null)e.setTypeface(poppins);
        GradientDrawable gd=new GradientDrawable();gd.setCornerRadius(dp(24));
        gd.setColor(layoutPreset()==2?0xFF0A1830:0xFF10131F);
        gd.setStroke(1,layoutPreset()==2?0xFF1E3A5F:0xFF262B45);
        e.setBackground(gd);e.setPadding(dp(16),dp(11),dp(16),dp(11));
        e.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){
                query=s.toString();if(onChange!=null)onChange.run();}
            public void afterTextChanged(android.text.Editable s){}});
        row.addView(e,new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1));
        View filter=circleBtn("☰",false,()->{navSel="Profile";tab="Settings";render();});
        LinearLayout.LayoutParams fl=(LinearLayout.LayoutParams)filter.getLayoutParams();
        fl.setMargins(dp(10),0,0,0);row.addView(filter);
        LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        rp.setMargins(0,dp(4),0,dp(14));row.setLayoutParams(rp);
        return row;}
    View categoryChips(Runnable onChange){
        HorizontalScrollView hs=new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
        for(String c:CATEGORIES){
            boolean sel=c.equals(catFilter);
            LinearLayout chip=new LinearLayout(this);chip.setOrientation(LinearLayout.HORIZONTAL);
            chip.setGravity(Gravity.CENTER_VERTICAL);
            chip.setPadding(dp(14),dp(9),dp(10),dp(9));
            GradientDrawable gd=new GradientDrawable();gd.setCornerRadius(dp(20));
            int preset=layoutPreset();
            gd.setColor(sel?(preset==2?0xFF1D4ED8:0xFF123B4F):0xFF111827);
            gd.setStroke(1,sel?(preset==2?0xFF38BDF8:0xFF22D3EE):0xFF2A3350);
            chip.setBackground(gd);
            chip.addView(tv(c,13,0xFFF5F0FF));
            TextView cnt=tv(""+(updatesOnly?categoryUpdateCount(c):categoryCount(c)),11,sel?0xFFFFFFFF:0xFF9AA3C0);
            GradientDrawable cd=new GradientDrawable();cd.setCornerRadius(dp(10));
            cd.setColor(sel?0xFF2563EB:0xFF1F2A44);cnt.setBackground(cd);
            cnt.setPadding(dp(7),dp(2),dp(7),dp(2));
            LinearLayout.LayoutParams cl=new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,ViewGroup.LayoutParams.WRAP_CONTENT);
            cl.setMargins(dp(8),0,0,0);chip.addView(cnt,cl);
            chip.setClickable(true);
            chip.setOnClickListener(v->{catFilter=c;renderKeepScroll();});
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0,0,dp(8),0);row.addView(chip,lp);}
        hs.addView(row);
        LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        hp.setMargins(0,0,0,dp(14));hs.setLayoutParams(hp);
        return hs;}
    View sectionHead(String title,String action,Runnable onAction){
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(tv(title,17,0xFFF5F0FF),
            new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1));
        if(action!=null){TextView a=tv(action,13,
            layoutPreset()==2?0xFF38BDF8:layoutPreset()==1?0xFF9AA3C0:0xFFF472B6);
            a.setClickable(true);a.setPadding(dp(8),dp(6),0,dp(6));
            a.setOnClickListener(v->onAction.run());row.addView(a);}
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0,dp(16),0,dp(12));row.setLayoutParams(lp);
        return row;}
    // One catalog row, styled per preset (Bento outline pill / Radar blue
    // pill / Game Shelf plain row with chevron).
    View presetRow(App a,int preset){
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        if(preset==2){GradientDrawable gd=new GradientDrawable();gd.setCornerRadius(dp(16));
            gd.setColor(0xFF0A1830);gd.setStroke(1,0xFF16294A);row.setBackground(gd);
            row.setPadding(dp(12),dp(10),dp(12),dp(10));}
        else row.setPadding(0,dp(9),0,dp(9));
        row.addView(appIcon(a,44,preset==2?12:14));
        LinearLayout mid=new LinearLayout(this);mid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams ml=new LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.WRAP_CONTENT,1);ml.setMargins(dp(12),0,dp(8),0);
        mid.addView(tv(a.name,15,0xFFF5F0FF));
        mid.addView(tv(appState(a),12,hasUpdate(a)?0xFFF472B6:0xFF9AA3C0));
        row.addView(mid,ml);
        String label=actionLabel(a);
        if(preset==0){
            row.addView(tv("›",20,0xFF8B93B8));
        }else if(label.equals("Open")){
            TextView p=pill("✓ Up to date",0xFF111827,0xFF111827,0xFF9AA3C0);
            GradientDrawable gd=(GradientDrawable)p.getBackground();
            gd.setStroke(1,0xFF2A3350);row.addView(p);
            p.setClickable(true);p.setOnClickListener(v->showSheet(a));
        }else{
            boolean sent=label.equals("Sent");
            TextView p=sent?pill(label,0xFF23202E,0xFF23202E,0xFF8B93B8)
                :preset==2?pill(label,0xFF1D4ED8,0xFF2563EB,0xFFFFFFFF)
                :preset==3?pill(label,0xFFA21CAF,0xFFEC4899,0xFFFFFFFF)
                :pill(label,0xFF0B2530,0xFF0B2530,0xFF67E8F9);
            if(preset==1||sent)((GradientDrawable)p.getBackground()).setStroke(1,sent?0xFF3A3648:0xFF155E75);
            if(sent)p.setAlpha(0.55f);
            else{p.setClickable(true);p.setOnClickListener(v->appAction(a));}
            row.addView(p);}
        row.setClickable(true);row.setOnClickListener(v->showSheet(a));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0,0,0,preset==2?dp(8):0);row.setLayoutParams(lp);
        return row;}

    // ---------- 1 · Game Shelf (default) ----------
    void renderGameShelf(){
        int up=updateCount();
        if(bannerTakeover()){homeBannerHeader(up);renderShelfBody(up);return;}
        LinearLayout top=new LinearLayout(this);top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(hubIconView(46));
        LinearLayout greet=new LinearLayout(this);greet.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams gl=new LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.WRAP_CONTENT,1);gl.setMargins(dp(12),0,0,0);
        greet.addView(tv(greeting(),12,0xFFB8ADD1));
        greet.addView(tv("Sleek Hub",18,0xFFF5F0FF));
        top.addView(greet,gl);
        View searchBtn=circleBtn("⌕",false,()->{
            if(searchBoxRef!=null)searchBoxRef.setVisibility(
                searchBoxRef.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE);});
        top.addView(searchBtn);
        View bell=circleBtn("\uD83D\uDD14",up>0,()->refresh(true));
        LinearLayout.LayoutParams bl=(LinearLayout.LayoutParams)bell.getLayoutParams();
        bl.setMargins(dp(10),0,0,0);top.addView(bell);
        content.addView(top);
        // Hero: animated aurora banner, floating app tiles, Update All.
        FrameLayout hero=new FrameLayout(this);
        AnimView aurora=new AnimView(this,0);animViews.add(aurora);
        hero.addView(aurora,new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));
        LinearLayout hc=new LinearLayout(this);hc.setOrientation(LinearLayout.VERTICAL);
        hc.setPadding(dp(18),dp(16),dp(120),dp(16));
        TextView tag=pill(up>0?"✦  UPDATES READY":"✦  ALL CAUGHT UP",
            0x664C1D95,0x664C1D95,0xFFE8B7FF);tag.setTextSize(10);
        LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        hc.addView(tag,tl);
        TextView big1=tv(up>0?up+" Update"+(up==1?"":"s"):"Everything",30,0xFFFFFFFF);
        big1.setPadding(0,dp(8),0,0);hc.addView(big1);
        hc.addView(tv(up>0?"Ready":"Up to date",30,0xFFF472B6));
        TextView sub=tv(up>0?"New versions of your\nSleek apps are waiting."
            :"Your Sleek apps are on\nthe latest versions.",13,0xFFE8E2FF);
        sub.setPadding(0,dp(6),0,dp(12));hc.addView(sub);
        TextView all=pill(busy?"Updating…":up>0?"Update All  ↓":"Check again",
            0xFF7C3AED,0xFFEC4899,0xFFFFFFFF);
        all.setTextSize(14);all.setPadding(dp(20),dp(11),dp(20),dp(11));
        all.setClickable(true);
        all.setOnClickListener(v->{if(up>0)updateAll();else refresh(true);});
        hc.addView(all,new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,ViewGroup.LayoutParams.WRAP_CONTENT));
        hero.addView(hc);
        java.util.List<App> shelfApps=sortedApps();
        for(int i=0;i<Math.min(3,shelfApps.size());i++){
            View tile=appIcon(shelfApps.get(i),52,14);
            tile.setRotation(i==0?-8:i==1?5:10);
            FrameLayout.LayoutParams fl=new FrameLayout.LayoutParams(dp(52),dp(52),
                Gravity.BOTTOM|Gravity.RIGHT);
            fl.setMargins(0,0,dp(14+i*34),dp(16+(i%2)*34));
            hero.addView(tile,fl);}
        LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,dp(196));
        hp.setMargins(0,dp(16),0,0);hero.setLayoutParams(hp);
        content.addView(hero);
        renderShelfBody(up);}
    void renderShelfBody(int up){
        LinearLayout searchBox=new LinearLayout(this);searchBox.setOrientation(LinearLayout.VERTICAL);
        searchBox.setVisibility(query.isEmpty()&&!bannerTakeover()?View.GONE:View.VISIBLE);
        searchBoxRef=searchBox;
        LinearLayout shelfBox=new LinearLayout(this);shelfBox.setOrientation(LinearLayout.VERTICAL);
        searchBox.addView(searchPill(()->fillShelf(shelfBox)));
        content.addView(searchBox);
        content.addView(sectionHead("Recently Updated","See all  ›",
            ()->goNav("Library")));
        content.addView(shelfBox);fillShelf(shelfBox);
        content.addView(sectionHead("Categories","Manage  ›",
            ()->{navSel="Profile";tab="Settings";render();}));
        LinearLayout tiles=new LinearLayout(this);tiles.setOrientation(LinearLayout.HORIZONTAL);
        String[] icons={"▦","⧉","⚒","◷"};
        int[][] cols={{0xFF4C1D95,0xFF6D28D9},{0xFF0F766E,0xFF134E4A},
                      {0xFFB45309,0xFF78350F},{0xFFBE185D,0xFF701A3D}};
        for(int i=0;i<4;i++){final String c=CATEGORIES[i];
            LinearLayout tile=new LinearLayout(this);tile.setOrientation(LinearLayout.VERTICAL);
            tile.setPadding(dp(12),dp(12),dp(8),dp(12));
            GradientDrawable gd=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{cols[i][0],cols[i][1]});gd.setCornerRadius(dp(18));
            tile.setBackground(gd);
            tile.addView(tv(icons[i],20,0xFFFFFFFF));
            TextView nm=tv(c,13,0xFFFFFFFF);nm.setPadding(0,dp(8),0,0);tile.addView(nm);
            tile.addView(tv(""+categoryCount(c),12,0xCCFFFFFF));
            tile.setClickable(true);
            tile.setOnClickListener(v->{catFilter=c;goNav("Library");});
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(96),1);
            lp.setMargins(i==0?0:dp(10),0,0,0);tiles.addView(tile,lp);}
        content.addView(tiles);
        content.addView(sectionHead("Up Next","◷ Recent first",null));
        LinearLayout upBox=new LinearLayout(this);upBox.setOrientation(LinearLayout.VERTICAL);
        java.util.List<App> rest=filteredApps();
        int shown=0;
        for(int i=3;i<rest.size()&&shown<6;i++,shown++)upBox.addView(presetRow(rest.get(i),0));
        if(shown==0)for(App a:rest){if(shown++>=3)break;upBox.addView(presetRow(a,0));}
        content.addView(upBox);
    }
    void fillShelf(LinearLayout box){
        box.removeAllViews();
        animViews.removeIf(av->av instanceof AnimView&&((AnimView)av).mode==4);
        HorizontalScrollView hs=new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
        java.util.List<App> list=filteredApps();
        if(list.isEmpty()){box.addView(tv("Nothing matches — try a different search.",14,MUTED));return;}
        for(App a:list){
            LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);
            GradientDrawable gd=new GradientDrawable();gd.setCornerRadius(dp(18));
            gd.setColor(0xFF150B28);gd.setStroke(1,0x22E8B7FF);card.setBackground(gd);
            AnimView art=new AnimView(this,4);art.artSeed=a.pkg.hashCode();animViews.add(art);
            card.addView(art,new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,dp(92)));
            LinearLayout info=new LinearLayout(this);info.setOrientation(LinearLayout.VERTICAL);
            info.setPadding(dp(10),dp(8),dp(10),dp(10));
            LinearLayout nameRow=new LinearLayout(this);nameRow.setOrientation(LinearLayout.HORIZONTAL);
            nameRow.setGravity(Gravity.CENTER_VERTICAL);
            nameRow.addView(appIcon(a,20,6));
            TextView nm=tv(" "+a.name,13,0xFFF5F0FF);nm.setSingleLine(true);
            nameRow.addView(nm);
            info.addView(nameRow);
            info.addView(tv("v"+a.version,11,0xFF9AA3C0));
            LinearLayout btnRow=new LinearLayout(this);btnRow.setOrientation(LinearLayout.HORIZONTAL);
            btnRow.setGravity(Gravity.RIGHT);btnRow.setPadding(0,dp(6),0,0);
            String label=actionLabel(a);
            boolean sent=label.equals("Sent");
            TextView p=sent?pill(label,0xFF23202E,0xFF23202E,0xFF8B93B8)
                :pill(label.equals("Open")?"Open":label,0xFFA21CAF,0xFFEC4899,0xFFFFFFFF);
            p.setTextSize(11);
            if(sent)p.setAlpha(0.55f);
            else{p.setClickable(true);p.setOnClickListener(v->appAction(a));}
            btnRow.addView(p);info.addView(btnRow);
            card.addView(info);
            card.setClickable(true);card.setOnClickListener(v->showSheet(a));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(122),
                ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0,0,dp(12),0);row.addView(card,lp);}
        hs.addView(row);box.addView(hs);
        TextView dots=tv("● ○ ○",10,0xFF8B93B8);dots.setGravity(Gravity.CENTER);
        dots.setPadding(0,dp(8),0,0);box.addView(dots);
    }

    // ---------- 2 · Bento Library ----------
    void renderBento(){
        int up=updateCount();
        if(bannerTakeover())homeBannerHeader(up);
        LinearLayout top=new LinearLayout(this);top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout greet=new LinearLayout(this);greet.setOrientation(LinearLayout.VERTICAL);
        greet.addView(tv(greeting(),13,0xFFB8C4DE));
        greet.addView(tv(up>0?up+" update"+(up==1?"":"s")+" ready.":"Your library, up to date.",
            22,0xFFF5F0FF));
        top.addView(greet,new LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.WRAP_CONTENT,1));
        top.addView(hubIconView(48));
        if(!bannerTakeover())content.addView(top);
        LinearLayout listBox=new LinearLayout(this);listBox.setOrientation(LinearLayout.VERTICAL);
        View sp=searchPill(()->fillBentoRows(listBox));
        LinearLayout.LayoutParams spl=(LinearLayout.LayoutParams)sp.getLayoutParams();
        spl.setMargins(0,dp(16),0,dp(14));content.addView(sp);
        // Bento tiles exactly as concept: Updates / Installed / Verified / Modules
        LinearLayout r1=new LinearLayout(this);r1.setOrientation(LinearLayout.HORIZONTAL);
        r1.addView(bentoTile("⟳",""+up,"Updates","Ready to install",0xFF7C3AED,true,
            ()->goNav("Updates")),bentoLp(0));
        r1.addView(bentoTile("▯",""+installedCount(),"Installed","On this device",
            0xFF22D3EE,false,()->goNav("Library")),bentoLp(dp(12)));
        content.addView(r1);
        LinearLayout r2=new LinearLayout(this);r2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams r2lp=new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        r2lp.setMargins(0,dp(12),0,0);r2.setLayoutParams(r2lp);
        r2.addView(bentoTile("✓",null,"Verified","Safe & checked \u00b7 "+verifiedCount()+" SHA-256",0xFF34D399,false,
            ()->goNav("Library")),bentoLp(0));
        r2.addView(bentoTile("⧉",null,"Modules",""+moduleCount(),0xFFF472B6,false,
            ()->{catFilter="Modules";goNav("Library");}),bentoLp(dp(12)));
        content.addView(r2);
        content.addView(sectionHead("Categories","See all",()->goNav("Library")));
        content.addView(categoryChips(()->fillBentoRows(listBox)));
        content.addView(sectionHead("Recent Updates  ●","Recent first  ⌄",null));
        content.addView(listBox);fillBentoRows(listBox);
    }
    LinearLayout.LayoutParams bentoLp(int left){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(132),1);
        lp.setMargins(left,0,0,0);return lp;}
    View bentoTile(String icon,String big,String title,String sub,int accent,
                   boolean filled,Runnable onTap){
        FrameLayout f=new FrameLayout(this);
        if(filled&&!bannerTakeover()){AnimView aurora=new AnimView(this,0);animViews.add(aurora);
            f.addView(aurora,new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));}
        LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(16),dp(14),dp(14),dp(14));
        GradientDrawable gd=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{alpha(accent,filled?0x55:0x26),0xFF070B14});
        gd.setCornerRadius(dp(22));gd.setStroke(dp(1),alpha(accent,0xAA));
        c.setBackground(gd);
        LinearLayout iconRow=new LinearLayout(this);iconRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView ic=tv(icon,20,accent);iconRow.addView(ic,
            new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1));
        if(filled)iconRow.addView(tv("→",16,0xFFFFFFFF));
        c.addView(iconRow);
        if(big!=null){TextView b=tv(big,30,0xFFFFFFFF);b.setPadding(0,dp(10),0,0);c.addView(b);}
        TextView t=tv(title,16,0xFFF5F0FF);
        t.setPadding(0,big==null?dp(14):dp(2),0,0);c.addView(t);
        if(title.equals("Modules")){
            LinearLayout mr=new LinearLayout(this);mr.setOrientation(LinearLayout.HORIZONTAL);
            mr.setGravity(Gravity.CENTER_VERTICAL);
            mr.addView(tv(sub,20,0xFFFFFFFF));
            TextView np=pill("New",0xFF701A3D,0xFF701A3D,0xFFF9A8D4);np.setTextSize(10);
            LinearLayout.LayoutParams nl=new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,ViewGroup.LayoutParams.WRAP_CONTENT);
            nl.setMargins(dp(10),0,0,0);mr.addView(np,nl);c.addView(mr);
            c.addView(tv("Driver ZIPs",12,0xFF9AA3C0));
        }else{
            c.addView(tv(sub,12,0xFFB8C4DE));
            if(title.equals("Verified"))c.addView(tv("● ● ● ● ● ●",9,0xFF34D399));
        }
        f.addView(c,new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));
        f.setClickable(true);f.setOnClickListener(v->onTap.run());
        return f;}
    void fillBentoRows(LinearLayout box){
        box.removeAllViews();
        java.util.List<App> list=filteredApps();
        if(list.isEmpty()){box.addView(tv("Nothing matches — try a different search or category.",14,MUTED));return;}
        for(App a:list)box.addView(presetRow(a,1));
    }

    // ---------- 3 · Catalog Radar ----------
    void renderRadar(){
        int up=updateCount();
        if(bannerTakeover())homeBannerHeader(up);
        LinearLayout top=new LinearLayout(this);top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(hubIconView(44));
        LinearLayout titles=new LinearLayout(this);titles.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tl=new LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.WRAP_CONTENT,1);tl.setMargins(dp(12),0,0,0);
        titles.addView(tv("Catalog Radar",18,0xFFF5F0FF));
        titles.addView(tv("Sleek Hub",13,0xFF8B93B8));
        top.addView(titles,tl);
        top.addView(circleBtn("\uD83D\uDD14",up>0,()->refresh(true)));
        if(!bannerTakeover())content.addView(top);
        LinearLayout listBox=new LinearLayout(this);listBox.setOrientation(LinearLayout.VERTICAL);
        View sp=searchPill(()->fillRadarRows(listBox));
        LinearLayout.LayoutParams spl=(LinearLayout.LayoutParams)sp.getLayoutParams();
        spl.setMargins(0,dp(16),0,dp(6));content.addView(sp);
        if(!bannerTakeover()){AnimView radar=new AnimView(this,1);animViews.add(radar);
        LinearLayout.LayoutParams rl=new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,dp(300));
        radar.setLayoutParams(rl);content.addView(radar);}
        TextView found=tv(up+" Update"+(up==1?"":"s"),17,0xFFF5F0FF);
        found.setGravity(Gravity.CENTER);content.addView(found);
        TextView foundSub=tv(up>0?"Found":"All up to date",13,0xFF38BDF8);
        foundSub.setGravity(Gravity.CENTER);foundSub.setPadding(0,0,0,dp(16));
        content.addView(foundSub);
        content.addView(categoryChips(()->fillRadarRows(listBox)));
        content.addView(sectionHead("Latest Updates","Recent first  ⌄",null));
        content.addView(listBox);fillRadarRows(listBox);
    }
    void fillRadarRows(LinearLayout box){
        box.removeAllViews();
        java.util.List<App> list=filteredApps();
        if(list.isEmpty()){box.addView(tv("Nothing matches — try a different search or category.",14,MUTED));return;}
        for(App a:list)box.addView(presetRow(a,2));
    }

    // Animated surfaces: 0 aurora hero, 1 radar sweep, 3 background, 4 shelf art.
    // Speed = Animation speed setting, intensity = Animated background
    // intensity, Animate banner off = frozen frame, background Off = clear.
    class AnimView extends View{
        int mode; int artSeed=0;
        AnimView(Context c,int mode){super(c);this.mode=mode;}
        float intensity(){int[] v={45,75,110};
            return v[Math.max(0,Math.min(2,prefs.getInt("bgIntensity",1)))]/100f;}
        int frame(){return prefs.getBoolean("bannerAnim",true)?animFrame:0;}
        protected void onDraw(Canvas cv){super.onDraw(cv);
            int W=getWidth(),H=getHeight();if(W<=0||H<=0)return;
            int f=frame();float inten=intensity();
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            if(mode==3){ // background preset behind everything
                int bg=prefs.getInt("bgAnim",0);
                if(bg==3)return;
                if(bg==1){drawRadar(cv,W,H,f,0.16f*inten,true);return;}
                if(bg==2){drawStars(cv,W,H,f,0.5f*inten);return;}
                drawAurora(cv,W,H,f,0.30f*inten,false);return;}
            if(mode==1){drawRadar(cv,W,H,f,inten,false);return;}
            if(mode==4){drawArt(cv,W,H,f,inten);return;}
            // aurora hero / bento tile
            RectF rect=new RectF(0,0,W,H);float rad=dp(22);
            cv.save();Path clip=new Path();
            clip.addRoundRect(rect,rad,rad,Path.Direction.CW);cv.clipPath(clip);
            p.setShader(new LinearGradient(0,0,W,H,
                new int[]{0xFF160A33,0xFF2A1060,0xFF0B1E3A},null,Shader.TileMode.CLAMP));
            cv.drawRect(0,0,W,H,p);
            drawAurora(cv,W,H,f,inten,true);
            cv.restore();
            p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1);
            p.setColor(0x44E8B7FF);cv.drawRoundRect(new RectF(1,1,W-1,H-1),rad,rad,p);}
        void drawAurora(Canvas cv,int W,int H,int f,float inten,boolean hero){
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            int[][] bands={{0xFF2DD4BF,0xFF22D3EE},{0xFF8B5CF6,0xFFEC4899},
                           {0xFFEC4899,0xFF7C3AED},{0xFF38BDF8,0xFF2DD4BF}};
            for(int b=0;b<bands.length;b++){
                Path path=new Path();
                float baseY=H*(hero?0.16f+b*0.20f:0.08f+b*0.24f);
                float amp=H*0.16f;
                for(int x=0;x<=W;x+=dp(6)){
                    float y=baseY+(float)Math.sin(x*0.008+f*0.045+b*1.7)*amp
                        +(float)Math.sin(x*0.02-f*0.03+b)*amp*0.35f;
                    if(x==0)path.moveTo(x,y);else path.lineTo(x,y);}
                for(int x=W;x>=0;x-=dp(6)){
                    float y=baseY+H*0.30f+(float)Math.sin(x*0.008+f*0.045+b*1.7)*amp;
                    path.lineTo(x,y);}
                path.close();
                int a=(int)(120*inten);
                p.setShader(new LinearGradient(0,baseY-amp,W,baseY+H*0.3f,
                    new int[]{alpha(bands[b][0],a),alpha(bands[b][1],a/3)},
                    null,Shader.TileMode.CLAMP));
                cv.drawPath(path,p);}
            drawStars(cv,W,H,f,0.7f*inten);}
        void drawStars(Canvas cv,int W,int H,int f,float inten){
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            for(int i=0;i<70;i++){
                int hx=Math.floorMod(hash(i,31),Math.max(1,W));
                int hy=Math.floorMod(hash(i,57),Math.max(1,H));
                float tw=0.35f+0.65f*(float)Math.abs(Math.sin(f*0.06+i));
                p.setColor(alpha(0xFFFFFFFF,(int)(170*inten*tw)));
                cv.drawCircle(hx,hy,i%9==0?dp(2):dp(1),p);}}
        void drawRadar(Canvas cv,int W,int H,int f,float inten,boolean faint){
            float cx=W/2f,cy=H/2f;
            float R=Math.min(W,H)*0.46f;
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            if(!faint){p.setShader(new RadialGradient(cx,cy,R*1.25f,
                new int[]{alpha(0xFF1D4ED8,(int)(70*inten)),0x00000000},
                null,Shader.TileMode.CLAMP));
                cv.drawCircle(cx,cy,R*1.25f,p);p.setShader(null);}
            for(int i=1;i<=4;i++){
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1));
                p.setColor(alpha(0xFF38BDF8,(int)((i==4?190:90)*inten)));
                if(i==4)p.setPathEffect(new DashPathEffect(
                    new float[]{dp(3),dp(7)},f*0.6f));
                else p.setPathEffect(null);
                cv.drawCircle(cx,cy,R*i/4f,p);}
            p.setPathEffect(null);
            float sweep=(f*3.2f)%360f;
            if(!faint||true){
                p.setStyle(Paint.Style.FILL);
                p.setShader(new SweepGradient(cx,cy,
                    new int[]{0x00000000,alpha(0xFF38BDF8,(int)(150*inten)),
                              alpha(0xFF7DD3FC,(int)(220*inten)),0x00000000},
                    new float[]{0f,0.72f,0.86f,0.87f}));
                Matrix m=new Matrix();m.preRotate(sweep,cx,cy);
                p.getShader().setLocalMatrix(m);
                cv.save();Path clip=new Path();clip.addCircle(cx,cy,R,Path.Direction.CW);
                cv.clipPath(clip);cv.drawCircle(cx,cy,R,p);cv.restore();
                p.setShader(null);}
            // blips light up as the sweep passes
            for(int i=0;i<9;i++){
                float ang=(float)Math.toRadians(Math.floorMod(hash(i,13),360));
                float rr=R*(0.3f+Math.floorMod(hash(i,29),60)/100f);
                float bx=cx+(float)Math.cos(ang)*rr,by=cy+(float)Math.sin(ang)*rr;
                float deg=(float)Math.toDegrees(ang);if(deg<0)deg+=360;
                float diff=Math.abs(((sweep+31f)%360f)-deg);
                float glow=diff<28?1-diff/28f:0.18f;
                p.setStyle(Paint.Style.FILL);
                p.setColor(alpha(0xFF7DD3FC,(int)(255*inten*glow)));
                cv.drawCircle(bx,by,dp(3),p);}
            if(!faint){
                p.setStyle(Paint.Style.FILL);p.setColor(0xFF0A2A5E);
                cv.drawCircle(cx,cy,dp(34),p);
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(2));
                p.setColor(0xFF38BDF8);cv.drawCircle(cx,cy,dp(34),p);
                p.setColor(alpha(0xFF38BDF8,0x66));cv.drawCircle(cx,cy,dp(42),p);
                Paint chk=new Paint(Paint.ANTI_ALIAS_FLAG);
                chk.setColor(0xFFFFFFFF);chk.setTextSize(dp(30));
                chk.setTextAlign(Paint.Align.CENTER);
                if(poppins!=null)chk.setTypeface(poppins);
                cv.drawText("✓",cx,cy+dp(11),chk);}}
        void drawArt(Canvas cv,int W,int H,int f,float inten){
            int v=Math.floorMod(artSeed,3);
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            RectF rect=new RectF(0,0,W,H);
            cv.save();Path clip=new Path();
            clip.addRoundRect(rect,dp(18),dp(18),Path.Direction.CW);cv.clipPath(clip);
            int[][] grads={{0xFF1B0B3D,0xFF4C1D95},{0xFF2A1060,0xFF7C3AED},
                           {0xFF0B1E3A,0xFF2563EB}};
            p.setShader(new LinearGradient(0,0,W,H,
                new int[]{grads[v][0],grads[v][1]},null,Shader.TileMode.CLAMP));
            cv.drawRect(0,0,W,H,p);p.setShader(null);
            float drift=(f%90)/90f;
            if(v==0){ // planet + ring (concept card 1)
                drawStars(cv,W,H,f,0.8f*inten);
                p.setShader(new RadialGradient(W*0.42f,H*0.62f,W*0.42f,
                    new int[]{0xFFF472B6,0xFF6D28D9,0xFF160A33},null,Shader.TileMode.CLAMP));
                cv.drawCircle(W*0.42f,H*0.66f,W*0.34f,p);p.setShader(null);
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(2));
                p.setColor(alpha(0xFFF9A8D4,(int)(0xAA*inten)));
                cv.save();cv.rotate(-16,W/2f,H*0.62f);
                cv.drawOval(new RectF(W*0.06f,H*0.5f,W*0.94f,H*0.74f),p);cv.restore();}
            else if(v==1){ // soft blobs (concept card 2)
                int[] cols={0xFFEC4899,0xFF8B5CF6,0xFF38BDF8};
                for(int i=0;i<3;i++){
                    float bx=W*(0.25f+i*0.28f)+(float)Math.sin(f*0.04+i*2)*dp(6);
                    float by=H*(0.3f+(i%2)*0.38f)+(float)Math.cos(f*0.03+i)*dp(5);
                    p.setShader(new RadialGradient(bx,by,W*0.34f,
                        new int[]{alpha(cols[i],(int)(0xCC*inten)),0x00000000},null,Shader.TileMode.CLAMP));
                    cv.drawCircle(bx,by,W*0.34f,p);}
                p.setShader(null);}
            else{ // crystals (concept card 3)
                int[] cols={0xFF38BDF8,0xFF818CF8,0xFFEC4899,0xFF2DD4BF};
                for(int i=0;i<5;i++){
                    float bx=W*(0.14f+i*0.19f);
                    float bh=H*(0.42f+Math.floorMod(hash(i,artSeed),40)/100f)
                        +(float)Math.sin(f*0.05+i)*dp(2);
                    Path tri=new Path();
                    tri.moveTo(bx,H);tri.lineTo(bx+W*0.09f,H-bh);tri.lineTo(bx+W*0.18f,H);
                    tri.close();
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(alpha(cols[i%4],(int)(0xB8*inten)));cv.drawPath(tri,p);}}
            cv.restore();}
    }

    // ---- Customization settings (every control wired + instant) ----
    LinearLayout chipGrid(String[] labels,int selected,java.util.function.IntConsumer onPick){
        LinearLayout grid=new LinearLayout(this);grid.setOrientation(LinearLayout.VERTICAL);
        for(int i=0;i<labels.length;i+=2){
            LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
            for(int j=i;j<Math.min(i+2,labels.length);j++){
                final int idx=j;
                Button b=btn(labels[j],idx==selected);b.setTextSize(13);
                b.setOnClickListener(v->onPick.accept(idx));
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1);
                lp.setMargins(j==i?0:dp(8),dp(4),0,dp(4));row.addView(b,lp);}
            grid.addView(row);}
        return grid;}
    LinearLayout segmented(String label,String[] opts,int selected,java.util.function.IntConsumer onPick){
        LinearLayout wrap=new LinearLayout(this);wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(0,dp(8),0,dp(4));
        wrap.addView(tv(label,15,TEXT));
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0,dp(6),0,0);
        for(int i=0;i<opts.length;i++){final int idx=i;
            Button b=btn(opts[i],idx==selected);b.setTextSize(13);
            b.setOnClickListener(v->onPick.accept(idx));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1);
            lp.setMargins(i==0?0:dp(8),0,0,0);row.addView(b,lp);}
        wrap.addView(row);return wrap;}
    LinearLayout switchRowCb(String label,String key,boolean def,Runnable after){
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(0,dp(6),0,dp(6));
        row.addView(tv(label,15,TEXT),new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1));
        Switch sw=new Switch(this);sw.setChecked(prefs.getBoolean(key,def));
        sw.setOnCheckedChangeListener((v,checked)->{prefs.edit().putBoolean(key,checked).apply();
            if(after!=null)after.run();});
        row.addView(sw);return row;}
    void renderAppearance(){
        LinearLayout pc=card();
        pc.addView(tv("\u25A6  Layout preset",16,TEXT));
        TextView ph2=tv("Full dev-made layouts, not recolors. Applies live; your other settings stay.",13,MUTED);
        ph2.setPadding(0,dp(4),0,dp(8));pc.addView(ph2);
        pc.addView(chipGrid(new String[]{"Game Shelf","Bento Library","Catalog Radar"},
            layoutPreset(),
            idx->{prefs.edit().putInt("layoutPreset",idx).apply();
                renderKeepScroll();}));
        TextView pd=tv(layoutPreset()==0
            ?"Game Shelf: aurora hero, artwork shelves, category tiles, floating dock."
            :layoutPreset()==1
            ?"Bento Library: glowing bento tiles, search on top, recent rows, no dock."
            :"Catalog Radar: radar sweep update check, category chips, inline Update pills, tab bar.",
            13,MUTED);
        pd.setPadding(0,dp(8),0,0);pc.addView(pd);
        pc.addView(segmented("Animated background",
            new String[]{"Aurora","Radar","Stars","Off"},
            Math.max(0,Math.min(3,prefs.getInt("bgAnim",0))),
            idx->{prefs.edit().putInt("bgAnim",idx).apply();renderKeepScroll();}));
        pc.addView(segmented("Background intensity",
            new String[]{"Low","Calm","Bright"},
            Math.max(0,Math.min(2,prefs.getInt("bgIntensity",1))),
            idx->{prefs.edit().putInt("bgIntensity",idx).apply();renderKeepScroll();}));
        TextView animHint=tv("Animation on/off + speed live with the ASCII banner below — one set of controls.",12,MUTED);
        animHint.setPadding(0,dp(8),0,0);pc.addView(animHint);
        Button reset=btn("Reset appearance to defaults",false);
        reset.setOnClickListener(v->{
            prefs.edit().remove("layoutPreset").remove("bgAnim").remove("bgIntensity")
                .remove("bannerSpeed").remove("bannerAnim").remove("theme").remove("fade")
                .remove("corners").remove("cardStyle").remove("compact")
                .remove("banner").remove("bannerOn").remove("bannerAll").remove("bannerSize").remove("splash").apply();
            applyTheme();navSel="Home";tab="Home";toast("Appearance reset — Game Shelf default");render();});
        LinearLayout.LayoutParams rlp=new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.setMargins(0,dp(10),0,0);reset.setLayoutParams(rlp);pc.addView(reset);
        LinearLayout c=card();
        c.addView(tv("\u25D0  Theme + cards",16,TEXT));
        TextView th=tv("Theme — Monet follows your wallpaper",13,MUTED);
        th.setPadding(0,dp(4),0,dp(6));c.addView(th);
        String[] themeNames=new String[THEMES.length];
        for(int i=0;i<THEMES.length;i++)themeNames[i]=THEMES[i][0];
        c.addView(chipGrid(themeNames,Math.max(0,Math.min(THEMES.length-1,prefs.getInt("theme",0))),
            idx->{prefs.edit().putInt("theme",idx).apply();applyTheme();renderKeepScroll();}));
        TextView fh=tv("Color fade — buttons, dock + banner",13,MUTED);
        fh.setPadding(0,dp(10),0,dp(6));c.addView(fh);
        // fade chips preview their own gradient
        LinearLayout fgrid=new LinearLayout(this);fgrid.setOrientation(LinearLayout.VERTICAL);
        for(int i=0;i<FADES.length;i+=2){
            LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
            for(int j=i;j<Math.min(i+2,FADES.length);j++){final int idx=j;
                Button b=btn(FADES[j]+(idx==fadeMode()?" ✓":""),false);b.setTextSize(13);
                int[] fs=fadeSet(idx,PINK,VIOLET,monetCols);
                GradientDrawable gd=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{fs[0],fs[1]});gd.setCornerRadius(dp(20));
                if(idx==fadeMode())gd.setStroke(dp(2),0xFFFFFFFF);
                b.setBackground(gd);b.setTextColor(0xFFFFFFFF);
                b.setOnClickListener(v->{prefs.edit().putInt("fade",idx).apply();renderKeepScroll();});
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1);
                lp.setMargins(j==i?0:dp(8),dp(4),0,dp(4));row.addView(b,lp);}
            fgrid.addView(row);}
        c.addView(fgrid);
        String monetInfo=monetPrimary!=0
            ?"Wallpaper color detected: #"+String.format("%06X",monetPrimary&0xFFFFFF)
                +" — pick the Monet theme or Monet fade to use it."
            :"No wallpaper colors reported — Monet falls back to Sleek colors.";
        TextView mi=tv(monetInfo,13,MUTED);mi.setPadding(0,dp(10),0,dp(8));c.addView(mi);
        Button reread=btn("Re-read wallpaper colors",false);
        reread.setOnClickListener(v->{applyTheme();toast(monetPrimary!=0
            ?"Wallpaper #"+String.format("%06X",monetPrimary&0xFFFFFF):"No wallpaper colors found");
            renderKeepScroll();});
        c.addView(reread);
        c.addView(segmented("Card corners",new String[]{"Sharp","Sleek","Round"},
            Math.max(0,Math.min(2,prefs.getInt("corners",1))),
            idx->{prefs.edit().putInt("corners",idx).apply();renderKeepScroll();}));
        c.addView(segmented("Card style",new String[]{"Glass","Flat","Outline"},
            Math.max(0,Math.min(2,prefs.getInt("cardStyle",0))),
            idx->{prefs.edit().putInt("cardStyle",idx).apply();renderKeepScroll();}));
        c.addView(switchRowCb("Compact layout","compact",false,this::renderKeepScroll));

        LinearLayout bc=card();
        bc.addView(tv(">\u2588  Animated ASCII banner",16,TEXT));
        TextView bh=tv("Omarchy-style terminal art, colored by your theme / fade / Monet.",13,MUTED);
        bh.setPadding(0,dp(4),0,dp(10));bc.addView(bh);
        if(bannerTakeover()){
            TextView live=tv("Banner is live at the top of every tab — it replaces the header/hero there and pauses the animated background so it displays clean. No duplicate preview here.",13,MUTED);
            live.setPadding(0,0,0,dp(4));bc.addView(live);
        }else if(prefs.getBoolean("bannerOn",true)){
            BannerView preview=new BannerView(this);
            bc.addView(preview,new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT));
            if(bannerView==null)bannerView=preview; // settings preview animates too
        }else{
            TextView off=tv("ASCII banner is off \u2014 turn on Show ASCII banner below.",13,MUTED);
            off.setPadding(0,0,0,dp(4));bc.addView(off);}
        TextView ph=tv("Preset",13,MUTED);ph.setPadding(0,dp(12),0,dp(6));bc.addView(ph);
        bc.addView(chipGrid(BANNERS,Math.max(0,Math.min(BANNERS.length-1,prefs.getInt("banner",0))),
            idx->{prefs.edit().putInt("banner",idx).apply();renderKeepScroll();}));
        bc.addView(switchRowCb("Show ASCII banner","bannerOn",true,this::renderKeepScroll));
        bc.addView(switchRow("BBS Haunt splash on fresh open","splash",true));
        TextView splashHint=tv("Quick ASCII Phantom-ghost splash with random loading lines. Fresh/cold open only \u2014 never when you tab out and back in. Tap it to skip.",12,MUTED);
        splashHint.setPadding(0,0,0,dp(4));bc.addView(splashHint);
        bc.addView(switchRowCb("Animate banner + background","bannerAnim",true,this::renderKeepScroll));
        bc.addView(switchRowCb("Banner on every tab (replaces header/hero)","bannerAll",false,this::renderKeepScroll));
        TextView takeoverHint=tv("On: the banner takes the header/hero spot on Home, Library, Updates + Settings, and the animated background pauses behind it.",12,MUTED);
        takeoverHint.setPadding(0,0,0,dp(4));bc.addView(takeoverHint);
        bc.addView(segmented("ASCII banner size",new String[]{"Small","Medium","Large"},
            Math.max(0,Math.min(2,prefs.getInt("bannerSize",1))),
            idx->{prefs.edit().putInt("bannerSize",idx).apply();renderKeepScroll();}));
        bc.addView(segmented("Animation speed",new String[]{"Slow","Normal","Fast"},
            Math.max(0,Math.min(2,prefs.getInt("bannerSpeed",1))),
            idx->{prefs.edit().putInt("bannerSpeed",idx).apply();renderKeepScroll();}));
    }

    LinearLayout switchRow(String label,String key,boolean def){
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(0,dp(6),0,dp(6));
        row.addView(tv(label,15,TEXT),new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1));
        Switch sw=new Switch(this);sw.setChecked(prefs.getBoolean(key,def));
        sw.setOnCheckedChangeListener((v,checked)->prefs.edit().putBoolean(key,checked).apply());
        row.addView(sw);return row;}
}
