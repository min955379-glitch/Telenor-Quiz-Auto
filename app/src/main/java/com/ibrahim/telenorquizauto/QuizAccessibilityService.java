package com.ibrahim.telenorquizauto;
import android.accessibilityservice.*;import android.content.*;import android.graphics.*;import android.os.*;import android.view.accessibility.*;import android.widget.Toast;import org.json.*;import java.util.*;
public class QuizAccessibilityService extends AccessibilityService{
 static QuizAccessibilityService instance;
 // Widget/app start without opening Telenor Quiz Auto: the running
 // Accessibility service loads answers and launches My Telenor itself.
 private boolean claimStarting=false;private int launchedGeneration=-1;
 synchronized boolean beginClaim(){return beginClaim(false);}
 // forceRecheck=true: even if Claimed \u2713 is showing, clear saved proof
 // for both parts and run the full Free MBs + Quiz check/claim again.
 // Proof is cleared only after Accessibility + My Telenor checks pass.
 synchronized boolean beginClaim(boolean forceRecheck){
  Store.migrate(this);
  if(claimStarting||Store.running(this))return false;
  if(!forceRecheck&&Store.doneToday(this))return false;
  if(!A11yCheck.reallyOn(this)){Store.setFailure(this,"Accessibility is OFF. Turn it ON first.");return false;}
  Intent i=getPackageManager().getLaunchIntentForPackage(Config.TELENOR_PACKAGE);
  if(i==null){Store.setFailure(this,"My Telenor app not found.");Store.log(this,"My Telenor not installed");return false;}
  if(forceRecheck)Store.clearClaimedProofs(this);
  claimStarting=true;
  final int gen=Store.nextGeneration(this);
  // Single-launch guard: mark this generation launched BEFORE startActivity.
  // No code path relaunches My Telenor again during this run.
  launchedGeneration=gen;relaunches=0;
  Store.setActive(this,true);startLoop();
  i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
  startActivity(i);claimStarting=false;toast("Claiming… Do not touch screen.");
  Store.log(this,"My Telenor opened once; work started immediately");
  // Load answers in parallel; Free MBs work does not wait for network.
  new Thread(()->{
   try{
    String msg=AnswersLoader.load(this);Store.log(this,msg);
    if(gen!=Store.generation(this))return;
    if(!A11yCheck.reallyOn(this))Store.log(this,"Accessibility turned OFF after start");
   }catch(Exception e){
    // Do NOT setFailure here: that stops the whole run. Free MBs can
    // still claim; quiz stage stops honestly if answers are missing.
    if(gen==Store.generation(this))Store.log(this,"Answers: "+e.getMessage());
   }
  }).start();
  return true;
 }
 private long lastTap=0,nextAllowed=0,runStarted=0,stageSince=0,lastProgressAt=0,wrongPkgSince=0,unsureSince=0,backSentAt=0;
 private int answered=0,scrolls=0,stuckScrolls=0,freeClaimTried=0,homeBacks=0,homeTaps=0,relaunches=0,noProgressRetries=0,quizClaimTried=0,lastStage=99;
 private final Set<Integer> usedAnswers=new HashSet<>();
 private String lastScreen="",lastQuestionNorm="",scrollFromHash="";
 private boolean awaitingNext=false,loopRunning=false,orderFallbackLogged=false,pendingQuizClose=false;
 // Pending Back verification: 0 none, 1 Back sent, 2 back-arrow tapped,
 // 3 Home tab tapped, 4 reopened My Telenor. Escalates only if the screen
 // did not change after the previous step.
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
  if(!Store.active(this))return;
  startLoop();
  long now=System.currentTimeMillis();
  if(now-lastTap<250)return; // handler loop still re-checks a static screen
  process();
 }
 private void startLoop(){if(!loopRunning){loopRunning=true;handler.postDelayed(loop,450);}}
 private void resetRun(long started){
  runStarted=started;answered=0;scrolls=0;stuckScrolls=0;freeClaimTried=0;homeBacks=0;
  relaunches=0;homeTaps=0;noProgressRetries=0;quizClaimTried=0;usedAnswers.clear();awaitingNext=false;
  orderFallbackLogged=false;pendingQuizClose=false;lastQuestionNorm="";backStep=0;unsureSince=0;wrongPkgSince=0;
  lastTap=0;nextAllowed=0;stageSince=System.currentTimeMillis();lastProgressAt=stageSince;lastStage=99;
 }
 private void process(){
  if(!Store.active(this))return;
  long started=Store.p(this).getLong("started",0),now=System.currentTimeMillis();
  if(started!=runStarted)resetRun(started);
  if(now-started>240000){finish("Stopped: 4 minute limit");return;}
  if(now<nextAllowed)return;
  int stage=Store.stage(this);
  if(stage!=lastStage){lastStage=stage;stageSince=now;scrolls=0;stuckScrolls=0;noProgressRetries=0;lastProgressAt=now;}
  long stageLimit=stage==3?150000:stage<0?70000:50000;
  if(now-stageSince>stageLimit){finish("Stopped: timeout in stage "+stage+". Send debug report.");return;}
  AccessibilityNodeInfo root=getRootInActiveWindow();
  String pkg=(root==null||root.getPackageName()==null)?"":root.getPackageName().toString();
  if(!Config.TELENOR_PACKAGE.equals(pkg)){
   if(wrongPkgSince==0)wrongPkgSince=now;
   if(now-wrongPkgSince>25000){finish("Stopped: My Telenor did not come to front after one open. Send debug report.");return;}
   return;
  }
  wrongPkgSince=0;
  List<AccessibilityNodeInfo> nodes=new ArrayList<>();collect(root,nodes);
  List<String> texts=new ArrayList<>();StringBuilder all=new StringBuilder();
  for(AccessibilityNodeInfo n:nodes){String t=text(n);texts.add(t);if(!t.isEmpty())all.append(t).append(" | ");}
  String screen=all.toString(),low=QuizLogic.norm(screen);
  Store.p(this).edit().putString("detected_screen",QuizLogic.classify(screen))
    .putString("screen_dump",dump(nodes)).apply();
  if(QuizLogic.looksUrdu(screen)){finish("Stopped: My Telenor language looks Urdu. Choose English in My Telenor, then retry.");return;}
  if(QuizLogic.isLoading(screen)){lastProgressAt=now;return;} // splash/spinner/partial Home: wait, never Back, never finish
  if(QuizLogic.isPopup(screen)){
   for(AccessibilityNodeInfo n:nodes){String t=text(n),a=QuizLogic.norm(t);
    if((a.equals("not now")||a.equals("maybe later")||a.equals("skip")||a.equals("close")||t.trim().equals("×")||t.trim().equals("✕"))&&tapSafeNode(n,root,false)){mark(1500);Store.log(this,"Closed popup");return;}}
   initiateBack(screen,"Back to close popup");return;}
  if(!screen.equals(lastScreen)){
   if(!scrollFromHash.isEmpty()){stuckScrolls=0;scrollFromHash="";}
   lastScreen=screen;lastProgressAt=now;noProgressRetries=0;
   Store.p(this).edit().putString("last_screen",screen.substring(0,Math.min(2000,screen.length()))).apply();
  }else if(!scrollFromHash.isEmpty()&&now-lastTap>1600){
   // Scroll finished and screen is identical: stuck, count it honestly.
   scrollFromHash="";stuckScrolls++;Store.log(this,"Scroll made no change ("+stuckScrolls+")");
  }
  if(QuizLogic.isBlocked(screen)){finish("Stopped: login/OTP/captcha. Do it yourself.");return;}
  // Verify the last Back actually changed the screen before doing more.
  if(backStep>0){
   if(QuizLogic.screenChanged(backFromHash,screen)){
    Store.log(this,"Back verified: screen changed");backStep=0;lastProgressAt=now;
   }else if(now-backSentAt>2200){
    escalateBack(nodes,root,screen);return;
   }else return; // still waiting for the change
  }
  // Already-played / win proof screens only. A tapped button is not proof.
  if(QuizLogic.isAlreadyPlayed(screen)){Store.markClaimed(this,"quiz_claimed_date");Store.log(this,"Quiz already claimed (proof screen)");afterQuizProof(screen);return;}
  // YOU WON + Claim Now is NOT proof yet: tap Claim Now (navy button).
  if(stage>=2&&QuizLogic.isQuizResult(screen)){
   for(AccessibilityNodeInfo n:nodes){String t=text(n);
    if(QuizLogic.claimNowAllowed(t,screen,true)&&tapSafeNode(n,root,false,true)){quizClaimTried++;mark(900);Store.log(this,"Quiz result: tapped Claim Now");return;}}
   return; // wait, never mark claimed here
  }
  // Congratulations / received reward: proof. Tap X top-right, then home.
  if(stage>=2&&QuizLogic.isRewardReceived(screen)){
   Store.markClaimed(this,"quiz_claimed_date");Store.log(this,"Quiz reward received (proof)");
   if(tapCloseX(nodes,root)){pendingQuizClose=true;mark(700);Store.log(this,"Tapped X on reward screen");return;}
   afterQuizProof(screen);return;
  }
  if(pendingQuizClose){pendingQuizClose=false;afterQuizProof(screen);return;}
  if(stage>=2&&answered>0&&QuizLogic.isQuizProof(screen)){Store.markClaimed(this,"quiz_claimed_date");Store.log(this,"Quiz win proof screen");afterQuizProof(screen);return;}
  // No-progress retry: handler loop re-checks; after 12s static, retry once
  // per count (small scroll) and give up honestly after 3 retries.
  if(now-lastProgressAt>12000&&now-lastTap>12000){
   if(noProgressRetries>=3){
    if(stage<=1){Store.log(this,"No progress in Free MBs, trying Play & Win");backToPlay(screen);}
    else finish("Stopped: screen not moving. Send debug report.");
    return;
   }
   noProgressRetries++;lastProgressAt=now;Store.log(this,"Retry "+noProgressRetries+"/3: screen static");
   if(stage==3){/* quiz retries only re-check; unsure logic below stops */}
   else {scrollStep(root,screen);mark(1400);return;}
  }
  if(stage<0){homeRecovery(nodes,root,screen);return;}
  if(stage<=1){freeStage(nodes,root,screen,stage);return;}
  if(stage==2){playStage(nodes,root,screen,low);return;}
  quizStage(nodes,root,screen,texts,now);
 }
 private void homeRecovery(List<AccessibilityNodeInfo> nodes,AccessibilityNodeInfo root,String screen){
  // Reopened already on a work screen: route there, do not demand Home.
  if(QuizLogic.isFreeMbsScreen(screen)){Store.setStage(this,1);Store.log(this,"Already on Free MBs screen");return;}
  long elapsed=System.currentTimeMillis()-stageSince;
  int action=QuizLogic.homeAction(screen,elapsed,homeTaps);
  if(action==QuizLogic.HOME_GO){Store.setStage(this,Store.claimedToday(this,"free_mbs_claimed_date")?2:0);Store.log(this,"Home reached; scrolling to Rewards Zone if needed");return;}
  if(action==QuizLogic.HOME_TAP){
   homeTaps++;
   if(tapExact(nodes,root,"home",true))Store.log(this,"Tapped Home tab ("+homeTaps+"/2)");
   else Store.log(this,"Home tab tap not accepted ("+homeTaps+"/2), still waiting");
   mark(1800);return;}
  if(action==QuizLogic.HOME_FINISH){
   // Only after the full grace: no repeated Back/reopen loop, stop clearly.
   finish("Stopped: could not reach My Telenor Home. Send debug report.");return;}
  // HOME_WAIT: splash / Loading... / transition / unknown screen.
  // v2.6 finished here instantly before Home had even loaded (video
  // 2026-12-24). Wait for the next loop tick instead.
  lastProgressAt=System.currentTimeMillis();
 }
 private void freeStage(List<AccessibilityNodeInfo> nodes,AccessibilityNodeInfo root,String screen,int stage){
  if(QuizLogic.isFreeMbsScreen(screen)){
   Store.setStage(this,1);
   if(QuizLogic.isFreeMbsProof(screen)){Store.markClaimed(this,"free_mbs_claimed_date");Store.log(this,"Free MBs already claimed (proof screen)");toast("Free MBs already claimed");backToPlay(screen);return;}
   if(freeClaimTried>=2){Store.setPartFailure(this,"free","Free MBs failed: no proof after tap.");Store.log(this,"Free MBs: tapped but no proof screen, NOT marked claimed");backToPlay(screen);return;}
   for(AccessibilityNodeInfo n:nodes){String t=text(n);
    if((QuizLogic.isClaimButton(t)||QuizLogic.claimNowAllowed(t,screen,false))&&tapSafeNode(n,root,false,true)){mark(1200);freeClaimTried++;Store.log(this,"Free MBs: clicked "+t+" (waiting for proof)");return;}}
   // CLAIM may be below fold (Day 6/7): scroll down fast, check each scroll.
   // Never say already claimed from the Tap Below banner / top of page.
   if(freeClaimTried==0&&scrolls<6&&stuckScrolls<2){scrolls++;scrollStep(root,screen);mark(550);Store.log(this,"Free MBs: scrolling down to CLAIM ("+scrolls+")");return;}
   if(freeClaimTried==0){
    java.util.List<String> ts=new ArrayList<>();for(AccessibilityNodeInfo n:nodes)ts.add(text(n));
    int day=QuizLogic.todayFreeDay(ts);
    if(day>0)for(AccessibilityNodeInfo n:nodes){String t=text(n),a=QuizLogic.norm(t);
     if(!QuizLogic.isTitleOnly(t)&&a.contains("day "+day)&&!a.contains("availed")&&tapSafeNode(n,root,false)){mark(1200);freeClaimTried++;Store.log(this,"Free MBs: tapped DAY "+day+" row (waiting for proof)");return;}}
   }
   if(freeClaimTried>0)return; // wait for proof / no-progress retry handles it
   if(scrolls<3&&stuckScrolls<2){scrolls++;scrollStep(root,screen);mark(550);Store.log(this,"Free MBs: scrolling, checking each scroll ("+scrolls+")");return;}
   backToPlay(screen);return;
  }
  // Home: tap Free MBs tile only when fully visible above the bottom bar.
  AccessibilityNodeInfo tile=findExact(nodes,"free mbs");
  if(tile==null&&QuizLogic.isHomeScreen(screen))tile=findContains(nodes,"free mbs");
  if(tile!=null){
   if(tileVisible(tile,root)){if(tap(tile)){Store.setStage(this,1);mark(900);Store.log(this,"Opened Free MBs");}return;}
   if(scrolls<6&&stuckScrolls<2){scrolls++;scrollStep(root,screen);mark(1300);Store.log(this,"Free MBs tile behind bottom bar, scrolling to reveal ("+scrolls+")");return;}
   Store.log(this,"Free MBs tile still not safely visible, trying Play & Win");Store.setStage(this,2);return;
  }
  if(scrolls<6&&stuckScrolls<2){scrolls++;scrollStep(root,screen);mark(550);Store.log(this,"Scrolling to Rewards Zone, checking each scroll ("+scrolls+")");return;}
  Store.log(this,"Free MBs tile not found, trying Play & Win");Store.setStage(this,2);
 }
 private void playStage(List<AccessibilityNodeInfo> nodes,AccessibilityNodeInfo root,String screen,String low){
  AccessibilityNodeInfo tile=findContains(nodes,"test your skills");
  if(tile==null)tile=findExact(nodes,"play win");
  if(tile==null)tile=findExact(nodes,"play and win");
  if(tile!=null){
   if(tileVisible(tile,root)){
    if(tap(tile)){mark(900);Store.log(this,"Opened "+text(tile));
     if(QuizLogic.norm(text(tile)).contains("test your skills"))Store.setStage(this,3);}
    return;
   }
   if(scrolls<6&&stuckScrolls<2){scrolls++;scrollStep(root,screen);mark(1300);Store.log(this,"Play & Win tile behind bottom bar, scrolling to reveal ("+scrolls+")");return;}
   finish("Stopped: Play & Win tile not safely visible. Send debug report.");return;
  }
  if(answerVisible(nodes)){Store.setStage(this,3);return;}
  // Quiz entry screen with a Start/Play button and no question yet.
  for(AccessibilityNodeInfo n:nodes){String t=text(n),a=QuizLogic.cleanLabel(t);
   if((a.equals("start quiz")||a.equals("start")||a.equals("play now"))&&tapSafeNode(n,root,false)){Store.setStage(this,3);mark(900);Store.log(this,"Clicked quiz entry: "+t);return;}}
  if(scrolls<6&&stuckScrolls<2){scrolls++;scrollStep(root,screen);mark(550);Store.log(this,"Scrolling to Play & Win, checking each scroll ("+scrolls+")");return;}
  finish("Stopped: Play & Win / quiz not found. Send debug report.");
 }
 private void quizStage(List<AccessibilityNodeInfo> nodes,AccessibilityNodeInfo root,String screen,List<String> texts,long now){
  JSONArray ans=Store.answers(this);
  if(ans.length()==0){finish("Stopped: no answers loaded.");return;}
  if(answered>=ans.length()){
   if(quizClaimTried>=2){finish("Answers done, but no win proof screen seen. NOT marked claimed. Check My Telenor yourself.");return;}
   for(AccessibilityNodeInfo n:nodes){String t=text(n);
    if((QuizLogic.isNext(t)||QuizLogic.claimNowAllowed(t,screen,true))&&tapSafeNode(n,root,false,true)){quizClaimTried++;mark(900);Store.log(this,"Clicked: "+t+" (waiting for win proof)");return;}}
   if(quizClaimTried>0)return;
   finish("Answers done, no Claim/Next button found. NOT marked claimed. Check My Telenor yourself.");return;
  }
  String candidate=QuizLogic.extractQuestionCandidate(texts);
  String candNorm=QuizLogic.norm(candidate);
  // Same question still showing after answering: press Next, do not re-answer.
  if(awaitingNext&&!candNorm.isEmpty()&&candNorm.equals(lastQuestionNorm)){
   for(AccessibilityNodeInfo n:nodes){String t=text(n);
    if(QuizLogic.isNext(t)&&!QuizLogic.labelEquals(t,"claim")&&tapSafeNode(n,root,false)){awaitingNext=false;mark(650);Store.log(this,"Clicked Next");return;}}
   return; // wait for Next to appear / auto-advance changes the question
  }
  if(awaitingNext&&!candNorm.isEmpty()&&!candNorm.equals(lastQuestionNorm))awaitingNext=false;
  if(awaitingNext&&candNorm.isEmpty()){
   for(AccessibilityNodeInfo n:nodes){String t=text(n);
    if(QuizLogic.isNext(t)&&!QuizLogic.labelEquals(t,"claim")&&tapSafeNode(n,root,false)){awaitingNext=false;mark(650);Store.log(this,"Clicked Next");return;}}
   return;
  }
  List<String> qtexts=new ArrayList<>();
  for(int i=0;i<ans.length();i++){JSONObject o=ans.optJSONObject(i);qtexts.add(o==null?"":o.optString("question_text"));}
  int idx=QuizLogic.matchQuestion(candidate,qtexts,usedAnswers);
  if(idx==-2){ // no question_text supplied: documented order fallback
   idx=answered;
   if(!orderFallbackLogged){orderFallbackLogged=true;Store.log(this,"Answers have no question_text, using order");}
  }
  if(idx<0||idx>=ans.length()){
   // Maybe quiz entry screen: Start/Play button, no question yet.
   if(candidate.isEmpty()){
    for(AccessibilityNodeInfo n:nodes){String t=text(n),a=QuizLogic.norm(t);
     if((a.equals("start quiz")||a.equals("play")||a.equals("start"))&&tapSafeNode(n,root,false)){mark(2000);Store.log(this,"Clicked: "+t);return;}}
   }
   if(unsureSince==0)unsureSince=now;
   if(now-unsureSince>7000)finish("Stopped: question did not match today's answers safely. Not guessing.");
   return;
  }
  unsureSince=0;
  int progress=QuizLogic.parseQuestionProgress(screen);
  if(progress>0&&progress-1!=idx)Store.log(this,"Note: screen says Q"+progress+", question_text matched Q"+(idx+1)+"; trusting question_text");
  JSONObject o=ans.optJSONObject(idx);
  String correct=o==null?"":o.optString("correct_text");
  if(correct.trim().isEmpty()){finish("Stopped: answer Q"+(idx+1)+" is empty.");return;}
  List<AccessibilityNodeInfo> hits=new ArrayList<>();
  for(AccessibilityNodeInfo n:nodes){String t=text(n);
   if(!QuizLogic.isForbidden(t)&&QuizLogic.textMatch(t,correct))hits.add(n);}
  // De-duplicate parent/child hits with (nearly) the same bounds.
  List<AccessibilityNodeInfo> uniq=new ArrayList<>();
  for(AccessibilityNodeInfo n:hits){Rect r=new Rect();n.getBoundsInScreen(r);boolean dup=false;
   for(AccessibilityNodeInfo u:uniq){Rect q=new Rect();u.getBoundsInScreen(q);
    if(Math.abs(q.centerX()-r.centerX())<40&&Math.abs(q.centerY()-r.centerY())<40)dup=true;}
   if(!dup)uniq.add(n);}
  if(uniq.size()>1){finish("Stopped: answer '"+correct+"' matches more than one option. Not guessing.");return;}
  if(uniq.size()==1){
   if(!tapSafeNode(uniq.get(0),root,false)){
    if(scrolls<3&&stuckScrolls<2){scrolls++;scrollStep(root,screen);mark(1300);Store.log(this,"Answer option not safely visible, scrolling ("+scrolls+")");return;}
    finish("Stopped: answer option not safely visible. Send debug report.");return;
   }
   usedAnswers.add(idx);answered++;awaitingNext=true;lastQuestionNorm=candNorm;scrolls=0;
   mark(650);Store.log(this,"Clicked answer Q"+(idx+1)+" ("+answered+"/"+ans.length()+"): "+correct);return;
  }
  // Correct option not on screen yet: scroll-check, then stop unsure.
  if(scrolls<3&&stuckScrolls<2){scrolls++;scrollStep(root,screen);mark(1300);Store.log(this,"Answer option not visible, scrolling ("+scrolls+")");return;}
  finish("Stopped: correct option '"+correct+"' not found on screen. Not guessing.");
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
  if(backStep==3){backStep=0;finish("Stopped: Back did not change the screen. Send debug report.");return;}
  backStep=0;finish("Stopped: Back did not change the screen. Send debug report.");
 }
 private void backToPlay(){backToPlay(lastScreen);}
 private void backToPlay(String screen){
  if(Store.claimedToday(this,"quiz_claimed_date")){finish(Store.doneToday(this)?"Done.":"Quiz claimed, Free MBs failed. Tap to retry Free MBs.");return;}
  Store.setStage(this,2);initiateBack(screen,"Back to home for Play & Win");}
 private void afterQuizProof(String screen){
  if(Store.doneToday(this)){toast("Claimed ✓");goMobileHomeStop();return;}
  toast("Quiz claimed — Free MBs still needed");
  Store.setStage(this,-1);initiateBack(screen,"Back to Home for Free MBs");}
 private boolean tapCloseX(List<AccessibilityNodeInfo> nodes,AccessibilityNodeInfo root){
  Rect rb=new Rect();root.getBoundsInScreen(rb);
  for(AccessibilityNodeInfo n:nodes){String t=text(n).trim(),a=QuizLogic.norm(t);Rect r=new Rect();n.getBoundsInScreen(r);
   boolean x=t.equals("×")||t.equals("✕")||t.equals("X")||a.equals("close");
   if(x&&r.centerX()>rb.width()*0.65&&r.centerY()<rb.height()*0.45&&tapSafeNode(n,root,false))return true;}
  return false;}
 private void relaunchTelenor(){Store.log(this,"Relaunch blocked: My Telenor already opened once this run");}
 private boolean answerVisible(List<AccessibilityNodeInfo> nodes){
  JSONArray ans=Store.answers(this);if(ans.length()==0)return false;
  for(int i=0;i<ans.length();i++){JSONObject o=ans.optJSONObject(i);if(o==null)continue;
   String c=o.optString("correct_text");
   for(AccessibilityNodeInfo n:nodes)if(QuizLogic.textMatch(text(n),c))return true;}
  return false;}
 private void toast(String s){handler.post(()->Toast.makeText(this,s,Toast.LENGTH_SHORT).show());}
 private void goMobileHomeStop(){mark(1200);performGlobalAction(GLOBAL_ACTION_HOME);Store.setStage(this,4);finish("Done. Back to mobile home.");}
 private void finish(String s){
  // Claimed ✓ only on proof (doneToday). Every other finish is a
  // retryable failure with one short reason shown in app + widget.
  if(Store.doneToday(this))Store.setActive(this,false);
  else if(Store.claimedToday(this,"quiz_claimed_date")&&!Store.claimedToday(this,"free_mbs_claimed_date"))
   Store.setFailure(this,"Quiz claimed, Free MBs failed. Tap to retry Free MBs.");
  else if(Store.claimedToday(this,"free_mbs_claimed_date")&&!Store.claimedToday(this,"quiz_claimed_date"))
   Store.setFailure(this,"Free MBs claimed, Quiz failed. Tap to retry Quiz.");
  else Store.setFailure(this,s);
  Store.log(this,s);toast(Store.doneToday(this)?"Claimed ✓":QuizLogic.shortFailure(s));}
 private void mark(long wait){lastTap=System.currentTimeMillis();nextAllowed=lastTap+wait;lastProgressAt=lastTap;}
 private AccessibilityNodeInfo findExact(List<AccessibilityNodeInfo> nodes,String target){
  for(AccessibilityNodeInfo n:nodes){String t=text(n);if(!QuizLogic.isForbidden(t)&&QuizLogic.labelEquals(t,target))return n;}return null;}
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
  List<AccessibilityNodeInfo> nodes=new ArrayList<>();collect(root,nodes);
  Rect rb=new Rect();root.getBoundsInScreen(rb);int top=0;
  for(AccessibilityNodeInfo n:nodes){String a=QuizLogic.norm(text(n));
   if(a.equals("packages")||a.equals("self service")||a.equals("infotainment")){
    Rect r=new Rect();n.getBoundsInScreen(r);
    if(r.top>rb.height()*0.6&&(top==0||r.top<top))top=r.top;}}
  return top;
 }
 private boolean tapSafeNode(AccessibilityNodeInfo n,AccessibilityNodeInfo root,boolean bottomNavOk){return tapSafeNode(n,root,bottomNavOk,false);}
 private boolean tapSafeNode(AccessibilityNodeInfo n,AccessibilityNodeInfo root,boolean bottomNavOk,boolean allowClaimNow){
  Rect r=new Rect();n.getBoundsInScreen(r);Rect rb=new Rect();root.getBoundsInScreen(rb);
  if(r.width()<=0||r.height()<=0)return false;
  if(bottomNavOk){if(r.centerX()<0||r.centerY()<0||r.centerX()>rb.width()||r.centerY()>rb.height())return false;}
  else if(!QuizLogic.tileSafe(r.top,r.bottom,rb.height(),bottomBarTop(root)))return false;
  return tap(n,allowClaimNow);
 }
 private void scrollStep(AccessibilityNodeInfo root,String screen){
  scrollFromHash=screen;
  Rect r=new Rect();root.getBoundsInScreen(r);
  int x=r.centerX(),y1=(int)(r.height()*0.70),y2=(int)(r.height()*0.42);
  Path p=new Path();p.moveTo(x,y1);p.lineTo(x,y2);
  dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(p,0,320)).build(),null,null);
 }
 private void collect(AccessibilityNodeInfo n,List<AccessibilityNodeInfo> o){if(n==null||o.size()>800)return;if(n.isVisibleToUser())o.add(n);for(int i=0;i<n.getChildCount();i++)collect(n.getChild(i),o);}
 private String dump(List<AccessibilityNodeInfo> nodes){StringBuilder b=new StringBuilder();
  for(AccessibilityNodeInfo n:nodes){String t=text(n);if(t.isEmpty()&&n.getViewIdResourceName()==null)continue;
   Rect r=new Rect();n.getBoundsInScreen(r);
   b.append(QuizLogic.redact(t)).append(" | id=").append(n.getViewIdResourceName())
    .append(" click=").append(n.isClickable()).append(" sel=").append(n.isSelected())
    .append(" [").append(r.left).append(",").append(r.top).append(",").append(r.right).append(",").append(r.bottom).append("]\n");
   if(b.length()>9000)break;}
  return b.toString();}
 private String text(AccessibilityNodeInfo n){CharSequence a=n.getText(),b=n.getContentDescription();return ((a==null?"":a.toString())+" "+(b==null?"":b.toString())).trim();}
 private boolean tap(AccessibilityNodeInfo n){return tap(n,false);}
 private boolean tap(AccessibilityNodeInfo n,boolean allowClaimNow){
  String t=text(n);
  if(QuizLogic.isAdClaimNow(t)&&!allowClaimNow)return false;
  if(QuizLogic.isForbidden(t)&&!(allowClaimNow&&QuizLogic.labelEquals(t,"claim now")))return false;
  AccessibilityNodeInfo cur=n;
  for(int i=0;i<5&&cur!=null;i++){if(cur.isClickable()&&cur.isEnabled()&&cur.performAction(AccessibilityNodeInfo.ACTION_CLICK))return true;cur=cur.getParent();}
  Rect r=new Rect();n.getBoundsInScreen(r);if(r.width()<=0||r.height()<=0)return false;
  Path path=new Path();path.moveTo(r.centerX(),r.centerY());
  return dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path,0,80)).build(),null,null);
 }
}
