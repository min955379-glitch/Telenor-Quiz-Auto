package com.ibrahim.telenorquizauto;
import android.app.*;import android.content.*;import android.graphics.*;import android.graphics.drawable.*;import android.net.Uri;import android.os.*;import android.provider.Settings;import android.view.*;import android.widget.*;import org.json.*;import java.io.*;import java.net.*;import java.security.MessageDigest;import java.util.*;
public class MainActivity extends Activity{
 boolean dark; TextView status,logView; EditText manual;
 protected void onCreate(Bundle b){super.onCreate(b);dark=Store.p(this).getBoolean("dark",true);build();}
 protected void onResume(){super.onResume();refresh();}
 GradientDrawable bg(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(r);return d;}
 TextView tv(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
 Button btn(String s,int bgc,int tc){Button x=new Button(this);x.setText(s);x.setTextSize(18);x.setTextColor(tc);x.setBackground(bg(bgc,36));x.setMinHeight(150);return x;}
 void build(){
  int bgc=dark?0xFF0E1626:0xFFF7F2E7, card=dark?0xFF182238:0xFFFFFFFF, text=dark?0xFFE8E6E1:0xFF1F2328, mut=dark?0xFF9AA0A6:0xFF6B6F73, acc=0xFFD9972B;
  ScrollView sv=new ScrollView(this);sv.setBackgroundColor(bgc);
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(48,56,48,56);sv.addView(root);
  LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
  TextView title=tv("Telenor Quiz Auto",28,text,true);top.addView(title,new LinearLayout.LayoutParams(0,-2,1));
  Button theme=btn(dark?"☀":"☾",card,text);theme.setMinHeight(110);theme.setOnClickListener(v->{dark=!dark;Store.p(this).edit().putBoolean("dark",dark).apply();build();});
  top.addView(theme,new LinearLayout.LayoutParams(130,130));root.addView(top);
  root.addView(tv("Daily free MB quiz. Simple Start / Stop.",15,mut,false));
  status=tv("",16,text,false);status.setPadding(36,32,36,32);status.setBackground(bg(card,36));
  LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=36;root.addView(status,lp);
  Button start=btn("▶  START",acc,0xFF1B1F23);lp=new LinearLayout.LayoutParams(-1,170);lp.topMargin=36;root.addView(start,lp);
  Button stop=btn("■  STOP",dark?0xFF5B6470:0xFF8A8F94,0xFFFFFFFF);lp=new LinearLayout.LayoutParams(-1,150);lp.topMargin=24;root.addView(stop,lp);
  start.setOnClickListener(v->startQuiz()); stop.setOnClickListener(v->{Store.setActive(this,false);Store.log(this,"Stopped by you");refresh();toast("Stopped");});
  TextView guide=tv("SETTINGS GUIDE\n\n1) Tap Accessibility Settings below.\n2) Installed apps → Telenor Quiz Auto → Turn ON → Allow.\n3) Come back. Tap START.\n4) App loads today answers, brings My Telenor to front, backs safely to Home/Rewards Zone if any other screen was open, then Rewards Zone → Free MBs (collect if available, never Buy/Recharge) → back → Play & Win → quiz, clicks correct answers + Next, Claim, back home, auto STOP.\n\nDIRECT MODE: START directly opens My Telenor. Accessibility does the clicks. No root, no password, no OTP, no captcha bypass. If login/OTP/payment screen comes, app stops — do that yourself.\n\nIf answers do not load, paste 5 answers below (one per line), then START.",15,text,false);
  guide.setPadding(36,32,36,32);guide.setBackground(bg(card,36));lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=36;root.addView(guide,lp);
  Button a11y=btn("Accessibility Settings",card,text);lp=new LinearLayout.LayoutParams(-1,140);lp.topMargin=24;root.addView(a11y,lp);
  a11y.setOnClickListener(v->{try{startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));}catch(Exception e){toast("Open Settings → Accessibility yourself");}});
  manual=new EditText(this);manual.setHint("Manual answers fallback\nQ1 answer\nQ2 answer\n...");manual.setTextColor(text);manual.setHintTextColor(mut);manual.setBackground(bg(card,36));manual.setPadding(36,28,36,28);manual.setMinLines(5);
  manual.setText(Store.p(this).getString("manual",""));lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=24;root.addView(manual,lp);
  Button upd=btn("Check for update",card,text);lp=new LinearLayout.LayoutParams(-1,130);lp.topMargin=24;root.addView(upd,lp);
  upd.setOnClickListener(v->checkUpdate());
  Button copy=btn("Copy debug report",card,text);lp=new LinearLayout.LayoutParams(-1,130);lp.topMargin=24;root.addView(copy,lp);
  copy.setOnClickListener(v->{ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);cm.setPrimaryClip(ClipData.newPlainText("debug",debug()));toast("Debug report copied");});
  logView=tv("",13,mut,false);lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=32;root.addView(logView,lp);
  root.addView(tv("Version 1.4 • Accessibility reads only My Telenor quiz screen. No data collected.",12,mut,false));
  setContentView(sv);refresh();
 }
 String debug(){return "Telenor Quiz Auto 1.3\nActive: "+Store.active(this)+"\nAccessibility: "+Store.p(this).getBoolean("a11y",false)+"\nAnswers date: "+Store.p(this).getString("answers_date","-")+" count "+Store.answers(this).length()+"\nLog:\n"+Store.p(this).getString("log","")+"\nLast screen:\n"+Store.p(this).getString("last_screen","");}
 void refresh(){if(status==null)return;status.setText((Store.active(this)?"● RUNNING":"○ STOPPED")+"\nAccessibility: "+(Store.p(this).getBoolean("a11y",false)?"ON":"OFF — turn ON in guide")+"\nClaimed today: "+(Store.claimedToday(this,"quiz_claimed_date")?"Yes — Already claimed":Store.claimedToday(this,"free_mbs_claimed_date")?"Free MBs claimed":"Not yet")+"\nToday answers: "+Store.answers(this).length()+" ("+Store.p(this).getString("answers_date","not loaded")+")");logView.setText(Store.p(this).getString("log",""));}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 void startQuiz(){
  Store.p(this).edit().putString("manual",manual.getText().toString()).apply();
  toast("Loading today answers…");
  new Thread(()->{
   boolean ok=false;String msg="";
   try{JSONArray a=fetchAnswers();if(a.length()>=1){Store.saveAnswers(this,a);ok=true;msg="Loaded "+a.length()+" answers";}}catch(Exception e){msg="Answer load failed: "+e.getMessage();}
   if(!ok){try{List<String>m=QuizLogic.parseManual(manual.getText().toString());if(!m.isEmpty()){JSONArray a=new JSONArray();for(String s:m){JSONObject o=new JSONObject();o.put("question_text","");o.put("correct_text",s);a.put(o);}Store.saveAnswers(this,a);ok=true;msg="Using "+m.size()+" manual answers";}}catch(Exception e){msg="Manual answers error";}}
   final boolean fok=ok;final String fmsg=msg;
   runOnUiThread(()->{Store.log(this,fmsg);if(!fok){toast(fmsg+"\nPaste manual answers below.");refresh();return;}
    Store.setActive(this,true);refresh();
    Intent i=getPackageManager().getLaunchIntentForPackage(Config.TELENOR_PACKAGE);
    if(i==null){Store.setActive(this,false);toast("My Telenor app not found. Install it first.");Store.log(this,"My Telenor not installed");refresh();return;}
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);startActivity(i);toast("Started. Do not touch screen.");});
  }).start();
 }
 JSONArray fetchAnswers()throws Exception{
  return fetchFrom(Config.ANSWERS_URL);
 }
 JSONArray fetchFrom(String base)throws Exception{
  HttpURLConnection c=(HttpURLConnection)new URL(base+"?t="+System.currentTimeMillis()).openConnection();c.setConnectTimeout(12000);c.setReadTimeout(12000);c.setRequestProperty("Cache-Control","no-cache");
  if(c.getResponseCode()!=200)throw new IOException("Answers server HTTP "+c.getResponseCode());
  JSONObject j=new JSONObject(read(c.getInputStream()));
  if(!Store.today().equals(j.optString("date")))throw new IOException("Today answers not uploaded yet ("+j.optString("date","no date")+")");
  JSONArray a=j.getJSONArray("answers");if(a.length()<1)throw new IOException("No answers today");return a;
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
