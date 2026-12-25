package com.ibrahim.telenorquizauto;
import android.accessibilityservice.*;import android.content.*;import android.graphics.*;import android.os.*;import android.view.accessibility.*;import android.widget.Toast;import org.json.*;import java.util.*;
public class QuizAccessibilityService extends AccessibilityService{
 static QuizAccessibilityService instance;
 // Widget/app start without opening Telenor Quiz Auto: the running
 // Accessibility service loads answers and launches My Telenor itself.
 // Fixes M1: volatile + try/finally so a throw can never wedge the flag.
 private volatile boolean claimStarting=false;
 private volatile boolean answersLoadingNow=false;
 private volatile String answersLoadError="";
 // Fixes M2: single re-entrancy guard for process() (main thread, but
 // onAccessibilityEvent + handler loop can interleave).
 private boolean inProcess=false;
 private final ZongHandler zongHandler=new ZongHandler();
 private final DnsHandler dnsHandler=new DnsHandler();
 synchronized boolean beginZongClaim(){
  Store.migrate(this);
  if(claimStarting||Store.running(this))return false;
  if(!A11yCheck.reallyOn(this)){Store.setPartFailure(this,"zong","Accessibility is OFF. Turn it ON first.");return false;}
  Intent i=getPackageManager().getLaunchIntentForPackage(Config.ZONG_PACKAGE);
  if(i==null){Store.setPartFailure(this,"zong","MyZong app not found.");Store.log(this,"MyZong not installed");return false;}
  claimStarting=true;
  Store.nextGeneration(this);
  try{
   zongHandler.reset();
   Store.setActive(this,true,ZongLogic.MODE_ZONG,false);startLoop();
   i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
   try{startActivity(i);}catch(Exception e){
    Store.setActive(this,false);
    Store.setPartFailure(this,"zong","Could not open MyZong.");
    Store.log(this,"MyZong startActivity failed: "+e.getMessage());
    return false;}
  }finally{claimStarting=false;}
  toast("Claiming Free Zong MBs… Do not touch screen.");
  Store.log(this,"MyZong opened; work started");
  return true;
 }
 void zongFinish(String msg){
  Store.setPartFailure(this,"zong",msg);
  Store.setActive(this,false);
  Store.log(this,msg);
  toast(QuizLogic.shortFailure(msg));
 }
 void zongSuccessHome(String msg){
  boolean ok=performGlobalAction(GLOBAL_ACTION_HOME);
  Store.log(this,"Zong HOME action "+(ok?"ok":"returned false"));
  Store.p(this).edit().remove("zong_fail").remove("zong_fail_date").commit();
  Store.setActive(this,false);
  Store.log(this,msg);
  toast(msg);
 }
 void zongScrollDown(AccessibilityNodeInfo root){scrollStep(root,"zong");}
 synchronized boolean beginClaim(){return beginClaim(false,QuizLogic.MODE_ALL);}
 // App-only single-part buttons (v2.8): MODE_FREE runs only Free MBs,
 // MODE_QUIZ runs only the Play & Win quiz. Main Claim / Re-check /
 // widget stay MODE_ALL, unchanged.
 synchronized boolean beginClaim(int mode){return beginClaim(false,mode);}
 synchronized boolean beginClaim(boolean forceRecheck){return beginClaim(forceRecheck,QuizLogic.MODE_ALL);}
 synchronized boolean beginClaim(boolean forceRecheck,int mode){
  Store.migrate(this);
  final int runMode=QuizLogic.normalizeMode(mode);
  if(claimStarting||Store.running(this))return false;
  // Blocked only by the proof this mode needs (ALL: both, as before;
  // single-part: only its own part, the other part is not run).
  if(!forceRecheck&&QuizLogic.startBlocked(runMode,
   Store.claimedToday(this,"free_mbs_claimed_date"),
   Store.claimedToday(this,"quiz_claimed_date")))return false;
  if(!A11yCheck.reallyOn(this)){Store.setFailure(this,"Accessibility is OFF. Turn it ON first.");return false;}
  Intent i=getPackageManager().getLaunchIntentForPackage(Config.TELENOR_PACKAGE);
  if(i==null){Store.setFailure(this,"My Telenor app not found.");Store.log(this,"My Telenor not installed");return false;}
  // Fixes H25: clear proofs only after startActivity succeeds (below).
  claimStarting=true;
  final int gen=Store.nextGeneration(this);
  try{
   if(forceRecheck)Store.clearClaimedProofs(this);
   Store.clearProgress(this); // Fixes C13: fresh run resets persisted progress
   Store.setActive(this,true,runMode,forceRecheck);startLoop();
   i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
   try{startActivity(i);}catch(Exception e){
    // Fixes C8/H25: launch failed -> honest failure, no flag wedge, no
    // cleared proofs without a real run.
    Store.setActive(this,false);
    Store.setFailure(this,"Could not open My Telenor. Open it manually and retry.");
    Store.log(this,"startActivity failed: "+e.getMessage());
    return false;}
  }finally{claimStarting=false;}
  toast(runMode==QuizLogic.MODE_FREE?"Claiming Free MBs… Do not touch screen."
   :runMode==QuizLogic.MODE_QUIZ?"Playing Play & Win… Do not touch screen."
   :"Claiming… Do not touch screen.");
  Store.log(this,"My Telenor opened once; work started immediately ("+QuizLogic.modeName(runMode)+")");
  if(runMode==QuizLogic.MODE_FREE){answersLoadingNow=false;answersLoadError="";return true;} // Free only: no quiz, no answers load
  // Load answers in parallel; Free MBs work does not wait for network,
  // while quizStage waits cleanly for this load before reading todayAnswers().
  answersLoadingNow=true;answersLoadError="";
  new Thread(()->{
   try{
    String msg=AnswersLoader.load(this);Store.log(this,msg);
    if(gen!=Store.generation(this))return;
    if(!A11yCheck.reallyOn(this))Store.log(this,"Accessibility turned OFF after start");
   }catch(Exception e){
    // Do NOT setFailure here: that stops the whole run. Free MBs can
    // still claim; quiz stage stops honestly if answers are missing.
    if(gen==Store.generation(this)){
     answersLoadError=e.getMessage()==null?"Answer load failed":e.getMessage();
     Store.log(this,"Answers: "+answersLoadError);
    }
   }finally{
    // Fixes M1: always clear loading flag if still our generation.
    if(gen==Store.generation(this))answersLoadingNow=false;
   }
  }).start();
  return true;
 }
 private long lastTap=0,nextAllowed=0,runStarted=0,stageSince=0,lastProgressAt=0,wrongPkgSince=0,unsureSince=0,backSentAt=0,answersWaitSince=0;
 private int answered=0,scrolls=0,stuckScrolls=0,freeClaimTried=0,homeBacks=0,homeTaps=0,noProgressRetries=0,quizClaimTried=0,closeXTried=0,lastStage=99;
 private final Set<Integer> usedAnswers=new HashSet<>();
 private String lastScreen="",lastQuestionNorm="",scrollFromHash="";
 private boolean awaitingNext=false,loopRunning=false,orderFallbackLogged=false,pendingQuizClose=false,pendingFreeOkClose=false,scrollUpMode=false,scrollFlipped=false;
 private int freeOkTried=0;
 // Pending Back verification: 0 none, 1 Back sent, 2 back-arrow tapped,
 // 3 Home tab tapped. Escalates only if the screen did not change.
 private int backStep=0; private String backFromHash="";
 private final Handler handler=new Handler(Looper.getMainLooper());
 private final Runnable loop=new Runnable(){public void run(){
   if(!Store.active(QuizAccessibilityService.this)){loopRunning=false;return;}
   process();
   if(Store.active(QuizAccessibilityService.this))handler.postDelayed(this,450);
   else loopRunning=false;
 }};
 // stages: -1 home recovery, 0 go Free MBs, 1 in Free MBs, 2 go Play&Win/quiz, 3 quiz, 4 finishing
 public void onServiceConnected(){instance=this;Store.migrate(this);Store.p(this).edit().putBoolean("a11y",true).apply();Store.log(this,"Accessibility connected");Store.updateWidget(this);if(Store.active(this))startLoop();}
 public void onInterrupt(){}
 public void onDestroy(){if(instance==this)instance=null;Store.p(this).edit().putBoolean("a11y",false).apply();handler.removeCallbacks(loop);loopRunning=false;
  if(Store.active(this))Store.setFailure(this,"Accessibility turned OFF.");
  Store.updateWidget(this);super.onDestroy();}
 public void onAccessibilityEvent(AccessibilityEvent e){
  if(DnsEngine.hasPending(this)){
   AccessibilityNodeInfo dr=getRootInActiveWindow();
   if(dr!=null){try{String dp=dr.getPackageName()==null?"":dr.getPackageName().toString();
    if(DnsHandler.isSettingsPackage(dp)){List<AccessibilityNodeInfo> ow=new ArrayList<>(),ns=new ArrayList<>();
     collect(dr,ns,ow);StringBuilder sb=new StringBuilder();
     for(AccessibilityNodeInfo n:ns){String t=text(n);if(!t.isEmpty())sb.append(t).append(" | ");}
     dnsHandler.process(this,dr,ns,sb.toString(),System.currentTimeMillis());
     for(AccessibilityNodeInfo n:ow){try{n.recycle();}catch(Exception ignored){}}return;}}finally{try{dr.recycle();}catch(Exception ignored){}}}
  }
  if(!Store.active(this))return;
  startLoop();
  long now=System.currentTimeMillis();
  if(now-lastTap<250)return; // handler loop still re-checks a static screen
  process();
 }
 private void startLoop(){if(!loopRunning){loopRunning=true;handler.postDelayed(loop,450);}}
 private void resetRun(long started){
  runStarted=started;
  // Fixes C13: restore persisted quiz progress across service restarts.
  answered=Store.answeredCount(this);usedAnswers.clear();
  String csv=Store.usedAnswersCsv(this);
  if(!csv.isEmpty())for(String p:csv.split(",")){try{usedAnswers.add(Integer.parseInt(p.trim()));}catch(Exception ignored){}}
  scrolls=0;stuckScrolls=0;freeClaimTried=0;homeBacks=0;
  homeTaps=0;noProgressRetries=0;quizClaimTried=0;closeXTried=0;awaitingNext=false;
  orderFallbackLogged=false;pendingQuizClose=false;pendingFreeOkClose=false;freeOkTried=0;scrollUpMode=false;scrollFlipped=false;
  lastQuestionNorm="";backStep=0;unsureSince=0;wrongPkgSince=0;answersWaitSince=0;
  lastTap=0;nextAllowed=0;stageSince=System.currentTimeMillis();lastProgressAt=stageSince;lastStage=99;
 }
 private void persistProgress(){
  Store.setAnsweredCount(this,answered);
  StringBuilder b=new StringBuilder();for(int i:usedAnswers){if(b.length()>0)b.append(",");b.append(i);}
  Store.setUsedAnswersCsv(this,b.toString());
 }
 private void process(){
  if(inProcess)return;inProcess=true; // Fixes M2
  AccessibilityNodeInfo root=null;
  List<AccessibilityNodeInfo> owned=new ArrayList<>(); // Fixes C3: recycle in finally
  try{
  if(!Store.active(this))return;
  long started=Store.safeLong(this,"started",0),now=System.currentTimeMillis();
  if(started!=runStarted)resetRun(started);
  if(now-started>240000){finish("Stopped: 4 minute limit");return;}
  if(now<nextAllowed)return;
  int stage=Store.stage(this);
  // Fixes C12: stage 4 is terminal; never run quiz logic on it. If a
  // stale run is somehow still active at stage 4, stop cleanly.
  if(stage==4){finish("Done.");return;}
  if(stage!=lastStage){lastStage=stage;stageSince=now;scrolls=0;stuckScrolls=0;scrollUpMode=false;scrollFlipped=false;noProgressRetries=0;lastProgressAt=now;}
  long stageLimit=stage==3?150000:stage<0?70000:50000;
  if(now-stageSince>stageLimit){finish("Stopped: timeout in stage "+stage+". Send debug report.");return;}
  root=getRootInActiveWindow();
  String pkg=(root==null||root.getPackageName()==null)?"":root.getPackageName().toString();
  if(Store.runMode(this)==ZongLogic.MODE_ZONG){
   if(!Config.ZONG_PACKAGE.equals(pkg)){
    if(wrongPkgSince==0)wrongPkgSince=now;
    if(now-wrongPkgSince>25000)zongFinish("Zong stopped: MyZong did not open.");
    return;
   }
   wrongPkgSince=0;
   List<AccessibilityNodeInfo> zn=new ArrayList<>();collect(root,zn,owned);
   StringBuilder za=new StringBuilder();
   for(AccessibilityNodeInfo n:zn){String t=text(n);if(!t.isEmpty())za.append(t).append(" | ");}
   zongHandler.process(this,root,zn,za.toString(),now);
   return;
  }
  if(!Config.TELENOR_PACKAGE.equals(pkg)){
   if(wrongPkgSince==0)wrongPkgSince=now;
   if(now-wrongPkgSince>25000){
    // Fixes H28: try one reopen of My Telenor before giving up.
    if(noProgressRetries<2){noProgressRetries++;wrongPkgSince=now;
     Intent i=getPackageManager().getLaunchIntentForPackage(Config.TELENOR_PACKAGE);
     if(i!=null){i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
      try{startActivity(i);Store.log(this,"My Telenor lost; reopened ("+noProgressRetries+"/2)");}catch(Exception ignored){}}}
    else finish("Stopped: My Telenor did not come to front after two opens. Send debug report.");
    return;}
   return;
  }
  wrongPkgSince=0;
  // owned list declared outside try so early returns recycle cleanly
  List<AccessibilityNodeInfo> nodes=new ArrayList<>();collect(root,nodes,owned);
  List<String> texts=new ArrayList<>();StringBuilder all=new StringBuilder();
  for(AccessibilityNodeInfo n:nodes){String t=text(n);texts.add(t);if(!t.isEmpty())all.append(t).append(" | ");}
  String screen=all.toString(),low=QuizLogic.norm(screen);
  // Fixes H15: throttle debug-dump writes to ~2s (was every 450ms tick).
  if(!screen.equals(lastScreen)||now-lastProgressAt>2000)
   Store.p(this).edit().putString("detected_screen",QuizLogic.classify(screen))
     .putString("screen_dump",dump(nodes)).apply();
  if(QuizLogic.looksUrdu(screen)){finish("Stopped: My Telenor language looks Urdu. Choose English in My Telenor, then retry.");return;}
  // During home recovery (stage < 0), let homeRecovery evaluate HOME_GRACE_MS
  // even on splash/loading screens so a stuck splash still finishes cleanly.
  if(QuizLogic.isLoading(screen)&&stage>=0){lastProgressAt=now;return;}
  if(QuizLogic.isFreeMbsCongratsPopup(screen)&&Store.runMode(this)!=QuizLogic.MODE_QUIZ&&stage<=1){
   freeStage(nodes,root,screen,stage);return;}
  if(QuizLogic.isPopup(screen)){
   for(AccessibilityNodeInfo n:nodes){String t=text(n),a=QuizLogic.cleanLabel(t);
    if((a.equals("not now")||a.equals("maybe later")||a.equals("skip")||a.equals("close")||a.equals("later")||a.equals("dismiss")||t.trim().equals("×")||t.trim().equals("✕"))&&tapSafeNode(n,root,false)){mark(1500);Store.log(this,"Closed popup");return;}}
   initiateBack(screen,"Back to close popup");return;}
  if(!screen.equals(lastScreen)){
   if(!scrollFromHash.isEmpty()){stuckScrolls=0;scrollFromHash="";}
   lastScreen=screen;lastProgressAt=now;noProgressRetries=0;
   // Fixes H14: store redacted last_screen.
   String ls=QuizLogic.redact(screen);
   Store.p(this).edit().putString("last_screen",ls.substring(0,Math.min(2000,ls.length()))).apply();
  }else if(!scrollFromHash.isEmpty()&&now-lastTap>1600){
   // Scroll finished and screen is identical: stuck, count it honestly.
   scrollFromHash="";stuckScrolls++;Store.log(this,"Scroll made no change ("+stuckScrolls+")");
   // If we hit the bottom once without finding the tile, flip direction once to scroll back up.
   if(stuckScrolls>=2&&!scrollFlipped){scrollFlipped=true;scrollUpMode=!scrollUpMode;stuckScrolls=0;scrolls=0;Store.log(this,"Reached scroll edge; reversing scroll direction");}
  }
  if(QuizLogic.isBlocked(screen)){finish("Stopped: login/OTP/captcha. Do it yourself.");return;}
  // Verify the last Back actually changed the screen before doing more.
  if(backStep>0){
   // Fixes H27: ignore countdown-timer ticks when verifying Back.
   if(QuizLogic.screenChangedSignificant(backFromHash,screen)){
    Store.log(this,"Back verified: screen changed");backStep=0;lastProgressAt=now;
   }else if(now-backSentAt>2200){
    escalateBack(nodes,root,screen);return;
   }else return; // still waiting for the change
  }
  int mode=Store.runMode(this);
  // Single-part runs never touch the other part: a Free-only run that
  // lands on Play & Win backs out via home recovery without marking Quiz
  // proof, and a Quiz-only run on Free MBs backs out without claiming Free MBs.
  if(mode==QuizLogic.MODE_FREE&&stage<=1&&QuizLogic.isAlreadyPlayed(screen)){
   Store.setStage(this,-1);homeRecovery(nodes,root,screen);return;}
  if(mode==QuizLogic.MODE_QUIZ&&stage==2&&QuizLogic.isFreeMbsScreen(screen)){
   Store.setStage(this,-1);homeRecovery(nodes,root,screen);return;}
  // Already-played / win proof screens only. A tapped button is not proof.
  // Free-only runs never mark Quiz proof (guarded above / by mode here).
  if(mode!=QuizLogic.MODE_FREE&&QuizLogic.isAlreadyPlayed(screen)){Store.markClaimed(this,"quiz_claimed_date");Store.log(this,"Quiz already claimed (proof screen)");afterQuizProof(screen);return;}
  // YOU WON + Claim Now is NOT proof yet: tap Claim Now (navy button).
  if(mode!=QuizLogic.MODE_FREE&&stage>=2&&QuizLogic.isQuizResult(screen)){
   if(quizClaimTried>=3){quizFinish("Quiz result: Claim Now tapped, no reward proof seen. Check My Telenor yourself.");return;}
   boolean foundClaim=false;
   for(AccessibilityNodeInfo n:nodes){String t=text(n);
    if(QuizLogic.claimNowAllowed(t,screen,true)){
     foundClaim=true;
     if(tapSafeNode(n,root,false,true)){quizClaimTried++;mark(2500);Store.log(this,"Quiz result: tapped Claim Now ("+quizClaimTried+"/3)");return;}
    }}
   if(foundClaim&&scrolls<3&&stuckScrolls<2){scrolls++;scrollStep(root,screen);mark(900);Store.log(this,"Quiz result: scrolling to Claim Now ("+scrolls+")");return;}
   return; // wait, never mark claimed here
  }
  // Congratulations / received reward: proof. Tap X top-right (max 2 tries), then home.
  if(mode!=QuizLogic.MODE_FREE&&stage>=2&&QuizLogic.isRewardReceived(screen)){
   Store.markClaimed(this,"quiz_claimed_date");Store.log(this,"Quiz reward received (proof)");
   if(closeXTried<2&&tapCloseX(nodes,root)){closeXTried++;pendingQuizClose=true;mark(800);Store.log(this,"Tapped X on reward screen ("+closeXTried+"/2)");return;}
   afterQuizProof(screen);return;
  }
  if(pendingQuizClose&&mode!=QuizLogic.MODE_FREE){pendingQuizClose=false;afterQuizProof(screen);return;}
  // Fixes C11: generic reward/mbs-added proof must not fire on a Free MBs
  // screen (prevents Free proof from marking Quiz claimed).
  if(mode!=QuizLogic.MODE_FREE&&stage>=2&&answered>0&&!QuizLogic.isFreeMbsScreen(screen)&&QuizLogic.isQuizProof(screen)){Store.markClaimed(this,"quiz_claimed_date");Store.log(this,"Quiz win proof screen");afterQuizProof(screen);return;}
  // No-progress retry: handler loop re-checks; after 12s static, retry once
  // per count (small scroll) and give up honestly after 3 retries.
  if(now-lastProgressAt>12000&&now-lastTap>12000){
   if(noProgressRetries>=3){
    if(stage<=1){Store.log(this,"No progress in Free MBs");
     freeDone(screen,"Stopped: screen not moving in Free MBs. Send debug report.");}
    else quizFinish("Stopped: screen not moving. Send debug report.");
    return;
   }
   noProgressRetries++;lastProgressAt=now;Store.log(this,"Retry "+noProgressRetries+"/3: screen static");
   if(stage==3){/* quiz retries only re-check; unsure logic below stops */}
   else {scrollDirectional(root,screen);mark(1400);return;}
  }
  if(stage<0){homeRecovery(nodes,root,screen);return;}
  if(stage<=1){freeStage(nodes,root,screen,stage);return;}
  if(stage==2){playStage(nodes,root,screen,texts,low);return;}
  quizStage(nodes,root,screen,texts,now);
  }finally{
   for(AccessibilityNodeInfo n:owned){try{n.recycle();}catch(Exception ignored){}}
   if(root!=null){try{root.recycle();}catch(Exception ignored){}}
   inProcess=false;
  }
 }
 private void homeRecovery(List<AccessibilityNodeInfo> nodes,AccessibilityNodeInfo root,String screen){
  int mode=Store.runMode(this);
  // Reopened already on a work screen: route there, do not demand Home.
  // Quiz-only runs never enter the Free MBs stage (back out below).
  if(mode!=QuizLogic.MODE_QUIZ&&QuizLogic.isFreeMbsScreen(screen)){Store.setStage(this,1);Store.log(this,"Already on Free MBs screen");return;}
  long elapsed=System.currentTimeMillis()-stageSince;
  int action=QuizLogic.homeAction(screen,elapsed,homeTaps,homeBacks);
  if(action==QuizLogic.HOME_GO){Store.setStage(this,QuizLogic.homeGoStage(mode,Store.claimedToday(this,"free_mbs_claimed_date")));Store.log(this,"Home reached; scrolling to Rewards Zone if needed");return;}
  // Fixes C14: ALL mode reopened mid-quiz: route to quiz stage instead
  // of backing out to Home (which restarted Q1 with stale counters).
  if(mode==QuizLogic.MODE_ALL){
   if((QuizLogic.isQuizScreen(screen)&&!QuizLogic.norm(screen).contains("test your skills"))||answerVisible(nodes)){
    Store.setStage(this,3);Store.log(this,"Already on Play & Win quiz screen (ALL)");return;}
   if(QuizLogic.norm(screen).contains("test your skills")&&QuizLogic.isQuizScreen(screen)){
    Store.setStage(this,2);Store.log(this,"Already on Play & Win entry screen (ALL)");return;}
  }
  // Quiz-only run reopened on the Play & Win quiz screen: go straight to
  // stage 3 (quiz) if a question/answer is already visible, or stage 2 only
  // for the "Test Your Skills" entry screen.
  if(mode==QuizLogic.MODE_QUIZ){
   if((QuizLogic.isQuizScreen(screen)&&!QuizLogic.norm(screen).contains("test your skills"))||answerVisible(nodes)){
    Store.setStage(this,3);Store.log(this,"Already on Play & Win quiz screen");return;}
   if(QuizLogic.norm(screen).contains("test your skills")){
    Store.setStage(this,2);Store.log(this,"Already on Play & Win entry screen");return;}
  }
  // Single-part run reopened on the other part's screen: Back out to
  // Home (verified/escalated by the back machinery, capped), then route
  // to this run's part only. Never claim the other part.
  boolean wrongPart=(mode==QuizLogic.MODE_QUIZ&&QuizLogic.isFreeMbsScreen(screen))
   ||(mode==QuizLogic.MODE_FREE&&(QuizLogic.isQuizScreen(screen)||QuizLogic.norm(screen).contains("test your skills")));
  if(wrongPart){
   if(homeBacks>=QuizLogic.HOME_MAX_BACKS){finish("Stopped: could not reach My Telenor Home. Send debug report.");return;}
   homeBacks++;
   initiateBack(screen,mode==QuizLogic.MODE_QUIZ?"Back from Free MBs for Play & Win":"Back from Play & Win for Free MBs");
   return;}
  if(action==QuizLogic.HOME_TAP){
   homeTaps++;
   if(tapExact(nodes,root,"home",true))Store.log(this,"Tapped Home tab ("+homeTaps+"/2)");
   else Store.log(this,"Home tab tap not accepted ("+homeTaps+"/2), still waiting");
   mark(1800);return;}
  if(action==QuizLogic.HOME_BACK){
   homeBacks++;
   initiateBack(screen,"Back to reach My Telenor Home ("+homeBacks+"/"+QuizLogic.HOME_MAX_BACKS+")");
   return;}
  if(action==QuizLogic.HOME_FINISH){
   // Only after the full grace: no repeated Back/reopen loop, stop clearly.
   finish("Stopped: could not reach My Telenor Home. Send debug report.");return;}
  // HOME_WAIT: splash / Loading... / transition / unknown screen.
  lastProgressAt=System.currentTimeMillis();
 }
 private void freeStage(List<AccessibilityNodeInfo> nodes,AccessibilityNodeInfo root,String screen,int stage){
  // After tapping OK on the Congratulations popup, proceed immediately to
  // Back -> Home -> Play & Win (or mobile home in FREE-only mode).
  if(pendingFreeOkClose&&!QuizLogic.isFreeMbsCongratsPopup(screen)){
   pendingFreeOkClose=false;
   Store.log(this,"Free MBs: Congratulations popup closed; continuing");
   freeDone(screen,null);
   return;
  }
  if(QuizLogic.isFreeMbsCongratsPopup(screen)){
   Store.setStage(this,1);
   Store.markClaimed(this,"free_mbs_claimed_date");
   if(freeOkTried<3){
    if(tapPopupOkOrClose(nodes,root)){
     freeOkTried++;pendingFreeOkClose=true;mark(900);
     Store.log(this,"Free MBs: claimed (Congratulations popup), tapped OK/close ("+freeOkTried+"/3)");
     return;
    }
    freeOkTried++;mark(600);
    Store.log(this,"Free MBs: Congratulations popup visible, OK button not tapped yet ("+freeOkTried+"/3)");
    return;
   }
   pendingFreeOkClose=false;
   Store.log(this,"Free MBs: claimed (Congratulations popup), moving on");
   toast("Free MBs claimed ✓");
   freeDone(screen,null);
   return;
  }
  if(QuizLogic.isFreeMbsScreen(screen)){
   Store.setStage(this,1);
   if(QuizLogic.isFreeMbsProof(screen)){Store.markClaimed(this,"free_mbs_claimed_date");Store.log(this,"Free MBs already claimed (proof screen)");toast("Free MBs already claimed");freeDone(screen,null);return;}
   if(freeClaimTried>=4){Store.setPartFailure(this,"free","Free MBs failed: no proof after tap.");Store.log(this,"Free MBs: tapped 4 times but no proof screen, NOT marked claimed");freeDone(screen,"Free MBs failed: no proof after tap.");return;}
   if(freeClaimTried>0){
    for(AccessibilityNodeInfo n:nodes){String t=text(n),a=QuizLogic.cleanLabel(t);
     if((a.equals("ok")||a.equals("confirm")||a.equals("got it")||a.equals("yes")||a.equals("done"))&&tapSafeNode(n,root,false)){mark(2500);Store.log(this,"Free MBs: tapped confirmation "+t);return;}}
   }
   java.util.List<String> ts=new ArrayList<>();for(AccessibilityNodeInfo n:nodes)ts.add(text(n));
   int todayDay=QuizLogic.todayFreeDay(ts);
   int dayCenterY=findDayRowCenterY(nodes,todayDay);
   // v2.12: pick CLAIM vertically aligned with today's DAY row, never hidden availed-row buttons.
   AccessibilityNodeInfo claimNode=findBestFreeClaimNode(nodes,root,screen,dayCenterY);
   if(claimNode!=null){
    Rect cr=new Rect();claimNode.getBoundsInScreen(cr);
    boolean tapped=false;String method="";
    if(freeClaimTried==0){tapped=tapGestureSafe(claimNode,root,true);method="gesture-center";}
    else if(freeClaimTried==1){tapped=tapSafeNode(claimNode,root,false,true);method="action-click";}
    else if(freeClaimTried==2&&dayCenterY>0&&!QuizLogic.isFreeMbsProof(screen)){tapped=tapFreeClaimRowCoords(root,dayCenterY);method="row-right-coords";}
    else{tapped=tapGestureSafe(claimNode,root,true);method="gesture-retry";}
    if(!tapped&&!QuizLogic.isFreeMbsProof(screen)){tapped=dispatchTapAt(cr.centerX(),cr.centerY(),"free-claim-direct");method="direct-center";}
    if(tapped){mark(3000);freeClaimTried++;Store.log(this,"Free MBs: "+method+" DAY "+todayDay+" en="+claimNode.isEnabled()+" click="+claimNode.isClickable()+" ["+cr.left+","+cr.top+","+cr.right+","+cr.bottom+"] (try "+freeClaimTried+"/4)");return;}
   }
   // ECC gate v2.16: no blind row tap without a visible CLAIM node, and
   // scrolling stays allowed between tap tries (scroll-down CLAIM fix).
   if(scrolls<10&&stuckScrolls<2){scrolls++;scrollDirectional(root,screen);mark(1100);Store.log(this,"Free MBs: scrolling to CLAIM ("+scrolls+", tries "+freeClaimTried+")");return;}
   freeDone(screen,"Free MBs failed: claim button not found.");return;
  }
  // Home: tap Free MBs tile only when fully visible above the bottom bar and not a top header.
  // Fixes M7: no unsafe findContains fallback (could tap header/promo).
  AccessibilityNodeInfo tile=findContentTile(nodes,root,"free mbs",true);
  if(tile!=null){
   if(tileVisible(tile,root)){if(tap(tile)){Store.setStage(this,1);mark(900);Store.log(this,"Opened Free MBs");}return;}
   if(scrolls<6&&stuckScrolls<2){scrolls++;scrollDirectional(root,screen);mark(1200);Store.log(this,"Free MBs tile behind bottom bar, scrolling to reveal ("+scrolls+")");return;}
   Store.log(this,"Free MBs tile still not safely visible");giveUpFree("Stopped: Free MBs tile not safely visible. Send debug report.");return;
  }
  if(scrolls<6&&stuckScrolls<2){scrolls++;scrollDirectional(root,screen);mark(600);Store.log(this,"Scrolling to Rewards Zone, checking each scroll ("+scrolls+")");return;}
  Store.log(this,"Free MBs tile not found");giveUpFree("Stopped: Free MBs tile not found. Send debug report.");
 }
 private int findDayRowCenterY(List<AccessibilityNodeInfo> nodes,int day){
  if(day<=0)return 0;String needle="day "+day;
  for(AccessibilityNodeInfo n:nodes){String t=text(n),a=QuizLogic.norm(t);
   if(QuizLogic.isTitleOnly(t)||a.contains("availed")||a.contains("collected"))continue;
   if(a.equals(needle)||a.startsWith(needle+" ")||a.contains(" "+needle+" ")){
    Rect r=new Rect();n.getBoundsInScreen(r);
    if(r.width()>0&&r.height()>0&&r.centerY()>0)return r.centerY();}}
  return 0; }
 // Free MBs screen has no bottom nav bar and only a thin top app bar (~10%),
 // so allow CLAIM buttons across 8%–96% height even after scrolling down.
 private boolean freeBoundsSafe(int top,int bottom,int screenH,int barTop){
  if(screenH<=0||bottom<=top)return false;
  int minTop=(int)(screenH*0.08);
  int maxBot=barTop>0?barTop:(int)(screenH*0.96);
  return bottom>minTop&&top<maxBot&&((top+bottom)/2)>minTop&&((top+bottom)/2)<maxBot;
 }
 private AccessibilityNodeInfo findBestFreeClaimNode(List<AccessibilityNodeInfo> nodes,AccessibilityNodeInfo root,String screen,int dayCenterY){
  Rect rb=new Rect();root.getBoundsInScreen(rb);int barTop=bottomBarTop(root);
  List<AccessibilityNodeInfo> cands=new ArrayList<>();
  for(AccessibilityNodeInfo n:nodes){String t=text(n);
   if(!QuizLogic.isClaimButton(t)&&!QuizLogic.claimNowAllowed(t,screen,false))continue;
   Rect r=new Rect();n.getBoundsInScreen(r);
   if(r.width()<=0||r.height()<=0||r.right<=0||r.left>=rb.width())continue;
   if(!freeBoundsSafe(r.top,r.bottom,rb.height(),barTop))continue;
   cands.add(n);}
  if(cands.isEmpty())return null;
  if(dayCenterY<=0&&cands.size()>1)return null; // ambiguous: scroll, never guess wrong day
  int[] ys=new int[cands.size()];
  for(int i=0;i<cands.size();i++){Rect r=new Rect();cands.get(i).getBoundsInScreen(r);ys[i]=r.centerY();}
  int idx=QuizLogic.closestClaimIndex(ys,dayCenterY);
  return idx>=0?cands.get(idx):cands.get(0); }
 private boolean tapFreeClaimRowCoords(AccessibilityNodeInfo root,int dayCenterY){
  Rect rb=new Rect();root.getBoundsInScreen(rb);
  if(rb.width()<=0||rb.height()<=0||dayCenterY<=0)return false;
  if(!freeBoundsSafe(dayCenterY-20,dayCenterY+20,rb.height(),bottomBarTop(root)))return false;
  return dispatchTapAt((int)(rb.width()*0.86f),dayCenterY,"free-row"); }
 // Tap the OK button inside the Free MBs "Congratulations" popup (works
 // regardless of day/position/amount), falling back to direct center tap
 // or top-right X close icon.
 private boolean tapPopupOkOrClose(List<AccessibilityNodeInfo> nodes,AccessibilityNodeInfo root){
  for(AccessibilityNodeInfo n:nodes){
   String t=text(n);
   if(QuizLogic.isOkButton(t)&&!QuizLogic.isForbidden(t)){
    Rect r=new Rect();n.getBoundsInScreen(r);
    if(r.width()<=0||r.height()<=0)continue;
    if(tapSafeNode(n,root,false))return true;
    if(dispatchTapAt(r.centerX(),r.centerY(),"free-congrats-ok"))return true;
   }
  }
  return tapCloseX(nodes,root);
 }
 private boolean tapGestureSafe(AccessibilityNodeInfo n,AccessibilityNodeInfo root,boolean allowClaimNow){
  String t=text(n);
  if(QuizLogic.isForbidden(t)&&!(allowClaimNow&&QuizLogic.labelEquals(t,"claim now")))return false;
  if(!isNodeEnabled(n))return false;
  Rect r=new Rect();n.getBoundsInScreen(r);Rect rb=new Rect();root.getBoundsInScreen(rb);
  if(r.width()<=0||r.height()<=0||r.right<=0||r.left>=rb.width())return false;
  if(!freeBoundsSafe(r.top,r.bottom,rb.height(),bottomBarTop(root)))return false;
  return dispatchTapAt(r.centerX(),r.centerY(),t); }
 boolean dispatchTapAt(int x,int y,final String label){
  if(x<=0||y<=0)return false;
  Path path=new Path();path.moveTo(x,y);path.lineTo(x+1,y+1);
  return dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path,0,60)).build(),
   new GestureResultCallback(){public void onCancelled(GestureDescription gd){Store.log(QuizAccessibilityService.this,"Gesture cancelled at ("+x+","+y+") for "+label);}},null); }
 private void playStage(List<AccessibilityNodeInfo> nodes,AccessibilityNodeInfo root,String screen,List<String> texts,String low){
  // CRITICAL: Check if we are ALREADY on the Play & Win quiz screen BEFORE
  // looking for the "Play & Win" tile. The quiz screen has a top-bar header
  // titled "Play & Win", which previously caused an infinite self-tap loop.
  if(!QuizLogic.isHomeScreen(screen)
     &&((QuizLogic.isQuizScreen(screen)&&!low.contains("test your skills"))
        ||answerVisible(nodes)
        ||(!QuizLogic.extractQuestionCandidate(texts).isEmpty()&&(low.contains("play win")||low.contains("play and win"))))){
   Store.setStage(this,3);Store.log(this,"Quiz screen ready; entering quiz stage");return;
  }
  AccessibilityNodeInfo tile=findContains(nodes,"test your skills");
  // Only search for the "Play & Win" tile on Home, and never match a top app-bar header.
  if(tile==null&&QuizLogic.isHomeScreen(screen))tile=findContentTile(nodes,root,"play win",true);
  if(tile==null&&QuizLogic.isHomeScreen(screen))tile=findContentTile(nodes,root,"play and win",true);
  if(tile!=null){
   if(tileVisible(tile,root)){
    if(tap(tile)){mark(1100);Store.log(this,"Opened "+text(tile));
     if(QuizLogic.norm(text(tile)).contains("test your skills"))Store.setStage(this,3);}
    return;
   }
   if(scrolls<6&&stuckScrolls<2){scrolls++;scrollDirectional(root,screen);mark(1200);Store.log(this,"Play & Win tile behind bottom bar, scrolling to reveal ("+scrolls+")");return;}
   quizFinish("Stopped: Play & Win tile not safely visible. Send debug report.");return;
  }
  // Quiz entry screen with a Start/Play button and no question yet.
  // Fixes M9: only tap Start/Play when the screen looks like a quiz entry
  // screen (not an arbitrary Home button). claimNow still blocked inside tap().
  boolean quizContext=QuizLogic.isQuizScreen(screen)||QuizLogic.norm(screen).contains("test your skills");
  if(quizContext)for(AccessibilityNodeInfo n:nodes){String t=text(n),a=QuizLogic.cleanLabel(t);
   if((a.equals("start quiz")||a.equals("start")||a.equals("play now"))&&tapSafeNode(n,root,false)){Store.setStage(this,3);mark(900);Store.log(this,"Clicked quiz entry: "+t);return;}}
  if(scrolls<6&&stuckScrolls<2){scrolls++;scrollDirectional(root,screen);mark(600);Store.log(this,"Scrolling to Play & Win, checking each scroll ("+scrolls+")");return;}
  quizFinish("Stopped: Play & Win / quiz not found. Send debug report.");
 }
 private void quizStage(List<AccessibilityNodeInfo> nodes,AccessibilityNodeInfo root,String screen,List<String> texts,long now){
  // Wait for an in-flight background answers fetch instead of failing immediately
  // or falling back to yesterday's cached answers.
  if(answersLoadingNow){
   if(answersWaitSince==0)answersWaitSince=now;
   if(now-answersWaitSince<15000){lastProgressAt=now;return;}
   quizFinish("Stopped: timed out loading today's answers.");return;
  }
  answersWaitSince=0;
  JSONArray ans=Store.todayAnswers(this);
  if(ans.length()==0){
   String why=answersLoadError.isEmpty()?"Stopped: today's answers not loaded.":("Stopped: "+answersLoadError);
   quizFinish(why);return;
  }
  String candidate=QuizLogic.extractQuestionCandidate(texts);
  String candNorm=QuizLogic.norm(candidate);
  // Handle awaitingNext BEFORE answered >= ans.length() so Q5's Next/Submit
  // button is clicked cleanly without prematurely consuming quizClaimTried.
  if(awaitingNext&&!candNorm.isEmpty()&&candNorm.equals(lastQuestionNorm)){
   for(AccessibilityNodeInfo n:nodes){String t=text(n);
    if(QuizLogic.isNext(t)&&!QuizLogic.labelEquals(t,"claim")&&tapSafeNode(n,root,false)){awaitingNext=false;mark(900);Store.log(this,"Clicked Next");return;}}
   return; // wait for Next to become enabled or auto-advance
  }
  if(awaitingNext&&!candNorm.isEmpty()&&!candNorm.equals(lastQuestionNorm))awaitingNext=false;
  if(awaitingNext&&candNorm.isEmpty()){
   for(AccessibilityNodeInfo n:nodes){String t=text(n);
    if(QuizLogic.isNext(t)&&!QuizLogic.labelEquals(t,"claim")&&tapSafeNode(n,root,false)){awaitingNext=false;mark(900);Store.log(this,"Clicked Next");return;}}
   return;
  }
  if(answered>=ans.length()){
   if(quizClaimTried>=3){quizFinish("Answers done, but no win proof screen seen. NOT marked claimed. Check My Telenor yourself.");return;}
   // Fixes M10: only tap result Claim Now when the screen actually looks
   // like a quiz result/win screen (or explicit quiz claim context), never
   // an arbitrary "Claim Now" ad.
   boolean resultContext=QuizLogic.isQuizResult(screen)||QuizLogic.isRewardReceived(screen)||QuizLogic.isAlreadyPlayed(screen)||QuizLogic.isQuizScreen(screen);
   for(AccessibilityNodeInfo n:nodes){String t=text(n);
    boolean ok=(QuizLogic.claimNowAllowed(t,screen,true))
     ||(resultContext&&QuizLogic.isNext(t)&&!QuizLogic.labelEquals(t,"play"));
    if(ok&&tapSafeNode(n,root,false,true)){quizClaimTried++;mark(2000);Store.log(this,"Clicked: "+t+" (waiting for win proof "+quizClaimTried+"/3)");return;}}
   if(quizClaimTried>0)return;
   quizFinish("Answers done, no Claim/Next button found. NOT marked claimed. Check My Telenor yourself.");return;
  }
  List<String> qtexts=new ArrayList<>();
  for(int i=0;i<ans.length();i++){JSONObject o=ans.optJSONObject(i);qtexts.add(o==null?"":o.optString("question_text"));}
  int idx=QuizLogic.matchQuestion(candidate,qtexts,usedAnswers);
  if(idx==-2){
   // Fixes C9: order fallback ONLY for manual answers (user typed them in
   // order). Remote answers without question_text must stop — never guess.
   if(Store.answersManualToday(this)){
    idx=answered;
    if(!orderFallbackLogged){orderFallbackLogged=true;Store.log(this,"Manual answers: using order fallback");}
   }else{
    if(unsureSince==0)unsureSince=now;
    if(now-unsureSince>5000)quizFinish("Stopped: today's answers lack question text. Not guessing.");
    return;
   }
  }
  if(idx<0||idx>=ans.length()){
   // Maybe quiz entry screen: Start/Play button, no question yet.
   if(candidate.isEmpty()){
    boolean quizCtx=QuizLogic.isQuizScreen(screen)||QuizLogic.norm(screen).contains("test your skills");
    if(quizCtx)for(AccessibilityNodeInfo n:nodes){String t=text(n),a=QuizLogic.cleanLabel(t);
     if((a.equals("start quiz")||a.equals("play")||a.equals("start"))&&tapSafeNode(n,root,false)){mark(2000);Store.log(this,"Clicked: "+t);return;}}
   }
   if(unsureSince==0)unsureSince=now;
   if(now-unsureSince>7000)quizFinish("Stopped: question did not match today's answers safely. Not guessing.");
   return;
  }
  unsureSince=0;
  int progress=QuizLogic.parseQuestionProgress(screen);
  if(progress>0&&progress-1!=idx)Store.log(this,"Note: screen says Q"+progress+", question_text matched Q"+(idx+1)+"; trusting question_text");
  JSONObject o=ans.optJSONObject(idx);
  String correct=o==null?"":o.optString("correct_text");
  if(correct.trim().isEmpty()){quizFinish("Stopped: answer Q"+(idx+1)+" is empty.");return;}
  List<AccessibilityNodeInfo> hits=new ArrayList<>();
  // Fixes C10: do not block an exact option just because the answer text
  // contains a forbidden word (e.g. "rechargeable"). Exact textMatch is
  // itself the safety filter; isForbidden still applies inside tap()
  // unless it is the exact intended answer (tapExactAnswer below).
  for(AccessibilityNodeInfo n:nodes){String t=text(n);
   if(QuizLogic.textMatch(t,correct))hits.add(n);}
  // De-duplicate parent/child hits with (nearly) the same bounds.
  // Fixes M11: scale dedupe threshold to screen density (40px @mdpi).
  Rect rb0=new Rect();root.getBoundsInScreen(rb0);
  int densityDpi=getResources().getDisplayMetrics().densityDpi;
  int dedupePx=Math.max(16,(int)(40*(densityDpi/160f)));
  List<AccessibilityNodeInfo> uniq=new ArrayList<>();
  for(AccessibilityNodeInfo n:hits){Rect r=new Rect();n.getBoundsInScreen(r);boolean dup=false;
   for(AccessibilityNodeInfo u:uniq){Rect q=new Rect();u.getBoundsInScreen(q);
    if(Math.abs(q.centerX()-r.centerX())<dedupePx&&Math.abs(q.centerY()-r.centerY())<dedupePx)dup=true;}
   if(!dup)uniq.add(n);}
  if(uniq.size()>1){quizFinish("Stopped: answer '"+correct+"' matches more than one option. Not guessing.");return;}
  if(uniq.size()==1){
   if(!tapAnswerOption(uniq.get(0),root,correct)){
    if(scrolls<3&&stuckScrolls<2){scrolls++;scrollStep(root,screen);mark(1300);Store.log(this,"Answer option not safely visible, scrolling ("+scrolls+")");return;}
    quizFinish("Stopped: answer option not safely visible. Send debug report.");return;
   }
   usedAnswers.add(idx);answered++;persistProgress();awaitingNext=true;lastQuestionNorm=candNorm;scrolls=0;
   mark(750);Store.log(this,"Clicked answer Q"+(idx+1)+" ("+answered+"/"+ans.length()+"): "+correct);return;
  }
  // Correct option not on screen yet: scroll-check, then stop unsure.
  if(scrolls<3&&stuckScrolls<2){scrolls++;scrollStep(root,screen);mark(1300);Store.log(this,"Answer option not visible, scrolling ("+scrolls+")");return;}
  quizFinish("Stopped: correct option '"+correct+"' not found on screen. Not guessing.");
 }
 // Fixes C10: tap the exact intended answer even if its text contains a
 // forbidden substring (it is a quiz option, not a money button). Still
 // respects enabled/visible/bounds checks.
 private boolean tapAnswerOption(AccessibilityNodeInfo n,AccessibilityNodeInfo root,String correct){
  Rect r=new Rect();n.getBoundsInScreen(r);Rect rb=new Rect();root.getBoundsInScreen(rb);
  if(r.width()<=0||r.height()<=0)return false;
  if(!QuizLogic.tileSafe(r.top,r.bottom,rb.height(),bottomBarTop(root)))return false;
  if(!QuizLogic.textMatch(text(n),correct))return false; // double-check target
  if(!isNodeEnabled(n))return false;
  AccessibilityNodeInfo cur=n;
  for(int i=0;i<5&&cur!=null;i++){if(cur.isClickable()&&cur.isEnabled()&&cur.performAction(AccessibilityNodeInfo.ACTION_CLICK))return true;cur=copyParent(cur);}
  return dispatchTapAt(r.centerX(),r.centerY(),correct);
 }
 // --- Back with verification + escalation ---
 private void initiateBack(String screen,String why){
  backFromHash=screen;backStep=1;backSentAt=System.currentTimeMillis();mark(900);
  if(performGlobalAction(GLOBAL_ACTION_BACK))Store.log(this,why);
  else Store.log(this,why+" (Back action returned false)");
 }
 private void escalateBack(List<AccessibilityNodeInfo> nodes,AccessibilityNodeInfo root,String screen){
  Rect rb=new Rect();root.getBoundsInScreen(rb);
  if(backStep==1){
   backStep=2;backSentAt=System.currentTimeMillis();mark(900);
   for(AccessibilityNodeInfo n:nodes){String t=text(n);Rect r=new Rect();n.getBoundsInScreen(r);
    if(QuizLogic.isBackArrow(t)&&r.top<rb.height()/4&&tap(n)){Store.log(this,"Back did not change screen, tapped on-screen back arrow");return;}}
   Store.log(this,"Back did not change screen, no back arrow found");
   escalateBack(nodes,root,screen);return;
  }
  if(backStep==2){
   backStep=3;backSentAt=System.currentTimeMillis();mark(1200);
   if(QuizLogic.hasBottomNav(screen)&&tapExact(nodes,root,"home",true)){Store.log(this,"Back arrow did not change screen, tapped Home tab");return;}
   escalateBack(nodes,root,screen);return;
  }
  backStep=0;finish("Stopped: Back did not change the screen. Send debug report.");
 }
 // Free MBs part finished (proof or terminal failure). ALL: existing
 // route on to Play & Win. FREE-only: mobile home + stop, Quiz untouched.
 private void freeDone(String screen,String failMsg){
  if(Store.runMode(this)==QuizLogic.MODE_FREE){
   if(Store.claimedToday(this,"free_mbs_claimed_date"))
    goHomeFinish("Done. Free MBs only. Back to mobile home.");
   else{Store.setPartFailure(this,"free",failMsg);goHomeFinish(failMsg);}
   return;}
  backToPlay(screen,failMsg);}
 // Free MBs tile give-up on Home. ALL: existing route (stage 2, still on
 // Home, Play & Win next). FREE-only: record Free failure, home + stop.
 // Fixes H26: ALL mode also records Free failure for debug visibility.
 private void giveUpFree(String failMsg){
  Store.setPartFailure(this,"free",failMsg);
  if(Store.runMode(this)==QuizLogic.MODE_FREE){goHomeFinish(failMsg);return;}
  Store.setStage(this,2);}
 // Quiz part terminal failure. ALL: existing finish (stay, reason shown).
 // QUIZ-only: record Quiz failure only, mobile home + stop, Free untouched.
 private void quizFinish(String msg){
  if(Store.runMode(this)==QuizLogic.MODE_QUIZ){
   if(!Store.claimedToday(this,"quiz_claimed_date"))Store.setPartFailure(this,"quiz",msg);
   goHomeFinish(msg);return;}
  finish(msg);}
 private void backToPlay(String screen,String failMsg){
  if(Store.claimedToday(this,"quiz_claimed_date")){finish(Store.doneToday(this)?"Done.":(failMsg==null||failMsg.isEmpty()?"Free MBs not proved.":failMsg));return;}
  Store.setStage(this,2);initiateBack(screen,"Back to home for Play & Win");}
 private void afterQuizProof(String screen){
  int mode=Store.runMode(this);
  if(mode==QuizLogic.MODE_QUIZ){goHomeFinish("Done. Play & Win only. Back to mobile home.");return;}
  if(mode==QuizLogic.MODE_FREE){Store.setStage(this,-1);return;} // unreachable: quiz proof guarded by mode
  if(Store.doneToday(this)){toast("Claimed ✓");goMobileHomeStop();return;}
  toast("Quiz claimed — Free MBs still needed");
  Store.setStage(this,-1);initiateBack(screen,"Back to Home for Free MBs");}
 private boolean tapCloseX(List<AccessibilityNodeInfo> nodes,AccessibilityNodeInfo root){
  Rect rb=new Rect();root.getBoundsInScreen(rb);
  for(AccessibilityNodeInfo n:nodes){String t=text(n).trim(),a=QuizLogic.cleanLabel(t);Rect r=new Rect();n.getBoundsInScreen(r);
   boolean x=t.equals("×")||t.equals("✕")||t.equals("X")||a.equals("close");
   if(x&&r.centerX()>rb.width()*0.65&&r.centerY()<rb.height()*0.45&&tapSafeNode(n,root,false))return true;}
  return false;}
 private boolean answerVisible(List<AccessibilityNodeInfo> nodes){
  JSONArray ans=Store.todayAnswers(this);if(ans.length()==0)return false;
  for(int i=0;i<ans.length();i++){JSONObject o=ans.optJSONObject(i);if(o==null)continue;
   String c=o.optString("correct_text");
   for(AccessibilityNodeInfo n:nodes)if(QuizLogic.textMatch(text(n),c))return true;}
  return false;}
 private void toast(String s){handler.post(()->Toast.makeText(this,s,Toast.LENGTH_SHORT).show());}
 private void goMobileHomeStop(){goHomeFinish("Done. Back to mobile home.");}
 private void goHomeFinish(String s){mark(1200);boolean ok=performGlobalAction(GLOBAL_ACTION_HOME);Store.log(this,"HOME action "+(ok?"ok":"returned false"));Store.setStage(this,4);finish(s);}
 private void finish(String s){
  int mode=Store.runMode(this);
  boolean free=Store.claimedToday(this,"free_mbs_claimed_date");
  boolean quiz=Store.claimedToday(this,"quiz_claimed_date");
  // Single-part success: this part's proof alone is success. The other
  // part was not run, so it is never reported failed and its proof /
  // failure records stay untouched.
  if(QuizLogic.singleSuccess(mode,free,quiz)){
   Store.setActive(this,false);Store.log(this,s);
   toast(mode==QuizLogic.MODE_FREE?"Free MBs claimed ✓":"Quiz claimed ✓");return;}
  // Single-part failure updates only that part's failure record and preserves
  // the exact failure reason instead of overwriting it with a generic message.
  if(mode==QuizLogic.MODE_FREE&&!free){
   Store.setPartFailure(this,"free",s);Store.setFailure(this,s);
   Store.log(this,s);toast(QuizLogic.shortFailure(s));return;}
  if(mode==QuizLogic.MODE_QUIZ&&!quiz){
   Store.setPartFailure(this,"quiz",s);Store.setFailure(this,s);
   Store.log(this,s);toast(QuizLogic.shortFailure(s));return;}
  // Claimed ✓ only on proof (doneToday). Every other finish is a
  // retryable failure with one short reason shown in app + widget.
  // Fixes M44: partial-success messages keep the original reason appended.
  if(free&&quiz)Store.setActive(this,false);
  else if(quiz&&!free){
   String fs=s==null?"":s.trim();
   Store.setFailure(this,fs.toLowerCase(java.util.Locale.ROOT).startsWith("quiz claimed, free mbs failed")?fs:"Quiz claimed, Free MBs failed ("+QuizLogic.shortFailure(fs)+"). Tap to retry Free MBs.");
  }else if(free&&!quiz){
   String fs=s==null?"":s.trim();
   Store.setFailure(this,fs.toLowerCase(java.util.Locale.ROOT).startsWith("free mbs claimed, quiz failed")?fs:"Free MBs claimed, Quiz failed ("+QuizLogic.shortFailure(fs)+"). Tap to retry Quiz.");
  }
  else Store.setFailure(this,s);
  Store.log(this,s);toast((free&&quiz)?"Claimed ✓":QuizLogic.shortFailure(s));}
 private void mark(long wait){lastTap=System.currentTimeMillis();nextAllowed=lastTap+wait;lastProgressAt=lastTap;}
 private AccessibilityNodeInfo findExact(List<AccessibilityNodeInfo> nodes,String target){
  for(AccessibilityNodeInfo n:nodes){String t=text(n);if(!QuizLogic.isForbidden(t)&&QuizLogic.labelEquals(t,target))return n;}return null;}
 // Find an exact-label content tile while skipping top app-bar header titles.
 private AccessibilityNodeInfo findContentTile(List<AccessibilityNodeInfo> nodes,AccessibilityNodeInfo root,String target,boolean skipHeader){
  Rect rb=new Rect();root.getBoundsInScreen(rb);
  for(AccessibilityNodeInfo n:nodes){
   String t=text(n);
   if(QuizLogic.isForbidden(t)||!QuizLogic.labelEquals(t,target))continue;
   if(skipHeader){Rect r=new Rect();n.getBoundsInScreen(r);if(QuizLogic.isHeaderPosition(r.top,r.bottom,rb.height()))continue;}
   return n;
  }
  return null;
 }
 private AccessibilityNodeInfo findContains(List<AccessibilityNodeInfo> nodes,String target){
  for(AccessibilityNodeInfo n:nodes){String t=text(n);if(!QuizLogic.isForbidden(t)&&QuizLogic.norm(t).contains(target))return n;}return null;}
 private boolean tapExact(List<AccessibilityNodeInfo> nodes,AccessibilityNodeInfo root,String target,boolean bottomNavOk){
  AccessibilityNodeInfo n=findExact(nodes,target);return n!=null&&tapSafeNode(n,root,bottomNavOk);}
 // Content tiles must be fully above the bottom bar; bottom-nav buttons
 // themselves (Home tab) may sit in the bar but must be on screen.
 private boolean tileVisible(AccessibilityNodeInfo n,AccessibilityNodeInfo root){
  Rect r=new Rect();n.getBoundsInScreen(r);Rect rb=new Rect();root.getBoundsInScreen(rb);
  return QuizLogic.tileSafe(r.top,r.bottom,rb.height(),bottomBarTop(root));
 }
 private int bottomBarTop(AccessibilityNodeInfo root){
  // Fixes H15: accept pre-collected nodes when available to avoid O(n^2).
  List<AccessibilityNodeInfo> owned=new ArrayList<>();
  List<AccessibilityNodeInfo> nodes=new ArrayList<>();collect(root,nodes,owned);
  Rect rb=new Rect();root.getBoundsInScreen(rb);int top=0;
  for(AccessibilityNodeInfo n:nodes){String a=QuizLogic.norm(text(n));
   if(a.equals("packages")||a.equals("self service")||a.equals("infotainment")){
    Rect r=new Rect();n.getBoundsInScreen(r);
    if(r.top>rb.height()*0.6&&(top==0||r.top<top))top=r.top;}}
  for(AccessibilityNodeInfo n:owned){try{n.recycle();}catch(Exception ignored){}}
  return top;
 }
 private boolean tapSafeNode(AccessibilityNodeInfo n,AccessibilityNodeInfo root,boolean bottomNavOk){return tapSafeNode(n,root,bottomNavOk,false);}
 private boolean tapSafeNode(AccessibilityNodeInfo n,AccessibilityNodeInfo root,boolean bottomNavOk,boolean allowClaimNow){
  Rect r=new Rect();n.getBoundsInScreen(r);Rect rb=new Rect();root.getBoundsInScreen(rb);
  if(r.width()<=0||r.height()<=0)return false;
  // Fixes H11: horizontal bounds check (reject off-screen ViewPager pages).
  if(r.right<=0||r.left>=rb.width())return false;
  if(bottomNavOk){if(r.centerX()<0||r.centerY()<0||r.centerX()>rb.width()||r.centerY()>rb.height())return false;}
  else if(!QuizLogic.tileSafe(r.top,r.bottom,rb.height(),bottomBarTop(root)))return false;
  return tap(n,allowClaimNow);
 }
 private void scrollDirectional(AccessibilityNodeInfo root,String screen){
  if(scrollUpMode)scrollUpStep(root,screen);
  else scrollStep(root,screen);
 }
 private void scrollStep(AccessibilityNodeInfo root,String screen){
  scrollFromHash=screen;
  Rect r=new Rect();root.getBoundsInScreen(r);
  int x=r.centerX(),y1=(int)(r.height()*0.70),y2=(int)(r.height()*0.42);
  Path p=new Path();p.moveTo(x,y1);p.lineTo(x,y2);
  dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(p,0,320)).build(),null,null);
 }
 private void scrollUpStep(AccessibilityNodeInfo root,String screen){
  scrollFromHash=screen;
  Rect r=new Rect();root.getBoundsInScreen(r);
  int x=r.centerX(),y1=(int)(r.height()*0.38),y2=(int)(r.height()*0.72);
  Path p=new Path();p.moveTo(x,y1);p.lineTo(x,y2);
  dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(p,0,320)).build(),null,null);
 }
 // Fixes C3: track every child we fetch so process() can recycle them.
 private void collect(AccessibilityNodeInfo n,List<AccessibilityNodeInfo> o,List<AccessibilityNodeInfo> owned){
  if(n==null||o.size()>800)return;
  if(n.isVisibleToUser())o.add(n);
  for(int i=0;i<n.getChildCount();i++){
   AccessibilityNodeInfo c=n.getChild(i);
   if(c!=null){owned.add(c);collect(c,o,owned);}
  }
 }
 private String dump(List<AccessibilityNodeInfo> nodes){StringBuilder b=new StringBuilder();
  for(AccessibilityNodeInfo n:nodes){String t=text(n);if(t.isEmpty()&&n.getViewIdResourceName()==null)continue;
   Rect r=new Rect();n.getBoundsInScreen(r);
   b.append(QuizLogic.redact(t)).append(" | id=").append(n.getViewIdResourceName())
    .append(" click=").append(n.isClickable()).append(" en=").append(n.isEnabled()).append(" sel=").append(n.isSelected())
    .append(" [").append(r.left).append(",").append(r.top).append(",").append(r.right).append(",").append(r.bottom).append("]\n");
   if(b.length()>9000)break;}
  return b.toString();}
 private String text(AccessibilityNodeInfo n){CharSequence a=n.getText(),b=n.getContentDescription();return ((a==null?"":a.toString())+" "+(b==null?"":b.toString())).trim();}
 private AccessibilityNodeInfo copyParent(AccessibilityNodeInfo n){return n.getParent();}
 // Never gesture-tap a node that is explicitly disabled (e.g. grey "Next" button).
 // Fixes M5: deeper parent walk (5 -> 10).
 private boolean isNodeEnabled(AccessibilityNodeInfo n){
  if(n==null||!n.isEnabled())return false;
  if(n.isClickable())return true;
  AccessibilityNodeInfo cur=n.getParent();
  try{
  for(int i=0;i<6&&cur!=null;i++){
   if(cur.isClickable()){boolean en=cur.isEnabled();try{cur.recycle();}catch(Exception ignored){}return en;}
   AccessibilityNodeInfo next=cur.getParent();
   try{cur.recycle();}catch(Exception ignored){}
   cur=next;
  }
  }catch(Exception ignored){}
  return true;
 }
 private boolean tap(AccessibilityNodeInfo n){return tap(n,false);}
 private boolean tap(AccessibilityNodeInfo n,boolean allowClaimNow){
  String t=text(n);
  if(QuizLogic.isAdClaimNow(t)&&!allowClaimNow)return false;
  if(QuizLogic.isForbidden(t)&&!(allowClaimNow&&QuizLogic.labelEquals(t,"claim now")))return false;
  if(!isNodeEnabled(n))return false;
  Rect nr=new Rect();n.getBoundsInScreen(nr);
  if(nr.width()<=0||nr.height()<=0)return false;
  AccessibilityNodeInfo cur=n;
  List<AccessibilityNodeInfo> walked=new ArrayList<>();
  boolean ok=false;
  for(int i=0;i<5&&cur!=null;i++){
   if(cur!=n)walked.add(cur);
   if(cur.isClickable()&&cur.isEnabled()){
    Rect pr=new Rect();cur.getBoundsInScreen(pr);
    boolean sameBtn=(cur==n)||(pr.width()<=Math.max(nr.width()*2,nr.width()+140)&&pr.height()<=Math.max(nr.height()*3,nr.height()+120));
    if(sameBtn&&cur.performAction(AccessibilityNodeInfo.ACTION_CLICK)){ok=true;}
    break;
   }
   cur=cur.getParent();
  }
  for(AccessibilityNodeInfo w:walked){try{w.recycle();}catch(Exception ignored){}}
  if(ok)return true;
  return dispatchTapAt(nr.centerX(),nr.centerY(),t);
 }
}
