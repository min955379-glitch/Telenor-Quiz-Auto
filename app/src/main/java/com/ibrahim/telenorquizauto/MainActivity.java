package com.ibrahim.telenorquizauto;
import android.app.*;import android.content.*;import android.graphics.*;import android.graphics.drawable.*;import android.net.Uri;import android.os.*;import android.provider.Settings;import android.util.TypedValue;import android.view.*;import android.widget.*;import org.json.*;import java.io.*;import java.net.*;import java.security.MessageDigest;
// v2.1 clean main screen: one Claim button, small claim/answers info,
// setup card only while Accessibility is OFF, everything else in "More".
// Automation logic lives in QuizAccessibilityService.
public class MainActivity extends Activity{
 boolean dark,moreOpen=false;
 volatile boolean answersLoading=false,updateChecking=false,updateDownloading=false;
 long lastUpdateCheck=0; String pendingApk="",pendingSha="",pendingName="",lastUiState="";
 TextView claimInfo,answersInfo,failLine,moreChevron,updateInfo;
 LinearLayout updateCard;
 Button claimBtn,recheckBtn,freeBtn,playBtn;
 LinearLayout setupCard,moreBody;
 EditText manual;
 final Handler poll=new Handler(Looper.getMainLooper());
 final Runnable tick=new Runnable(){public void run(){refresh();poll.postDelayed(this,1000);}};
 protected void onCreate(Bundle b){
  super.onCreate(b);Store.migrate(this);
  dark=Store.p(this).getBoolean("dark",true);build();
  handleSetupIntent(getIntent());
 }
 protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);refresh();handleSetupIntent(i);}
 void handleSetupIntent(Intent i){
  if(i!=null&&i.getBooleanExtra("setup",false)&&!A11yCheck.reallyOn(this)){
   toast("Turn ON Accessibility first — see setup above.");
  }
 }
 protected void onResume(){super.onResume();lastUiState="";refresh();loadAnswersInfo();autoCheckUpdate();poll.removeCallbacks(tick);poll.postDelayed(tick,1000);}
 protected void onPause(){
  super.onPause();poll.removeCallbacks(tick);
  if(manual!=null)Store.p(this).edit().putString("manual",manual.getText().toString()).apply();
 }
 int dp(float v){return (int)TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,v,getResources().getDisplayMetrics());}
 GradientDrawable bg(int c,float rDp){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(rDp));return d;}
 GradientDrawable cardBg(int c,int stroke){GradientDrawable d=bg(c,24);d.setStroke(dp(1),stroke);return d;}
 TextView tv(String s,int sizeSp,int color,boolean bold){
  TextView t=new TextView(this);t.setText(s);t.setTextSize(sizeSp);t.setTextColor(color);
  t.setLineSpacing(dp(3),1f);if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
 Button btn(String s,int bgc,int tc){
  Button x=new Button(this);x.setText(s);x.setTextSize(16);x.setTextColor(tc);
  x.setAllCaps(false);x.setTypeface(Typeface.DEFAULT_BOLD);
  x.setBackground(bg(bgc,20));x.setPadding(dp(16),dp(10),dp(16),dp(10));
  pressEffect(x);return x;}
 void pressEffect(View v){
  v.setOnTouchListener((view,event)->{
   if(event.getAction()==MotionEvent.ACTION_DOWN)view.animate().scaleX(0.98f).scaleY(0.98f).setDuration(90).start();
   else if(event.getAction()==MotionEvent.ACTION_UP||event.getAction()==MotionEvent.ACTION_CANCEL)
    view.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
   return false;});}
 LinearLayout.LayoutParams lp(int w,int h,int topDp){
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(w,h);p.topMargin=dp(topDp);return p;}
 void build(){
  if(manual!=null)Store.p(this).edit().putString("manual",manual.getText().toString()).apply();
  lastUiState="";
  int bgc=dark?0xFF0E1626:0xFFF7F2E7,card=dark?0xFF182238:0xFFFFFFFF,
      stroke=dark?0xFF27334F:0xFFE8DFC9,
      text=dark?0xFFF7F2E7:0xFF16233C,mut=dark?0xFFB9B2A2:0xFF5F6B7E,acc=0xFFD9972B;
  ScrollView sv=new ScrollView(this);sv.setBackgroundColor(bgc);sv.setFillViewport(true);
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
  root.setPadding(dp(22),dp(28),dp(22),dp(28));sv.addView(root);
  // Title + icon-only theme button (vector sun/moon, no text).
  LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
  LinearLayout titles=new LinearLayout(this);titles.setOrientation(LinearLayout.VERTICAL);
  titles.addView(tv("Telenor Quiz Auto",27,text,true));
  titles.addView(tv("Daily free MBs, one tap.",14,mut,false));
  top.addView(titles,new LinearLayout.LayoutParams(0,-2,1));
  ImageButton theme=new ImageButton(this);
  theme.setImageResource(dark?R.drawable.ic_sun:R.drawable.ic_moon);
  theme.setContentDescription(dark?"Switch to light theme":"Switch to dark theme");
  theme.setBackground(bg(card,16));theme.setPadding(dp(12),dp(12),dp(12),dp(12));
  pressEffect(theme);
  theme.setOnClickListener(v->{dark=!dark;Store.p(this).edit().putBoolean("dark",dark).apply();build();});
  top.addView(theme,new LinearLayout.LayoutParams(dp(48),dp(48)));
  root.addView(top);
  // Update banner: auto-check on open, preserved across theme switches.
  updateCard=new LinearLayout(this);updateCard.setOrientation(LinearLayout.VERTICAL);
  updateCard.setPadding(dp(20),dp(16),dp(20),dp(16));updateCard.setBackground(cardBg(card,acc));
  updateCard.setVisibility(pendingApk.isEmpty()?View.GONE:View.VISIBLE);
  updateInfo=tv(pendingApk.isEmpty()?"":"Update "+pendingName+" is available",16,text,true);
  updateCard.addView(updateInfo);
  Button updNow=btn("Install update",acc,0xFF1B1F23);
  updateCard.addView(updNow,lp(-1,dp(54),12));
  updNow.setOnClickListener(v->downloadUpdate());
  root.addView(updateCard,lp(-1,-2,20));
  // Setup card: only while Accessibility is OFF.
  setupCard=new LinearLayout(this);setupCard.setOrientation(LinearLayout.VERTICAL);
  setupCard.setPadding(dp(20),dp(18),dp(20),dp(18));setupCard.setBackground(cardBg(card,stroke));
  setupCard.addView(tv("One-time setup",17,text,true));
  setupCard.addView(tv("Turn ON Accessibility so the app can tap My Telenor for you:\nInstalled apps → Telenor Quiz Auto → Turn ON → Allow.",
   14,mut,false),lp(-1,-2,8));
  Button a11y=btn("Open Accessibility Settings",acc,0xFF1B1F23);
  setupCard.addView(a11y,lp(-1,dp(54),14));
  a11y.setOnClickListener(v->{try{startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));}
   catch(Exception e){toast("Open Settings → Accessibility yourself");}});
  root.addView(setupCard,lp(-1,-2,24));
  // One main button.
  claimBtn=btn("Claim MBs",acc,0xFF1B1F23);claimBtn.setTextSize(19);
  root.addView(claimBtn,lp(-1,dp(66),24));
  claimBtn.setOnClickListener(v->onClaimTap());
  // Re-check: always visible, even when Claimed \u2713. Clears false
  // claimed proof and runs Free MBs + Quiz check/claim again.
  recheckBtn=btn("Re-check",dark?0xFF22304D:0xFFF1E8D2,text);recheckBtn.setTextSize(17);
  root.addView(recheckBtn,lp(-1,dp(56),12));
  recheckBtn.setOnClickListener(v->onRecheckTap());
  // App-only single-part buttons (v2.8): Free MBs runs only Free MBs,
  // Play & Win runs only the quiz. Main Claim / Re-check / widget above
  // and outside the app are unchanged.
  LinearLayout singleRow=new LinearLayout(this);
  freeBtn=btn("Free MBs",dark?0xFF22304D:0xFFF1E8D2,text);freeBtn.setTextSize(16);
  playBtn=btn("Play & Win",dark?0xFF22304D:0xFFF1E8D2,text);playBtn.setTextSize(16);
  LinearLayout.LayoutParams half=new LinearLayout.LayoutParams(0,dp(56),1);
  LinearLayout.LayoutParams halfGap=new LinearLayout.LayoutParams(0,dp(56),1);
  halfGap.leftMargin=dp(12);
  singleRow.addView(freeBtn,half);singleRow.addView(playBtn,halfGap);
  root.addView(singleRow,lp(-1,-2,12));
  freeBtn.setOnClickListener(v->onSingleTap(QuizLogic.MODE_FREE));
  playBtn.setOnClickListener(v->onSingleTap(QuizLogic.MODE_QUIZ));
  failLine=tv("",14,dark?0xFFF0B4A6:0xFFB3261E,false);
  failLine.setGravity(Gravity.CENTER);
  root.addView(failLine,lp(-1,-2,10));
  // Small clean info only: claim status + today's answers.
  LinearLayout info=new LinearLayout(this);info.setOrientation(LinearLayout.VERTICAL);
  info.setPadding(dp(20),dp(16),dp(20),dp(16));info.setBackground(cardBg(card,stroke));
  claimInfo=tv("",15,text,true);info.addView(claimInfo);
  answersInfo=tv("",14,mut,false);info.addView(answersInfo,lp(-1,-2,6));
  root.addView(info,lp(-1,-2,16));
  // More (closed by default, state preserved across theme switches).
  LinearLayout moreCard=new LinearLayout(this);moreCard.setOrientation(LinearLayout.VERTICAL);
  moreCard.setPadding(dp(20),dp(6),dp(20),dp(6));moreCard.setBackground(cardBg(card,stroke));
  LinearLayout moreHead=new LinearLayout(this);moreHead.setGravity(Gravity.CENTER_VERTICAL);
  moreHead.setPadding(0,dp(12),0,dp(12));pressEffect(moreHead);
  moreHead.addView(tv("More",16,text,true),new LinearLayout.LayoutParams(0,-2,1));
  moreChevron=tv(moreOpen?"⌄":"›",22,mut,true);moreHead.addView(moreChevron);
  moreCard.addView(moreHead);
  moreBody=new LinearLayout(this);moreBody.setOrientation(LinearLayout.VERTICAL);
  moreBody.setVisibility(moreOpen?View.VISIBLE:View.GONE);
  manual=new EditText(this);
  manual.setHint("Manual answers (up to 10, one per line)\nQ1 answer\nQ2 answer");
  manual.setTextColor(text);manual.setHintTextColor(mut);manual.setTextSize(15);
  manual.setBackground(bg(dark?0xFF101A2E:0xFFF7F2E7,16));
  manual.setPadding(dp(16),dp(14),dp(16),dp(14));manual.setMinLines(4);
  manual.setText(Store.p(this).getString("manual",""));
  moreBody.addView(manual,lp(-1,-2,6));
  Button upd=btn("Check for update",dark?0xFF22304D:0xFFF1E8D2,text);
  moreBody.addView(upd,lp(-1,dp(54),14));
  upd.setOnClickListener(v->checkUpdate());
  moreBody.addView(tv("Widget: long-press home screen → Widgets → Telenor Quiz Auto.",
   13,mut,false),lp(-1,-2,14));
  moreCard.addView(moreBody);
  moreHead.setOnClickListener(v->{
   moreOpen=!moreOpen;
   moreBody.setVisibility(moreOpen?View.VISIBLE:View.GONE);
   moreChevron.setText(moreOpen?"⌄":"›");});
  root.addView(moreCard,lp(-1,-2,16));
  // Version: long-press copies the debug report (log stays inside the app).
  TextView version=tv("Version "+Config.VERSION_NAME,13,mut,false);
  version.setGravity(Gravity.CENTER);version.setPadding(dp(16),dp(16),dp(16),dp(8));
  version.setOnLongClickListener(v->{
   ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
   cm.setPrimaryClip(ClipData.newPlainText("debug",debug()));
   toast("Debug report copied");return true;});
  root.addView(version,lp(-1,-2,14));
  setContentView(sv);refresh();
 }
 String debug(){android.util.DisplayMetrics dm=getResources().getDisplayMetrics();
  return "Telenor Quiz Auto "+Config.VERSION_NAME+" ("+Config.VERSION_CODE+")"
  +"\nAndroid: "+Build.VERSION.RELEASE+" ("+Build.VERSION.SDK_INT+") "+Build.MANUFACTURER+" "+Build.MODEL
  +"\nScreen: "+dm.widthPixels+"x"+dm.heightPixels+" density "+dm.density+" fontScale "+getResources().getConfiguration().fontScale
  +"\nRunning: "+Store.running(this)+" stage "+Store.stage(this)+" mode "+QuizLogic.modeName(Store.runMode(this))
  +"\nDetected screen: "+Store.p(this).getString("detected_screen","-")
  +"\nAccessibility really ON: "+A11yCheck.reallyOn(this)
  +"\nFree MBs proof today: "+Store.claimedToday(this,"free_mbs_claimed_date")+" fail: "+Store.partFailure(this,"free")
  +"\nQuiz proof today: "+Store.claimedToday(this,"quiz_claimed_date")+" fail: "+Store.partFailure(this,"quiz")
  +"\nClaimed both today: "+Store.doneToday(this)
  +"\nFailure: "+Store.failure(this)
  +"\nAnswers date: "+Store.p(this).getString("answers_date","-")+" source "+Store.p(this).getString("answers_source","-")+" count "+Store.answers(this).length()
  +"\nLast 100 actions:\n"+Store.p(this).getString("log","")
  +"\nLast failed/current screen texts:\n"+QuizLogic.redact(Store.p(this).getString("last_screen",""))
  +"\nScreen dump (text | id click en sel bounds):\n"+Store.p(this).getString("screen_dump","");}
 void refresh(){
  if(claimBtn==null)return;
  boolean run=Store.running(this),done=Store.doneToday(this);
  int runMode=Store.runMode(this);
  boolean recheck=Store.isRecheck(this);
  boolean freeDone=Store.claimedToday(this,"free_mbs_claimed_date");
  boolean quizDone=Store.claimedToday(this,"quiz_claimed_date");
  boolean a11yOn=A11yCheck.reallyOn(this);
  String fail=Store.failure(this);
  int n=Store.answers(this).length();
  String date=Store.p(this).getString("answers_date","");
  boolean ansToday=Store.answersToday(this),ansManual=Store.answersManualToday(this);
  String state=dark+"|"+run+"|"+done+"|"+runMode+"|"+recheck+"|"+freeDone+"|"+quizDone+"|"+a11yOn+"|"+fail+"|"+n+"|"+date+"|"+ansToday+"|"+ansManual;
  if(state.equals(lastUiState))return;
  lastUiState=state;
  String label=QuizLogic.claimLabel(run,done,runMode);
  claimBtn.setText(label);
  claimBtn.setEnabled(QuizLogic.claimEnabled(done));
  claimBtn.setBackground(bg(done?(dark?0xFF3A4356:0xFFD8D2C4):0xFFD9972B,20));
  claimBtn.setTextColor(done?(dark?0xFFD8D2C4:0xFF5F6B7E):0xFF1B1F23);
  if(recheckBtn!=null){
   recheckBtn.setVisibility(QuizLogic.recheckVisible(run,done)?View.VISIBLE:View.GONE);
   recheckBtn.setEnabled(QuizLogic.recheckEnabled(run));
   recheckBtn.setText(QuizLogic.recheckLabel(run,recheck));
   recheckBtn.setAlpha(run?0.55f:1f);
  }
  if(freeBtn!=null&&playBtn!=null){
   freeBtn.setText(QuizLogic.singleLabel(QuizLogic.MODE_FREE,run,runMode,freeDone));
   playBtn.setText(QuizLogic.singleLabel(QuizLogic.MODE_QUIZ,run,runMode,quizDone));
   freeBtn.setEnabled(QuizLogic.singleEnabled(run,freeDone));
   playBtn.setEnabled(QuizLogic.singleEnabled(run,quizDone));
   freeBtn.setAlpha(freeBtn.isEnabled()?1f:0.55f);
   playBtn.setAlpha(playBtn.isEnabled()?1f:0.55f);
  }
  failLine.setText(fail);failLine.setVisibility(fail.isEmpty()?View.GONE:View.VISIBLE);
  claimInfo.setText(done?"Claimed today ✓"
   :freeDone?"Free MBs ✓ — Quiz not yet"
   :quizDone?"Quiz ✓ — Free MBs not yet"
   :"Not claimed yet today");
  answersInfo.setText(ansToday
   ?(ansManual?"Manual answers: ":"Today's answers: ")+n+"  •  "+date
   :"Today's answers: not loaded yet"+(date.isEmpty()?"":"  •  last "+date));
  setupCard.setVisibility(a11yOn?View.GONE:View.VISIBLE);
  Store.updateWidget(this);
 }
 void loadAnswersInfo(){
  if(answersLoading||Store.answersFromRemoteToday(this))return;
  answersLoading=true;
  new Thread(()->{
   try{AnswersLoader.load(this);}catch(Exception ignored){}
   answersLoading=false;runOnUiThread(()->{lastUiState="";refresh();});
  }).start();
 }
 void onClaimTap(){
  if(manual!=null)Store.p(this).edit().putString("manual",manual.getText().toString()).apply();
  if(Store.doneToday(this)){refresh();return;}
  if(Store.running(this)){Store.cancel(this);toast("Cancelled");refresh();return;}
  if(!A11yCheck.reallyOn(this)){
   refresh();toast("Turn ON Accessibility first — see setup above.");return;}
  if(QuizAccessibilityService.instance==null){
   Store.setFailure(this,"Accessibility is starting. Tap again.");refresh();return;}
  QuizAccessibilityService.instance.beginClaim();
  refresh();
 }
 void onRecheckTap(){
  if(manual!=null)Store.p(this).edit().putString("manual",manual.getText().toString()).apply();
  if(Store.running(this)){toast("Already checking…");refresh();return;}
  if(!A11yCheck.reallyOn(this)){
   refresh();toast("Turn ON Accessibility first — see setup above.");return;}
  if(QuizAccessibilityService.instance==null){
   Store.setFailure(this,"Accessibility is starting. Tap Re-check again.");refresh();return;}
  // Clears false claimed proof inside beginClaim(true), then full run.
  QuizAccessibilityService.instance.beginClaim(true);
  refresh();
 }
 void onSingleTap(int mode){
  if(manual!=null)Store.p(this).edit().putString("manual",manual.getText().toString()).apply();
  boolean partDone=Store.claimedToday(this,
   mode==QuizLogic.MODE_FREE?"free_mbs_claimed_date":"quiz_claimed_date");
  if(partDone){refresh();return;}
  if(Store.running(this)){toast("Already checking\u2026");refresh();return;}
  if(!A11yCheck.reallyOn(this)){
   refresh();toast("Turn ON Accessibility first \u2014 see setup above.");return;}
  if(QuizAccessibilityService.instance==null){
   Store.setFailure(this,"Accessibility is starting. Tap again.");refresh();return;}
  QuizAccessibilityService.instance.beginClaim(mode);
  refresh();
 }
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 void autoCheckUpdate(){
  long now=System.currentTimeMillis();
  if(updateChecking||now-lastUpdateCheck<60000)return;
  lastUpdateCheck=now;fetchUpdate(false);
 }
 void checkUpdate(){toast("Checking update…");lastUpdateCheck=System.currentTimeMillis();fetchUpdate(true);}
 void fetchUpdate(boolean manual){
  if(updateChecking)return;updateChecking=true;
  new Thread(()->{
   HttpURLConnection c=null;
   try{
    c=(HttpURLConnection)new URL(Config.UPDATE_URL+"?t="+System.currentTimeMillis()).openConnection();
    c.setConnectTimeout(10000);c.setReadTimeout(10000);
    c.setRequestProperty("Cache-Control","no-cache");c.setUseCaches(false);
    if(c.getResponseCode()!=200)throw new IOException("Update server HTTP "+c.getResponseCode());
    JSONObject j=new JSONObject(AnswersLoader.read(c.getInputStream()));
    int remote=j.optInt("versionCode",1);
    if(!QuizLogic.updateAvailable(remote,Config.VERSION_CODE)){
     pendingApk="";pendingSha="";pendingName="";
     runOnUiThread(()->{if(updateCard!=null)updateCard.setVisibility(View.GONE);
      if(manual)toast("Already latest");});return;}
    pendingApk=j.getString("apkUrl");pendingSha=j.optString("sha256","");
    pendingName=j.optString("versionName",String.valueOf(remote));
    runOnUiThread(()->{
     if(updateInfo!=null)updateInfo.setText("Update "+pendingName+" is available");
     if(updateCard!=null)updateCard.setVisibility(View.VISIBLE);
     toast("Update "+pendingName+" available — tap Install update");});
   }catch(Exception e){if(manual)runOnUiThread(()->toast("Update: "+e.getMessage()));
   }finally{if(c!=null)c.disconnect();updateChecking=false;}}).start();
 }
 void downloadUpdate(){
  if(updateDownloading||pendingApk.isEmpty())return;
  if(Build.VERSION.SDK_INT>=26&&!getPackageManager().canRequestPackageInstalls()){
   toast("Allow 'Install unknown apps' for Telenor Quiz Auto, then tap Install update again.");
   try{startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())));}
   catch(Exception ignored){}
   return;
  }
  updateDownloading=true;
  toast("Downloading update…");
  new Thread(()->{
   HttpURLConnection d=null;
   try{
    d=(HttpURLConnection)new URL(pendingApk).openConnection();
    d.setConnectTimeout(15000);d.setReadTimeout(60000);
    if(d.getResponseCode()!=200)throw new IOException("Download HTTP "+d.getResponseCode());
    File dir=new File(getCacheDir(),"updates");dir.mkdirs();File f=new File(dir,"TelenorQuizAuto.apk");
    try(InputStream in=d.getInputStream();FileOutputStream out=new FileOutputStream(f)){byte[]b=new byte[8192];int n;while((n=in.read(b))>0)out.write(b,0,n);}
    if(!pendingSha.isEmpty()&&!pendingSha.equalsIgnoreCase(sha256(f)))throw new IOException("Update file check failed");
    Uri uri=Uri.parse("content://com.ibrahim.telenorquizauto.fileprovider/"+f.getName());
    Intent i=new Intent(Intent.ACTION_VIEW);i.setDataAndType(uri,"application/vnd.android.package-archive");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_ACTIVITY_NEW_TASK);
    runOnUiThread(()->{toast("Press Install yourself");startActivity(i);});
   }catch(Exception e){runOnUiThread(()->toast("Update: "+e.getMessage()));
   }finally{if(d!=null)d.disconnect();updateDownloading=false;}}).start();
 }
 String sha256(File f)throws Exception{MessageDigest m=MessageDigest.getInstance("SHA-256");try(InputStream in=new FileInputStream(f)){byte[]b=new byte[8192];int n;while((n=in.read(b))>0)m.update(b,0,n);}StringBuilder s=new StringBuilder();for(byte x:m.digest())s.append(String.format("%02x",x));return s.toString();}
}