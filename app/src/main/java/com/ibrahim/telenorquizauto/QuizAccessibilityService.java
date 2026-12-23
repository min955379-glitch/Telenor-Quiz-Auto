package com.ibrahim.telenorquizauto;
import android.accessibilityservice.*;import android.content.*;import android.graphics.*;import android.os.*;import android.view.accessibility.*;import android.widget.Toast;import org.json.*;import java.util.*;
public class QuizAccessibilityService extends AccessibilityService{
 private long lastTap=0,nextAllowed=0,runStarted=0; private int answered=0,scrolls=0,freeClaimTried=0,homeBacks=0,relaunches=0; private final Handler handler=new Handler(Looper.getMainLooper()); private String lastScreen="";
 // stages: -1 home recovery, 0 go Free MBs, 1 in Free MBs, 2 go Play&Win/quiz, 3 quiz, 4 finishing
 public void onServiceConnected(){Store.p(this).edit().putBoolean("a11y",true).apply();Store.log(this,"Accessibility connected");}
 public void onInterrupt(){}
 public void onDestroy(){Store.p(this).edit().putBoolean("a11y",false).apply();super.onDestroy();}
 public void onAccessibilityEvent(AccessibilityEvent e){
  if(!Store.active(this))return;
  long started=Store.p(this).getLong("started",0);
  if(started!=runStarted){runStarted=started;answered=0;scrolls=0;freeClaimTried=0;homeBacks=0;relaunches=0;lastTap=0;nextAllowed=0;}
  if(System.currentTimeMillis()-started>180000){finish("Stopped: 3 minute limit");return;}
  if(e.getPackageName()==null||!Config.TELENOR_PACKAGE.equals(e.getPackageName().toString()))return;
  long now=System.currentTimeMillis(); if(now-lastTap<1400||now<nextAllowed)return;
  AccessibilityNodeInfo root=getRootInActiveWindow(); if(root==null)return;
  List<AccessibilityNodeInfo> nodes=new ArrayList<>(); collect(root,nodes);
  StringBuilder all=new StringBuilder(); for(AccessibilityNodeInfo n:nodes){String t=text(n); if(!t.isEmpty())all.append(t).append(" | ");}
  String screen=all.toString(), low=QuizLogic.norm(screen);
  if(!screen.equals(lastScreen)){lastScreen=screen;Store.p(this).edit().putString("last_screen",screen.substring(0,Math.min(2000,screen.length()))).apply();}
  if(QuizLogic.isBlocked(screen)){finish("Stopped: login/OTP/captcha. Do it yourself.");return;}
  int stage=Store.stage(this);
  // v1.3 home recovery: My Telenor may already be open on any screen/settings.
  // Back safely (max 8) until Home/Rewards Zone, then normal flow. Never taps Buy/Recharge/EasyLoad.
  if(stage<0){
   if(QuizLogic.isHomeScreen(screen)){Store.setStage(this,0);scrolls=0;Store.log(this,"Home reached after "+homeBacks+" back(s)");return;}
   if(QuizLogic.hasBottomNav(screen)&&tapExact(nodes,"home")){mark(1800);Store.log(this,"Tapped Home tab");scheduleRelaunchCheck();return;}
   if(homeBacks>=8){
    if(relaunches>=2){finish("Stopped: could not reach My Telenor Home. Send debug report.");return;}
    relaunches++;homeBacks=0;mark(2500);Store.log(this,"Relaunching My Telenor to reach Home ("+relaunches+")");relaunchTelenor();scheduleRelaunchCheck();return;
   }
   homeBacks++;mark(1600);
   if(performGlobalAction(GLOBAL_ACTION_BACK))Store.log(this,"Back "+homeBacks+"/8 toward Home");
   else Store.log(this,"Back failed toward Home");
   scheduleRelaunchCheck();return;
  }
  // Already played quiz -> go home, stop (never Explore Packages)
  if(QuizLogic.isAlreadyPlayed(screen)){Store.markClaimed(this,"quiz_claimed_date");Store.log(this,"Already claimed");toast("Already claimed");goMobileHomeStop();return;}
  if(stage<=1){
   if(QuizLogic.isFreeMbsScreen(screen)){
    Store.setStage(this,1);
    if(QuizLogic.isFreeMbsDone(screen)){Store.markClaimed(this,"free_mbs_claimed_date");Store.log(this,"Free MBs already claimed");toast("Free MBs already claimed");backToPlay();return;}
    // Claim/Collect button first
    for(AccessibilityNodeInfo n:nodes){String t=text(n); if(QuizLogic.isClaimButton(t)&&tap(n)){mark(3000);Store.log(this,"Free MBs: clicked "+t);freeClaimTried++;Store.markClaimed(this,"free_mbs_claimed_date");return;}}
    // Gift/day row: first un-availed MBs row, only once, never Buy
    if(freeClaimTried==0){
     for(AccessibilityNodeInfo n:nodes){String t=text(n),a=QuizLogic.norm(t);
      if(a.contains("mbs")&&!a.contains("availed")&&!QuizLogic.isForbidden(t)&&tap(n)){mark(3000);freeClaimTried++;Store.log(this,"Free MBs: tapped today reward row");return;}}
    }
    if(freeClaimTried>0){Store.log(this,"Free MBs collect attempted, going back");backToPlay();return;}
    // nothing claimable found: scroll once then back
    if(scrolls<2){scrolls++;swipeUp(root);mark(1200);return;}
    backToPlay();return;
   }
   // home: tap Free MBs tile
   if(tapExact(nodes,"free mbs")){Store.setStage(this,1);mark(1800);Store.log(this,"Opened Free MBs");return;}
   if(scrolls<4){scrolls++;swipeUp(root);mark(1200);Store.log(this,"Scrolling to Rewards Zone");return;}
   Store.log(this,"Free MBs tile not found, trying Play & Win");Store.setStage(this,2);scrolls=0;return;
  }
  if(stage==2){
   if(low.contains("test your skills")&&tapContains(nodes,"test your skills")){Store.setStage(this,3);mark(1800);Store.log(this,"Opened Test Your Skills");return;}
   if(tapExact(nodes,"play win")||tapExact(nodes,"play and win")){mark(1800);Store.log(this,"Opened Play & Win");return;}
   // quiz question already visible?
   if(answerVisible(nodes,screen)){Store.setStage(this,3);return;}
   if(scrolls<4){scrolls++;swipeUp(root);mark(1200);return;}
   finish("Stopped: Play & Win / quiz not found. Send debug report.");return;
  }
  // stage 3 quiz
  JSONArray ans=Store.answers(this);
  if(answered<ans.length()){
   JSONObject o=ans.optJSONObject(answered);
   if(o!=null){String correct=o.optString("correct_text");
    for(AccessibilityNodeInfo n:nodes){String t=text(n); if(!QuizLogic.isForbidden(t)&&QuizLogic.textMatch(t,correct)&&tap(n)){answered++;mark(1600);Store.log(this,"Clicked answer Q"+answered+": "+correct);return;}}
   }
  }
  for(AccessibilityNodeInfo n:nodes){String t=text(n); if(QuizLogic.isNext(t)&&tap(n)){mark(2000);Store.log(this,"Clicked: "+t);
   if(answered>=Math.min(5,ans.length())&&(QuizLogic.norm(t).contains("claim")||QuizLogic.norm(t).equals("done"))){Store.markClaimed(this,"quiz_claimed_date");Store.log(this,"Quiz finished");goHomeStop();}
   return;}}
  if(low.contains("you win")||low.contains("congratulations")){Store.markClaimed(this,"quiz_claimed_date");Store.log(this,"You Win screen");goHomeStop();return;}
 }
 private void relaunchTelenor(){try{Intent i=getPackageManager().getLaunchIntentForPackage(Config.TELENOR_PACKAGE);if(i!=null){i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);startActivity(i);}}catch(Exception e){Store.log(this,"Relaunch failed");}}
 private void scheduleRelaunchCheck(){handler.postDelayed(()->{
   if(!Store.active(this)||Store.stage(this)>=0)return;
   AccessibilityNodeInfo r=getRootInActiveWindow();
   String pkg=(r==null||r.getPackageName()==null)?"":r.getPackageName().toString();
   if(!Config.TELENOR_PACKAGE.equals(pkg)){
    if(relaunches>=2){finish("Stopped: My Telenor closed while going Home. Send debug report.");return;}
    relaunches++;homeBacks=0;mark(2500);Store.log(this,"My Telenor exited, bringing to front ("+relaunches+")");relaunchTelenor();scheduleRelaunchCheck();
   }
 },2200);}
 private boolean answerVisible(List<AccessibilityNodeInfo>nodes,String screen){JSONArray ans=Store.answers(this);if(ans.length()==0)return false;String c=ans.optJSONObject(0)==null?"":ans.optJSONObject(0).optString("correct_text");for(AccessibilityNodeInfo n:nodes)if(QuizLogic.textMatch(text(n),c))return true;return false;}
 private void backToPlay(){Store.setStage(this,2);scrolls=0;mark(1800);if(!performGlobalAction(GLOBAL_ACTION_BACK))Store.log(this,"Back failed");else Store.log(this,"Back to home for Play & Win");}
 private void goHomeStop(){mark(1500);performGlobalAction(GLOBAL_ACTION_BACK);Store.setStage(this,4);finish("Finished. Auto STOP. Check My Telenor result yourself.");}
 private void toast(String s){handler.post(()->Toast.makeText(this,s,Toast.LENGTH_SHORT).show());}
 private void goMobileHomeStop(){mark(1500);performGlobalAction(GLOBAL_ACTION_HOME);Store.setStage(this,4);finish("Already claimed. Back to mobile home. Auto STOP.");}
 private void finish(String s){Store.setActive(this,false);Store.log(this,s);}
 private void mark(long wait){lastTap=System.currentTimeMillis();nextAllowed=lastTap+wait;}
 private boolean tapExact(List<AccessibilityNodeInfo>nodes,String target){for(AccessibilityNodeInfo n:nodes){String t=text(n);if(!QuizLogic.isForbidden(t)&&QuizLogic.norm(t).equals(target)&&tap(n))return true;}return false;}
 private boolean tapContains(List<AccessibilityNodeInfo>nodes,String target){for(AccessibilityNodeInfo n:nodes){String t=text(n);if(!QuizLogic.isForbidden(t)&&QuizLogic.norm(t).contains(target)&&tap(n))return true;}return false;}
 private void swipeUp(AccessibilityNodeInfo root){Rect r=new Rect();root.getBoundsInScreen(r);int x=r.centerX(),y1=(int)(r.height()*0.75),y2=(int)(r.height()*0.35);Path p=new Path();p.moveTo(x,y1);p.lineTo(x,y2);dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(p,0,350)).build(),null,null);}
 private void collect(AccessibilityNodeInfo n,List<AccessibilityNodeInfo>o){ if(n==null||o.size()>800)return;o.add(n);for(int i=0;i<n.getChildCount();i++)collect(n.getChild(i),o); }
 private String text(AccessibilityNodeInfo n){CharSequence a=n.getText(),b=n.getContentDescription();return ((a==null?"":a.toString())+" "+(b==null?"":b.toString())).trim();}
 private boolean tap(AccessibilityNodeInfo n){
  if(QuizLogic.isForbidden(text(n)))return false;
  AccessibilityNodeInfo cur=n;
  for(int i=0;i<5&&cur!=null;i++){ if(cur.isClickable()&&cur.isEnabled()&&cur.performAction(AccessibilityNodeInfo.ACTION_CLICK))return true; cur=cur.getParent(); }
  Rect r=new Rect(); n.getBoundsInScreen(r); if(r.width()<=0||r.height()<=0)return false;
  Path path=new Path(); path.moveTo(r.centerX(),r.centerY());
  return dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path,0,80)).build(),null,null);
 }
}
