package com.ibrahim.telenorquizauto;
import android.app.*;import android.content.*;import android.graphics.*;import android.graphics.drawable.*;import android.net.Uri;import android.os.*;import android.provider.Settings;import android.util.TypedValue;import android.view.*;import android.widget.*;import org.json.*;import java.io.*;import java.net.*;import java.security.MessageDigest;import java.util.concurrent.atomic.*;
// v2.1 clean main screen: one Claim button, small claim/answers info,
// setup card only while Accessibility is OFF, everything else in "More".
// Automation logic lives in QuizAccessibilityService.
// v2.10: lifecycle-safe threads, persisted update state, verified updates.
public class MainActivity extends Activity{
 boolean dark,moreOpen=false;
 volatile boolean answersLoading=false,updateChecking=false,updateDownloading=false;
 long lastUpdateCheck=0; String lastUiState="";
 // Fixes C15/C16/H21: pending update fields volatile AND persisted in
 // Store so rotation/process death never loses a downloaded update.
 volatile String pendingApk="",pendingSha="",pendingName="";
 volatile boolean destroyed=false;
 final AtomicBoolean answersLoadRunning=new AtomicBoolean(false);
 TextView claimInfo,answersInfo,failLine,moreChevron,updateInfo,zongInfo,zongFail;
 LinearLayout updateCard;
 Button freeBtn,playBtn,zongBtn;
 LinearLayout setupCard,moreBody;
 EditText manual;
 ScrollView scrollView;
 final Handler poll=new Handler(Looper.getMainLooper());
 final Runnable tick=new Runnable(){public void run(){
   if(destroyed||isFinishing())return;
   refresh();poll.postDelayed(this,1000);}};
 protected void onCreate(Bundle b){
  super.onCreate(b);Store.migrate(this);
  dark=Store.p(this).getBoolean("dark",true);
  // Fixes H21: restore UI state across rotation.
  if(b!=null){moreOpen=b.getBoolean("moreOpen",false);lastUpdateCheck=b.getLong("lastUpdateCheck",0);}
  // Fixes C15/H21: restore pending update from Store (survives process death).
  pendingApk=Store.pendingApk(this);pendingSha=Store.pendingSha(this);pendingName=Store.pendingName(this);
  build();
  handleSetupIntent(getIntent());
 }
 protected void onSaveInstanceState(Bundle out){
  super.onSaveInstanceState(out);
  out.putBoolean("moreOpen",moreOpen);out.putLong("lastUpdateCheck",lastUpdateCheck);
 }
 protected void onDestroy(){
  destroyed=true;poll.removeCallbacks(tick);
  // Fixes C16: prevent background threads from touching dead views.
  super.onDestroy();
 }
 protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);lastUiState="";refresh();handleSetupIntent(i);}
 void handleSetupIntent(Intent i){
  if(i!=null&&i.getBooleanExtra("setup",false)&&!A11yCheck.reallyOn(this)){
   toast("Turn ON Accessibility first — see setup above.");
  }
  if(i!=null&&i.getBooleanExtra("extra_check_update",false)){
   i.removeExtra("extra_check_update");
   checkUpdate();
  }
 }
 protected void onResume(){super.onResume();destroyed=false;lastUiState="";refresh();loadAnswersInfo();autoCheckUpdate();poll.removeCallbacks(tick);poll.postDelayed(tick,1000);}
 protected void onPause(){
  super.onPause();poll.removeCallbacks(tick);
  if(manual!=null)Store.p(this).edit().putString("manual",manual.getText().toString()).apply();
 }
 boolean alive(){return !destroyed&&!isFinishing();}
 void ui(Runnable r){runOnUiThread(()->{if(alive())r.run();});}
 int dp(float v){return (int)TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,v,getResources().getDisplayMetrics());}
 GradientDrawable bg(int c,float rDp){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(rDp));return d;}
 GradientDrawable cardBg(int c,int stroke){GradientDrawable d=bg(c,24);d.setStroke(dp(1),stroke);return d;}
 TextView tv(String s,int sizeSp,int color,boolean bold){
  TextView t=new TextView(this);t.setText(s);t.setTextSize(sizeSp);t.setTextColor(color);
  t.setLineSpacing(dp(3),1f);if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
 // Fixes H23: wrap_content with minHeight instead of fixed heights so
 // large fonts never clip.
 Button btn(String s,int bgc,int tc){
  Button x=new Button(this);x.setText(s);x.setTextSize(16);x.setTextColor(tc);
  x.setAllCaps(false);x.setTypeface(Typeface.DEFAULT_BOLD);
  x.setBackground(bg(bgc,20));x.setPadding(dp(16),dp(12),dp(16),dp(12));
  x.setMinHeight(dp(54));x.setMinimumHeight(dp(54));
  x.setStateListAnimator(null);
  pressEffect(x);return x;}
 void pressEffect(View v){
  // Fixes M49: no scale on layout rows (jank); alpha feedback instead.
  v.setOnTouchListener((view,event)->{
   if(event.getAction()==MotionEvent.ACTION_DOWN)view.animate().alpha(0.85f).setDuration(90).start();
   else if(event.getAction()==MotionEvent.ACTION_UP||event.getAction()==MotionEvent.ACTION_CANCEL)
    view.animate().alpha(1f).setDuration(140).start();
   return false;});}
 LinearLayout.LayoutParams lp(int w,int h,int topDp){
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(w,h);p.topMargin=dp(topDp);return p;}
 void build(){
  if(manual!=null)Store.p(this).edit().putString("manual",manual.getText().toString()).apply();
  lastUiState="";
  int bgc=dark?0xFF0E1626:0xFFF7F2E7,card=dark?0xFF182238:0xFFFFFFFF,
      stroke=dark?0xFF27334F:0xFFE8DFC9,
      text=dark?0xFFF7F2E7:0xFF16233C,mut=dark?0xFFB9B2A2:0xFF5F6B7E,acc=0xFFD9972B;
  // Fixes H20: status/nav bar icons contrast with actual theme.
  try{
   Window w=getWindow();
   int flags=w.getDecorView().getSystemUiVisibility();
   if(dark)flags&=~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
   else flags|=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
   w.getDecorView().setSystemUiVisibility(flags);
   w.setStatusBarColor(bgc);w.setNavigationBarColor(bgc);
  }catch(Exception ignored){}
  scrollView=new ScrollView(this);scrollView.setBackgroundColor(bgc);scrollView.setFillViewport(true);
  // Fixes H23: cap content width on tablets instead of full-width stretch.
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
  root.setPadding(dp(22),dp(28),dp(22),dp(28));
  LinearLayout outer=new LinearLayout(this);outer.setOrientation(LinearLayout.VERTICAL);
  outer.setBackgroundColor(bgc);
  int screenW=getResources().getDisplayMetrics().widthPixels;
  int maxW=dp(560);
  LinearLayout.LayoutParams rootLp=new LinearLayout.LayoutParams(Math.min(screenW,maxW),-2);
  rootLp.gravity=Gravity.CENTER_HORIZONTAL;
  outer.addView(root,rootLp);
  // Title + icon-only theme button (vector sun/moon, no text).
  LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
  LinearLayout titles=new LinearLayout(this);titles.setOrientation(LinearLayout.VERTICAL);
  titles.addView(tv("MBs + DNS Collect",25,text,true));
  titles.addView(tv("Daily free MBs & Private DNS",13,mut,false));
  top.addView(titles,new LinearLayout.LayoutParams(0,-2,1));
  boolean dnsOn=false;
  try{dnsOn=com.ibrahim.privatednstoggle.DnsController.readState(this).isOn();}catch(Exception ignored){}
  Button dnsTopBtn=btn((dnsOn?"● ":"○ ")+"Private DNS",card,dnsOn?0xFF1F8A80:text);
  dnsTopBtn.setTextSize(12);
  dnsTopBtn.setMinHeight(dp(44));dnsTopBtn.setMinimumHeight(dp(44));
  dnsTopBtn.setPadding(dp(12),dp(6),dp(12),dp(6));
  dnsTopBtn.setOnClickListener(v->{
   Intent di=new Intent(this,com.ibrahim.privatednstoggle.MainActivity.class);
   di.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP|Intent.FLAG_ACTIVITY_CLEAR_TOP);
   startActivity(di);
  });
  LinearLayout.LayoutParams dnsLp=new LinearLayout.LayoutParams(-2,dp(48));dnsLp.rightMargin=dp(8);
  top.addView(dnsTopBtn,dnsLp);
  ImageButton theme=new ImageButton(this);
  theme.setImageResource(dark?R.drawable.ic_sun:R.drawable.ic_moon);
  theme.setContentDescription(dark?"Switch to light theme":"Switch to dark theme");
  theme.setBackground(bg(card,16));theme.setPadding(dp(12),dp(12),dp(12),dp(12));
  pressEffect(theme);
  theme.setOnClickListener(v->{
   dark=!dark;
   Store.p(this).edit().putBoolean("dark",dark).apply();
   try{com.ibrahim.privatednstoggle.Prefs.setLightTheme(this,!dark);
    com.ibrahim.privatednstoggle.DnsWidget.updateAll(this);}catch(Exception ignored){}
   build();
  });
  top.addView(theme,new LinearLayout.LayoutParams(dp(48),dp(48)));
  root.addView(top);
  // Update banner: auto-check on open, preserved across theme switches.
  updateCard=new LinearLayout(this);updateCard.setOrientation(LinearLayout.VERTICAL);
  updateCard.setPadding(dp(20),dp(16),dp(20),dp(16));updateCard.setBackground(cardBg(card,acc));
  updateCard.setVisibility(pendingApk.isEmpty()?View.GONE:View.VISIBLE);
  updateInfo=tv(pendingApk.isEmpty()?"":"Update "+pendingName+" is available",16,text,true);
  updateCard.addView(updateInfo);
  Button updNow=btn("Install update",acc,0xFF1B1F23);
  updateCard.addView(updNow,lp(-1,-2,12));
  updNow.setOnClickListener(v->downloadUpdate());
  root.addView(updateCard,lp(-1,-2,20));
  // Setup card: only while Accessibility is OFF.
  setupCard=new LinearLayout(this);setupCard.setOrientation(LinearLayout.VERTICAL);
  setupCard.setPadding(dp(20),dp(18),dp(20),dp(18));setupCard.setBackground(cardBg(card,stroke));
  setupCard.addView(tv("One-time setup",17,text,true));
  // Fixes H19: Android 14+ restricted-settings guidance.
  setupCard.addView(tv("Turn ON Accessibility so the app can tap My Telenor for you:\n"
   +"Installed apps → Telenor Quiz Auto → Turn ON → Allow.\n"
   +"Android 14/15: if the toggle is greyed out, first tap ⋮ (top-right) → Allow restricted settings, then turn it ON.",
   14,mut,false),lp(-1,-2,8));
  Button a11y=btn("Open Accessibility Settings",acc,0xFF1B1F23);
  setupCard.addView(a11y,lp(-1,-2,14));
  a11y.setOnClickListener(v->{try{startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));}
   catch(Exception e){toast("Open Settings → Accessibility yourself");}});
  root.addView(setupCard,lp(-1,-2,24));
  // v2.16: ONLY two buttons remain: Free MBs and Play & Win.
  LinearLayout singleRow=new LinearLayout(this);
  freeBtn=btn("Free MBs",acc,0xFF1B1F23);freeBtn.setTextSize(17);
  freeBtn.setMinHeight(dp(62));freeBtn.setMinimumHeight(dp(62));
  playBtn=btn("Play & Win",dark?0xFF22304D:0xFFF1E8D2,text);playBtn.setTextSize(17);
  playBtn.setMinHeight(dp(62));playBtn.setMinimumHeight(dp(62));
  LinearLayout.LayoutParams half=new LinearLayout.LayoutParams(0,-2,1);
  LinearLayout.LayoutParams halfGap=new LinearLayout.LayoutParams(0,-2,1);
  halfGap.leftMargin=dp(12);
  singleRow.addView(freeBtn,half);singleRow.addView(playBtn,halfGap);
  root.addView(singleRow,lp(-1,-2,24));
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
  // v2.17: Separate Zong section below Telenor (Telenor part untouched).
  LinearLayout zongCard=new LinearLayout(this);zongCard.setOrientation(LinearLayout.VERTICAL);
  zongCard.setPadding(dp(20),dp(16),dp(20),dp(16));zongCard.setBackground(cardBg(card,stroke));
  zongCard.addView(tv("Zong",17,text,true));
  zongBtn=btn("Claim Free Zong MBs",0xFF7C3AED,0xFFFFFFFF);zongBtn.setTextSize(16);
  zongBtn.setMinHeight(dp(54));zongBtn.setMinimumHeight(dp(54));
  zongCard.addView(zongBtn,lp(-1,-2,10));
  zongBtn.setOnClickListener(v->onZongTap());
  zongFail=tv("",13,dark?0xFFF0B4A6:0xFFB3261E,false);
  zongCard.addView(zongFail,lp(-1,-2,6));
  zongInfo=tv("",13,mut,false);
  zongCard.addView(zongInfo,lp(-1,-2,4));
  root.addView(zongCard,lp(-1,-2,16));
  // More (closed by default, state preserved across theme switches).
  LinearLayout moreCard=new LinearLayout(this);moreCard.setOrientation(LinearLayout.VERTICAL);
  moreCard.setPadding(dp(20),dp(6),dp(20),dp(6));moreCard.setBackground(cardBg(card,stroke));
  LinearLayout moreHead=new LinearLayout(this);moreHead.setGravity(Gravity.CENTER_VERTICAL);
  moreHead.setPadding(0,dp(12),0,dp(12));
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
  // Fixes H22: multiline input so Enter inserts newlines.
  manual.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
  manual.setGravity(Gravity.TOP|Gravity.START);
  manual.setText(Store.p(this).getString("manual",""));
  moreBody.addView(manual,lp(-1,-2,6));
  Button upd=btn("Check for update",dark?0xFF22304D:0xFFF1E8D2,text);
  moreBody.addView(upd,lp(-1,-2,14));
  upd.setOnClickListener(v->checkUpdate());
  moreBody.addView(tv("Widget: long-press home screen → Widgets → MBs + DNS Collect.",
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
  scrollView.addView(outer);
  setContentView(scrollView);refresh();
 }
 String debug(){android.util.DisplayMetrics dm=getResources().getDisplayMetrics();
  // Fixes M43: cap report size so clipboard never truncates mid-JSON.
  String log=Store.p(this).getString("log","");
  String dump=Store.p(this).getString("screen_dump","");
  String last=Store.p(this).getString("last_screen","");
  if(log.length()>4000)log=log.substring(0,4000);
  if(last.length()>1500)last=last.substring(0,1500);
  if(dump.length()>4000)dump=dump.substring(0,4000);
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
  +"\nLast 100 actions:\n"+log
  +"\nLast failed/current screen texts:\n"+QuizLogic.redact(last)
  +"\nScreen dump (text | id click en sel bounds):\n"+dump;}
 void refresh(){
  if(freeBtn==null||playBtn==null||!alive())return;
  boolean run=Store.running(this),done=Store.doneToday(this);
  int runMode=Store.runMode(this);
  boolean recheck=Store.isRecheck(this);
  boolean freeDone=Store.claimedToday(this,"free_mbs_claimed_date");
  boolean zongDone=Store.claimedToday(this,"zong_claimed_date");
  String zFail=Store.partFailure(this,"zong");
  boolean quizDone=Store.claimedToday(this,"quiz_claimed_date");
  boolean a11yOn=A11yCheck.reallyOn(this);
  String fail=Store.failure(this);
  int n=Store.answers(this).length();
  String date=Store.p(this).getString("answers_date","");
  boolean ansToday=Store.answersToday(this),ansManual=Store.answersManualToday(this);
  String pend=pendingApk.isEmpty()?"":pendingName;
  String state=dark+"|"+run+"|"+done+"|"+runMode+"|"+recheck+"|"+freeDone+"|"+quizDone+"|"+zongDone+"|"+zFail+"|"+a11yOn+"|"+fail+"|"+n+"|"+date+"|"+ansToday+"|"+ansManual+"|"+pend;
  if(state.equals(lastUiState))return;
  lastUiState=state;
  boolean freeRun=run&&runMode==QuizLogic.MODE_FREE;
  boolean quizRun=run&&runMode==QuizLogic.MODE_QUIZ;
  freeBtn.setText(freeRun?"Cancel":QuizLogic.singleLabel(QuizLogic.MODE_FREE,run,runMode,freeDone));
  playBtn.setText(quizRun?"Cancel":QuizLogic.singleLabel(QuizLogic.MODE_QUIZ,run,runMode,quizDone));
  freeBtn.setEnabled(!run||freeRun);
  playBtn.setEnabled(!run||quizRun);
  freeBtn.setBackground(bg(freeDone?(dark?0xFF3A4356:0xFFD8D2C4):0xFFD9972B,20));
  freeBtn.setTextColor(freeDone?(dark?0xFFD8D2C4:0xFF5F6B7E):0xFF1B1F23);
  playBtn.setBackground(bg(quizDone?(dark?0xFF3A4356:0xFFD8D2C4):(dark?0xFF22304D:0xFFF1E8D2),20));
  playBtn.setTextColor(quizDone?(dark?0xFFD8D2C4:0xFF5F6B7E):(dark?0xFFF7F2E7:0xFF16233C));
  freeBtn.setAlpha(freeBtn.isEnabled()?1f:0.55f);
  playBtn.setAlpha(playBtn.isEnabled()?1f:0.55f);
  failLine.setText(fail);failLine.setVisibility(fail.isEmpty()?View.GONE:View.VISIBLE);
  claimInfo.setText(done?"Claimed today ✓"
   :freeDone?"Free MBs ✓ — Quiz not yet"
   :quizDone?"Quiz ✓ — Free MBs not yet"
   :"Not claimed yet today");
  answersInfo.setText(ansToday
   ?(ansManual?"Manual answers: ":"Today's answers: ")+n+"  •  "+date
   :"Today's answers: not loaded yet"+(date.isEmpty()?"":"  •  last "+date));
  if(zongBtn!=null){
   boolean zRun=run&&runMode==ZongLogic.MODE_ZONG;
   zongBtn.setText(zRun?"Cancel":ZongLogic.zongLabel(zRun,zongDone));
   zongBtn.setEnabled(!run||zRun);
   zongBtn.setBackground(bg(zongDone?(dark?0xFF3A4356:0xFFD8D2C4):0xFF7C3AED,20));
   zongBtn.setTextColor(zongDone?(dark?0xFFD8D2C4:0xFF5F6B7E):0xFFFFFFFF);
   zongBtn.setAlpha(zongBtn.isEnabled()?1f:0.55f);
  }
  if(zongInfo!=null)zongInfo.setText(zongDone?"Claimed today ✓":"Not claimed yet today");
  if(zongFail!=null){zongFail.setText(zFail);zongFail.setVisibility(zFail.isEmpty()?View.GONE:View.VISIBLE);}
  setupCard.setVisibility(a11yOn?View.GONE:View.VISIBLE);
  if(updateCard!=null){
   updateCard.setVisibility(pendingApk.isEmpty()?View.GONE:View.VISIBLE);
   if(updateInfo!=null&&!pendingApk.isEmpty())updateInfo.setText("Update "+pendingName+" is available");
  }
  Store.updateWidget(this);
 }
 void loadAnswersInfo(){
  if(answersLoading||Store.answersFromRemoteToday(this))return;
  if(!answersLoadRunning.compareAndSet(false,true))return; // Fixes M1: no duplicate loads
  answersLoading=true;
  new Thread(()->{
   try{AnswersLoader.load(this);}catch(Exception ignored){}
   finally{
    answersLoading=false;answersLoadRunning.set(false);
    ui(()->{lastUiState="";refresh();});
   }
  }).start();
 }
 void onZongTap(){
  if(Store.running(this)){
   if(Store.runMode(this)==ZongLogic.MODE_ZONG){Store.cancel(this);toast("Cancelled");}
   else toast("Already checking…");
   refresh();return;
  }
  if(Store.claimedToday(this,"zong_claimed_date")){
   Store.p(this).edit().remove("zong_claimed_date").remove("zong_fail").remove("zong_fail_date").commit();
   Store.updateWidget(this);
  }
  if(!A11yCheck.reallyOn(this)){refresh();toast("Turn ON Accessibility first — see setup above.");return;}
  if(QuizAccessibilityService.instance==null){Store.setPartFailure(this,"zong","Accessibility is starting. Tap again.");refresh();return;}
  QuizAccessibilityService.instance.beginZongClaim();
  refresh();
 }
 void onSingleTap(int mode){
  if(manual!=null)Store.p(this).edit().putString("manual",manual.getText().toString()).apply();
  if(Store.running(this)){
   if(Store.runMode(this)==mode){Store.cancel(this);toast("Cancelled");}
   else toast("Already checking…");
   refresh();return;
  }
  boolean partDone=Store.claimedToday(this,
   mode==QuizLogic.MODE_FREE?"free_mbs_claimed_date":"quiz_claimed_date");
  // Claimed single part can be re-run explicitly by tapping it again.
  if(partDone){
   Store.clearSingleProof(this,mode==QuizLogic.MODE_FREE?"free_mbs_claimed_date":"quiz_claimed_date");
  }
  if(!A11yCheck.reallyOn(this)){
   refresh();toast("Turn ON Accessibility first — see setup above.");return;}
  if(QuizAccessibilityService.instance==null){
   Store.setFailure(this,"Accessibility is starting. Tap again.");refresh();return;}
  QuizAccessibilityService.instance.beginClaim(mode);
  refresh();
 }
 void toast(String s){if(alive())Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 void autoCheckUpdate(){
  long now=System.currentTimeMillis();
  if(updateChecking||now-lastUpdateCheck<60000)return;
  lastUpdateCheck=now;fetchUpdate(false);
 }
 void checkUpdate(){toast("Checking update…");lastUpdateCheck=System.currentTimeMillis();fetchUpdate(true);}
 // Fixes H17: tolerant versionCode parsing (string or int).
 static int parseVersionCode(JSONObject j){
  try{return j.getInt("versionCode");}catch(Exception ignored){}
  try{return Integer.parseInt(j.optString("versionCode","1").trim());}catch(Exception ignored){}
  return 1;
 }
 void fetchUpdate(boolean manual){
  if(updateChecking)return;updateChecking=true;
  new Thread(()->{
   try{
    JSONObject j=fetchUpdateJson();
    int remote=parseVersionCode(j);
    if(!QuizLogic.updateAvailable(remote,Config.VERSION_CODE)){
     pendingApk="";pendingSha="";pendingName="";
     Store.setPendingUpdate(this,"","","");
     ui(()->{if(updateCard!=null)updateCard.setVisibility(View.GONE);
      if(manual)toast("Already latest");});return;}
    pendingApk=j.getString("apkUrl");pendingSha=j.optString("sha256","");
    pendingName=j.optString("versionName",String.valueOf(remote));
    Store.setPendingUpdate(this,pendingApk,pendingSha,pendingName);
    ui(()->{
     if(updateInfo!=null)updateInfo.setText("Update "+pendingName+" is available");
     if(updateCard!=null)updateCard.setVisibility(View.VISIBLE);
     toast("Update "+pendingName+" available — tap Install update");});
   }catch(Exception e){if(manual)ui(()->toast("Update: "+e.getMessage()));
   }finally{updateChecking=false;}}).start();
 }
 // v2.11: raw CDN ignores ?t= and caches version.json 5 min, so check
 // GitHub API first (60s cache), fall back to raw. Same fields either way.
 JSONObject fetchUpdateJson()throws Exception{
  try{return fetchJson(Config.UPDATE_API_URL,true);}
  catch(Exception apiFail){return fetchJson(Config.UPDATE_URL+"?t="+System.currentTimeMillis(),false);}
 }
 JSONObject fetchJson(String url,boolean api)throws Exception{
  HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
  try{
   c.setConnectTimeout(10000);c.setReadTimeout(10000);
   c.setRequestProperty("Cache-Control","no-cache");c.setUseCaches(false);
   c.setRequestProperty("User-Agent","TelenorQuizAuto/"+Config.VERSION_NAME);
   if(api)c.setRequestProperty("Accept","application/vnd.github.raw+json");
   if(c.getResponseCode()!=200)throw new IOException("Update server HTTP "+c.getResponseCode());
   return new JSONObject(AnswersLoader.read(c.getInputStream()));
  }finally{c.disconnect();}
 }
 void downloadUpdate(){
  if(updateDownloading)return;
  // Fixes C15: capture to locals BEFORE background work; re-read from
  // Store if instance fields were lost (rotation).
  String url=pendingApk,sha=pendingSha;
  if(url==null||url.isEmpty()){url=Store.pendingApk(this);sha=Store.pendingSha(this);}
  if(url==null||url.isEmpty())return;
  if(Build.VERSION.SDK_INT>=26&&!getPackageManager().canRequestPackageInstalls()){
   toast("Allow 'Install unknown apps' for Telenor Quiz Auto, then tap Install update again.");
   try{startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())));}
   catch(Exception ignored){}
   return;
  }
  updateDownloading=true;
  toast("Downloading update…");
  final String apkUrl=url,expectedSha=sha==null?"":sha;
  new Thread(()->{
   HttpURLConnection d=null;
   try{
    d=(HttpURLConnection)new URL(apkUrl).openConnection();
    d.setConnectTimeout(15000);d.setReadTimeout(60000);
    d.setRequestProperty("User-Agent","TelenorQuizAuto/"+Config.VERSION_NAME);
    if(d.getResponseCode()!=200)throw new IOException("Download HTTP "+d.getResponseCode());
    long len=d.getContentLengthLong();
    if(len>80L*1024*1024)throw new IOException("Update file too large");
    File dir=new File(getCacheDir(),"updates");dir.mkdirs();
    // Fixes M20: atomic temp file + free-space check; no partial APK
    // visible under the real name.
    long need=len>0?len:50L*1024*1024;
    if(dir.getUsableSpace()<need+10L*1024*1024)throw new IOException("Not enough storage for update");
    File tmp=new File(dir,"TelenorQuizAuto.apk.tmp");File f=new File(dir,"TelenorQuizAuto.apk");
    try(InputStream in=d.getInputStream();FileOutputStream out=new FileOutputStream(tmp)){
     byte[]b=new byte[8192];int n;long total=0;
     while((n=in.read(b))!=-1){out.write(b,0,n);total+=n;if(total>80L*1024*1024)throw new IOException("Update file too large");}}
    // Fixes C15/C5: SHA required AND must match; then package/version/
    // signing-cert verified before the installer is offered.
    if(expectedSha.isEmpty())throw new IOException("Update metadata missing SHA-256; refused");
    if(!expectedSha.equalsIgnoreCase(sha256(tmp)))throw new IOException("Update file check failed");
    verifyApk(tmp);
    if(!tmp.renameTo(f))throw new IOException("Could not save update file");
    Uri uri=Uri.parse("content://com.ibrahim.telenorquizauto.fileprovider/"+f.getName());
    Intent i=new Intent(Intent.ACTION_VIEW);i.setDataAndType(uri,"application/vnd.android.package-archive");i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_ACTIVITY_NEW_TASK);
    ui(()->{toast("Press Install yourself");try{startActivity(i);}catch(Exception e){toast("Could not open installer");}});
   }catch(Exception e){ui(()->toast("Update: "+e.getMessage()));
   }finally{if(d!=null)d.disconnect();updateDownloading=false;}}).start();
 }
 // Fixes C5/M21: refuse any APK that is not ours (package, higher
 // versionCode, same signing certificate). Returns normally if valid.
 void verifyApk(File f)throws Exception{
  android.content.pm.PackageManager pm=getPackageManager();
  String path=f.getAbsolutePath();
  android.content.pm.PackageInfo pi=pm.getPackageArchiveInfo(path,
   Build.VERSION.SDK_INT>=28
    ?android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES
    :android.content.pm.PackageManager.GET_SIGNATURES);
  if(pi==null)throw new IOException("Not a valid APK");
  if(!Config.EXPECTED_PACKAGE.equals(pi.packageName))throw new IOException("APK package mismatch; refused");
  long code=(Build.VERSION.SDK_INT>=28)?pi.getLongVersionCode():pi.versionCode;
  if(code<=Config.VERSION_CODE)throw new IOException("APK version not newer; refused");
  if(certMatchesPinned(pi))return;
  // Separate legacy GET_SIGNATURES query for OEMs where API 28+ archive
  // info returns null/empty signingInfo or drops signatures when combined.
  android.content.pm.PackageInfo piLegacy=pm.getPackageArchiveInfo(path,
   android.content.pm.PackageManager.GET_SIGNATURES);
  if(piLegacy!=null&&certMatchesPinned(piLegacy))return;
  String got=firstCertSha256(pi);
  if(got.isEmpty()&&piLegacy!=null)got=firstCertSha256(piLegacy);
  Store.log(this,"Update cert mismatch: got="+(got.isEmpty()?"none":got)+" expected="+Config.EXPECTED_CERT_SHA256);
  throw new IOException("APK signature mismatch; refused");
 }
 // Accept only if ANY signer source (contents signers, signing history,
 // legacy signatures) hashes to the pinned cert.
 static boolean certMatchesPinned(android.content.pm.PackageInfo pi){
  java.util.ArrayList<android.content.pm.Signature[]> sources=new java.util.ArrayList<>();
  try{
   if(Build.VERSION.SDK_INT>=28&&pi.signingInfo!=null){
    sources.add(pi.signingInfo.getApkContentsSigners());
    sources.add(pi.signingInfo.getSigningCertificateHistory());
   }
  }catch(Exception ignored){}
  sources.add(pi.signatures);
  for(android.content.pm.Signature[] sigs:sources){
   if(sigs==null)continue;
   for(android.content.pm.Signature sig:sigs){
    if(sig==null)continue;
    String h=sigSha256(sig);
    if(!h.isEmpty()&&h.equalsIgnoreCase(Config.EXPECTED_CERT_SHA256))return true;
   }
  }
  return false;
 }
 static String firstCertSha256(android.content.pm.PackageInfo pi){
  try{
   if(Build.VERSION.SDK_INT>=28&&pi.signingInfo!=null){
    android.content.pm.Signature[] s=pi.signingInfo.getApkContentsSigners();
    if(s!=null&&s.length>0&&s[0]!=null)return sigSha256(s[0]);
   }
  }catch(Exception ignored){}
  if(pi.signatures!=null&&pi.signatures.length>0&&pi.signatures[0]!=null)return sigSha256(pi.signatures[0]);
  return "";
 }
 static String sigSha256(android.content.pm.Signature sig){
  try{
   MessageDigest m=MessageDigest.getInstance("SHA-256");
   byte[]d=m.digest(sig.toByteArray());StringBuilder b=new StringBuilder();
   for(byte x:d)b.append(String.format("%02x",x));
   return b.toString();
  }catch(Exception ignored){return "";}
 }
 String sha256(File f)throws Exception{MessageDigest m=MessageDigest.getInstance("SHA-256");try(InputStream in=new FileInputStream(f)){byte[]b=new byte[8192];int n;while((n=in.read(b))!=-1)m.update(b,0,n);}StringBuilder s=new StringBuilder();for(byte x:m.digest())s.append(String.format("%02x",x));return s.toString();}
}
