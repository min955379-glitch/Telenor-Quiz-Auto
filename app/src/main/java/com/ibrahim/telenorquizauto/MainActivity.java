package com.ibrahim.telenorquizauto;
import android.app.*;import android.content.*;import android.graphics.*;import android.graphics.drawable.*;import android.net.Uri;import android.os.*;import android.provider.Settings;import android.util.TypedValue;import android.view.*;import android.widget.*;import org.json.*;import java.io.*;import java.net.*;import java.security.MessageDigest;import java.util.*;
public class MainActivity extends Activity{
 boolean dark; TextView status,logView; EditText manual; Button modeAcc,modeShizuku;
 protected void onCreate(Bundle b){super.onCreate(b);dark=Store.p(this).getBoolean("dark",true);build();maybeAutostart(getIntent());}
 protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);maybeAutostart(i);}
 protected void onResume(){super.onResume();refresh();}
 void maybeAutostart(Intent i){
  if(i!=null&&i.getBooleanExtra("autostart",false)){i.removeExtra("autostart");startQuiz();}
 }
 // All sizes in dp (responsive), never raw px.
 int dp(float v){return (int)TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,v,getResources().getDisplayMetrics());}
 GradientDrawable bg(int c,float rDp){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(rDp));return d;}
 TextView tv(String s,int sizeSp,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(sizeSp);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
 Button btn(String s,int bgc,int tc){Button x=new Button(this);x.setText(s);x.setTextSize(16);x.setTextColor(tc);x.setBackground(bg(bgc,14));x.setMinHeight(dp(52));x.setPadding(dp(12),dp(8),dp(12),dp(8));return x;}
 LinearLayout.LayoutParams lp(int w,int h,int topDp){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(w,h);p.topMargin=dp(topDp);return p;}
 void build(){
  // Private DNS style: navy / gold / cream, light + dark. No green.
  int bgc=dark?0xFF0E1626:0xFFF7F2E7, card=dark?0xFF182238:0xFFFFFFFF,
      text=dark?0xFFF7F2E7:0xFF16233C, mut=dark?0xFFB9B2A2:0xFF5F6B7E, acc=0xFFD9972B;
  ScrollView sv=new ScrollView(this);sv.setBackgroundColor(bgc);sv.setFillViewport(true);
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
  root.setPadding(dp(20),dp(24),dp(20),dp(24));sv.addView(root);
  LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
  top.addView(tv("Telenor Quiz Auto",26,text,true),new LinearLayout.LayoutParams(0,-2,1));
  Button theme=btn(dark?"☀ Light":"☾ Dark",card,text);
  theme.setOnClickListener(v->{dark=!dark;Store.p(this).edit().putBoolean("dark",dark).apply();build();});
  top.addView(theme,new LinearLayout.LayoutParams(dp(96),dp(48)));root.addView(top);
  root.addView(tv("Daily free MB quiz. Simple Start / Stop. Version "+Config.VERSION_NAME,14,mut,false));
  status=tv("",15,text,false);status.setPadding(dp(16),dp(14),dp(16),dp(14));status.setBackground(bg(card,14));
  root.addView(status,lp(-1,-2,16));
  // Mode selector: Accessibility (works) + Direct / Shizuku (honest limit).
  root.addView(tv("MODE",13,mut,true),lp(-1,-2,18));
  LinearLayout modes=new LinearLayout(this);modes.setOrientation(LinearLayout.HORIZONTAL);
  modeAcc=btn("Accessibility",card,text);modeShizuku=btn("Direct (Shizuku)",card,text);
  LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(0,dp(52),1);
  modes.addView(modeAcc,mp);
  mp=new LinearLayout.LayoutParams(0,dp(52),1);mp.leftMargin=dp(10);modes.addView(modeShizuku,mp);
  root.addView(modes,lp(-1,-2,8));
  modeAcc.setOnClickListener(v->{Store.setMode(this,Config.MODE_ACCESSIBILITY);refresh();});
  modeShizuku.setOnClickListener(v->{Store.setMode(this,Config.MODE_SHIZUKU);refresh();toast("Direct mode: see Shizuku note in guide");});
  Button start=btn("▶  START",acc,0xFF1B1F23);root.addView(start,lp(-1,dp(60),18));
  Button stop=btn("■  STOP",dark?0xFF5B6470:0xFF8A8F94,0xFFFFFFFF);root.addView(stop,lp(-1,dp(54),10));
  start.setOnClickListener(v->startQuiz());
  stop.setOnClickListener(v->{Store.setActive(this,false);Store.log(this,"Stopped by you");refresh();toast("Stopped");});
  TextView guide=tv("SETTINGS GUIDE\n\n"
   +"ACCESSIBILITY MODE (recommended)\n"
   +"1) Tap Accessibility Settings below.\n"
   +"2) Installed apps → Telenor Quiz Auto → Turn ON → Allow.\n"
   +"3) Come back. Tap START. START checks Accessibility is really ON first.\n"
   +"4) App loads today answers (up to 10), brings My Telenor to front, backs safely to Home/Rewards Zone if any other screen was open, then Rewards Zone → Free MBs (collect if available, never Buy/Recharge, never ad CLAIM NOW) → back → Play & Win → quiz. Each question is matched to today answers by question text; if unsure, app stops instead of guessing. Claim is marked only on a win/already-claimed proof screen. Then back home, auto STOP.\n\n"
   +"DIRECT (SHIZUKU) MODE — honest limit\n"
   +"This build detects Shizuku install + permission and guides you, but it has no Shizuku API library, so it cannot inject taps into My Telenor. START in Direct mode will tell you this and ask before switching to Accessibility. It never pretends to run and never switches silently.\n\n"
   +"No root, no password, no OTP, no captcha bypass. If login/OTP/payment screen comes, app stops — do that yourself.\n\n"
   +"Widget: long-press home screen → Widgets → Telenor Quiz Auto. Small Start/Stop widget, resizable.\n\n"
   +"If answers do not load, paste up to 10 answers below (one per line), then START.",14,text,false);
  guide.setPadding(dp(16),dp(14),dp(16),dp(14));guide.setBackground(bg(card,14));
  root.addView(guide,lp(-1,-2,16));
  Button a11y=btn("Accessibility Settings",card,text);root.addView(a11y,lp(-1,dp(52),12));
  a11y.setOnClickListener(v->{try{startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));}catch(Exception e){toast("Open Settings → Accessibility yourself");}});
  Button shizuku=btn("Open Shizuku / guidance",card,text);root.addView(shizuku,lp(-1,dp(52),10));
  shizuku.setOnClickListener(v->shizukuGuidance());
  manual=new EditText(this);manual.setHint("Manual answers fallback (up to 10)\nQ1 answer\nQ2 answer\n...");
  manual.setTextColor(text);manual.setHintTextColor(mut);manual.setBackground(bg(card,14));
  manual.setPadding(dp(16),dp(12),dp(16),dp(12));manual.setMinLines(5);
  manual.setText(Store.p(this).getString("manual",""));root.addView(manual,lp(-1,-2,12));
  Button upd=btn("Check for update",card,text);root.addView(upd,lp(-1,dp(52),12));
  upd.setOnClickListener(v->checkUpdate());
  Button copy=btn("Copy debug report",card,text);root.addView(copy,lp(-1,dp(52),10));
  copy.setOnClickListener(v->{ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);cm.setPrimaryClip(ClipData.newPlainText("debug",debug()));toast("Debug report copied");});
  logView=tv("",12,mut,false);root.addView(logView,lp(-1,-2,16));
  root.addView(tv("Version "+Config.VERSION_NAME+" ("+Config.VERSION_CODE+") • Accessibility reads only My Telenor quiz screen. No data collected.",12,mut,false),lp(-1,-2,10));
  setContentView(sv);refresh();
 }
 String debug(){return "Telenor Quiz Auto "+Config.VERSION_NAME+" ("+Config.VERSION_CODE+")\nActive: "+Store.active(this)
  +"\nMode: "+Store.mode(this)
  +"\nAccessibility really ON (Settings.Secure): "+A11yCheck.reallyOn(this)
  +"\n"+ShizukuCheck.stateText(this)
  +"\nAnswers date: "+Store.p(this).getString("answers_date","-")+" count "+Store.answers(this).length()
  +"\nLog:\n"+Store.p(this).getString("log","")+"\nLast screen:\n"+Store.p(this).getString("last_screen","");}
 void refresh(){
  if(status==null)return;
  boolean accMode=Config.MODE_ACCESSIBILITY.equals(Store.mode(this));
  int acc=0xFFD9972B,card=dark?0xFF182238:0xFFFFFFFF,text=dark?0xFFF7F2E7:0xFF16233C;
  if(modeAcc!=null){modeAcc.setBackground(bg(accMode?acc:card,14));modeAcc.setTextColor(accMode?0xFF1B1F23:text);}
  if(modeShizuku!=null){modeShizuku.setBackground(bg(accMode?card:acc,14));modeShizuku.setTextColor(accMode?text:0xFF1B1F23);}
  status.setText((Store.active(this)?"● RUNNING":"○ STOPPED")
   +"\nMode: "+(accMode?"Accessibility":"Direct (Shizuku)")
   +"\nAccessibility: "+(A11yCheck.reallyOn(this)?"ON":"OFF — turn ON in guide")
   +"\n"+ShizukuCheck.stateText(this)
   +"\nClaimed today: "+(Store.claimedToday(this,"quiz_claimed_date")?"Yes — Already claimed":Store.claimedToday(this,"free_mbs_claimed_date")?"Free MBs claimed":"Not yet")
   +"\nToday answers: "+Store.answers(this).length()+" ("+Store.p(this).getString("answers_date","not loaded")+")");
  logView.setText(Store.p(this).getString("log",""));
  try{QuizWidget.updateAll(this);}catch(Exception ignored){}
 }
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 void useAccessibilityMode(){
  Store.setMode(this,Config.MODE_ACCESSIBILITY);refresh();
  if(!A11yCheck.reallyOn(this)){
   toast("Accessibility is OFF. Turn it ON, then tap START.");
   try{startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));}catch(Exception ignored){}
  }else toast("Accessibility mode selected. Tap START.");
 }
 void shizukuGuidance(){
  int st=ShizukuCheck.state(this);
  String msg;
  if(st==0)msg="Shizuku is not installed on this phone.\n\nDirect mode needs the Shizuku app, started and running. Even then, this build has no Shizuku API library, so it cannot inject taps into My Telenor.\n\nUse Accessibility mode — it does the full quiz.";
  else if(st==1)msg="Shizuku is installed, but permission is not granted to this app.\n\n1) Open Shizuku and start it (wireless debugging / root, as Shizuku shows).\n2) Tap Request permission below and allow.\n\nHonest limit: even with permission, this build has no Shizuku API library, so it cannot inject taps into My Telenor. Use Accessibility mode for the quiz.";
  else msg="Shizuku permission is granted.\n\nHonest limit: this build has no Shizuku API library / UserService, so it still cannot inject taps into My Telenor. It will not pretend Direct mode is running.\n\nUse Accessibility mode for the quiz.";
  AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle("Direct (Shizuku) mode").setMessage(msg)
   .setPositiveButton("Use Accessibility",(d,w)->useAccessibilityMode())
   .setNegativeButton("Cancel",null);
  if(st!=0)b.setNeutralButton(st==1?"Request permission":"Open Shizuku",(d,w)->{
   if(st==1){ShizukuCheck.requestPermission(this);if(!ShizukuCheck.openShizuku(this))toast("Open Shizuku yourself and start it first");}
   else if(!ShizukuCheck.openShizuku(this))toast("Could not open Shizuku");
  });
  b.show();
 }
 void startQuiz(){
  Store.p(this).edit().putString("manual",manual.getText().toString()).apply();
  if(Config.MODE_SHIZUKU.equals(Store.mode(this))){
   // Never RUNNING, never silent fallback: explain and ask.
   Store.log(this,"Direct (Shizuku) START: "+ShizukuCheck.stateText(this)+" — not running, asking user");
   shizukuGuidance();refresh();return;
  }
  if(!A11yCheck.reallyOn(this)){
   Store.setActive(this,false);
   Store.log(this,"START blocked: Accessibility is really OFF (Settings.Secure check)");
   new AlertDialog.Builder(this).setTitle("Accessibility is OFF")
    .setMessage("Telenor Quiz Auto Accessibility is not ON, so START cannot run.\n\nInstalled apps → Telenor Quiz Auto → Turn ON → Allow. Then come back and tap START.")
    .setPositiveButton("Open Accessibility Settings",(d,w)->{try{startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));}catch(Exception e){toast("Open Settings → Accessibility yourself");}})
    .setNegativeButton("Cancel",null).show();
   refresh();return;
  }
  toast("Loading today answers…");
  new Thread(()->{
   boolean ok=false;String msg="";
   try{JSONArray a=fetchAnswers();Store.saveAnswers(this,a);ok=true;msg="Loaded "+a.length()+" answers";}
   catch(Exception e){msg="Answer load failed: "+e.getMessage();}
   if(!ok){try{List<String>m=QuizLogic.parseManual(manual.getText().toString());
     if(!m.isEmpty()&&QuizLogic.validAnswerCount(m.size())){JSONArray a=new JSONArray();for(String s:m){JSONObject o=new JSONObject();o.put("question_text","");o.put("correct_text",s);a.put(o);}Store.saveAnswers(this,a);ok=true;msg="Using "+m.size()+" manual answers";}
     else if(m.size()>Config.MAX_ANSWERS)msg="Manual answers: maximum "+Config.MAX_ANSWERS;
    }catch(Exception e){msg="Manual answers error";}}
   final boolean fok=ok;final String fmsg=msg;
   runOnUiThread(()->{Store.log(this,fmsg);if(!fok){toast(fmsg+"\nPaste manual answers below.");refresh();return;}
    if(!A11yCheck.reallyOn(this)){Store.setActive(this,false);toast("Accessibility turned OFF. START cancelled.");refresh();return;}
    Intent i=getPackageManager().getLaunchIntentForPackage(Config.TELENOR_PACKAGE);
    if(i==null){Store.setActive(this,false);toast("My Telenor app not found. Install it first.");Store.log(this,"My Telenor not installed");refresh();return;}
    Store.setActive(this,true);refresh();
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);startActivity(i);toast("Started. Do not touch screen.");});
  }).start();
 }
 JSONArray fetchAnswers()throws Exception{
  HttpURLConnection c=(HttpURLConnection)new URL(Config.ANSWERS_URL+"?t="+System.currentTimeMillis()).openConnection();
  c.setConnectTimeout(12000);c.setReadTimeout(12000);c.setRequestProperty("Cache-Control","no-cache");
  if(c.getResponseCode()!=200)throw new IOException("Answers server HTTP "+c.getResponseCode());
  JSONObject j=new JSONObject(read(c.getInputStream()));
  if(!Store.today().equals(j.optString("date")))throw new IOException("Today answers not uploaded yet ("+j.optString("date","no date")+")");
  JSONArray a=j.getJSONArray("answers");
  if(!QuizLogic.validAnswerCount(a.length()))throw new IOException("Answers must be 1-"+Config.MAX_ANSWERS+", got "+a.length());
  for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);
   if(o==null||o.optString("correct_text").trim().isEmpty())throw new IOException("Answer Q"+(i+1)+" is empty");}
  return a;
 }
 String read(InputStream in)throws Exception{ByteArrayOutputStream o=new ByteArrayOutputStream();byte[]b=new byte[8192];int n;while((n=in.read(b))>0)o.write(b,0,n);return o.toString("UTF-8");}
 void checkUpdate(){toast("Checking update…");new Thread(()->{try{
   HttpURLConnection c=(HttpURLConnection)new URL(Config.UPDATE_URL).openConnection();c.setConnectTimeout(10000);
   if(c.getResponseCode()!=200)throw new IOException("No update server yet");
   JSONObject j=new JSONObject(read(c.getInputStream()));
   if(j.optInt("versionCode",1)<=Config.VERSION_CODE){runOnUiThread(()->toast("Already latest"));return;}
   String apk=j.getString("apkUrl");HttpURLConnection d=(HttpURLConnection)new URL(apk).openConnection();
   File dir=new File(getCacheDir(),"updates");dir.mkdirs();File f=new File(dir,"TelenorQuizAuto.apk");
   try(InputStream in=d.getInputStream();FileOutputStream out=new FileOutputStream(f)){byte[]b=new byte[8192];int n;while((n=in.read(b))>0)out.write(b,0,n);}
   String sha=j.optString("sha256","");if(!sha.isEmpty()&&!sha.equalsIgnoreCase(sha256(f)))throw new IOException("Update file check failed");
   Uri uri=Uri.parse("content://com.ibrahim.telenorquizauto.fileprovider/"+f.getName());
   Intent i=new Intent(Intent.ACTION_VIEW);i.setDataAndType(uri,"application/vnd.android.package-archive");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_ACTIVITY_NEW_TASK);
   runOnUiThread(()->{toast("Press Install yourself");startActivity(i);});
  }catch(Exception e){runOnUiThread(()->toast("Update: "+e.getMessage()));}}).start();}
 String sha256(File f)throws Exception{MessageDigest m=MessageDigest.getInstance("SHA-256");try(InputStream in=new FileInputStream(f)){byte[]b=new byte[8192];int n;while((n=in.read(b))>0)m.update(b,0,n);}StringBuilder s=new StringBuilder();for(byte x:m.digest())s.append(String.format("%02x",x));return s.toString();}
}
