package com.ibrahim.telenorquizauto;
import android.accessibilityservice.*;
import android.graphics.*;
import android.view.accessibility.*;
import java.util.*;
// Handles the entire MyZong Free MBs Daily Rewards flow:
// 1 Open MyZong -> 2 wait Home load -> 3 scroll & tap Free MBs ->
// 4 Daily Rewards (Free Mode) tap Shuffle -> 5 tap any bubble ->
// 6 Proceed popup -> 7 PAID GAME / Congratulations proof popup tap X -> 8 mobile home.
// NEVER taps Pay Now, Paid Game, Recharge, Pay Loan, Pay Bill, My Bundles, or ads.
final class ZongHandler{
 // Sub-stages for Zong: 0 open/home, 1 daily rewards, 2 tap bubble, 3 wait/proceed, 4 close proof popup
 private int sub=0,scrolls=0,shuffleTried=0,bubbleTried=0,proceedTried=0,closeTried=0,backs=0;
 private long lastAction=0,loadingSince=0,unknownSince=0;private int dismissTried=0,homeNavTried=0;
 void reset(){
  sub=0;scrolls=0;shuffleTried=0;bubbleTried=0;proceedTried=0;closeTried=0;backs=0;lastAction=0;loadingSince=0;unknownSince=0;dismissTried=0;homeNavTried=0;
 }
 void process(QuizAccessibilityService svc,AccessibilityNodeInfo root,List<AccessibilityNodeInfo> nodes,String screen,long now){
  if(now<lastAction)return;
  if(ZongLogic.isBlocked(screen)){
   svc.zongFinish("Zong stopped: login/OTP/captcha. Do it yourself.");
   return;
  }
  // Step 7: PAID GAME / Congratulations proof popup — mark claimed immediately,
  // tap top-right X (NEVER touch Pay Now / Paid Game!), then go mobile home.
  if(ZongLogic.isPaidGameProofPopup(screen)){
   Store.markClaimed(svc,"zong_claimed_date");
   if(closeTried<3){
    closeTried++;
    if(tapProofCloseX(svc,nodes,root)){
     lastAction=now+900;
     Store.log(svc,"Zong: claimed (proof popup), tapped X ("+closeTried+"/3)");
     return;
    }
    // Safe top-right X coordinate fallback (verified from video: right edge of PAID GAME tab)
    Rect rb=new Rect();root.getBoundsInScreen(rb);
    if(rb.width()>0&&rb.height()>0){
     svc.dispatchTapAt((int)(rb.width()*0.93f),(int)(rb.height()*0.18f),"zong-proof-x");
     lastAction=now+900;
     Store.log(svc,"Zong: claimed (proof popup), tapped X coords ("+closeTried+"/3)");
     return;
    }
   }
   Store.log(svc,"Zong: claimed, returning to mobile home");
   svc.zongSuccessHome("Zong Free MBs claimed ✓");
   return;
  }
  // If we already marked Zong claimed during this run and closed the popup, go home.
  if(closeTried>0&&!ZongLogic.isPaidGameProofPopup(screen)){
   svc.zongSuccessHome("Zong Free MBs claimed ✓");
   return;
  }
  // Step 6: "Enjoy your free daily reward after this short Ad." -> tap Proceed
  if(ZongLogic.isProceedPopup(screen)){
   sub=3;
   if(proceedTried<3){
    for(AccessibilityNodeInfo n:nodes){
     String t=nodeText(n);
     if(ZongLogic.isProceedButton(t)){
      proceedTried++;
      if(tapNodeOrGesture(svc,n,root,"zong-proceed")){
       lastAction=now+2500;
       Store.log(svc,"Zong: tapped Proceed ("+proceedTried+"/3)");
       return;
      }
     }
    }
    proceedTried++;
    Rect rb=new Rect();root.getBoundsInScreen(rb);
    if(rb.width()>0&&rb.height()>0){
     svc.dispatchTapAt(rb.centerX(),(int)(rb.height()*0.55f),"zong-proceed-coords");
     lastAction=now+2500;
     Store.log(svc,"Zong: tapped Proceed coords ("+proceedTried+"/3)");
     return;
    }
   }
   return;
  }
  // Generic popup/ad on any phone: dismiss only safe labels, never offer body.
  if(ZongLogic.isAdOrPopup(screen)&&dismissTried<4){
   for(AccessibilityNodeInfo n:nodes){String t=nodeText(n);
    if(ZongLogic.isDismissLabel(t)){dismissTried++;
     if(tapNodeOrGesture(svc,n,root,"zong-dismiss")){lastAction=now+1200;Store.log(svc,"Zong: dismissed popup/ad ("+dismissTried+"/4)");return;}}}
  }
  // Wait for splash/loading, honest timeout (slow phones get 30s).
  if(ZongLogic.isLoading(screen)){
   if(loadingSince==0)loadingSince=now;
   if(now-loadingSince>30000)svc.zongFinish("Zong stopped: MyZong loading too long (30s). Check internet, retry.");
   return;
  }
  loadingSince=0;
  // Step 4 & 5: Daily Rewards screen
  if(ZongLogic.isDailyRewards(screen)){
   // Paid Mode means today's Free Mode was already used — proof! NEVER play Paid Mode.
   if(ZongLogic.isPaidMode(screen)){
    Store.log(svc,"Zong: Paid Mode shown, no received-MB proof, not marking claimed");
    svc.zongSuccessHome("Zong Free Mode not available today");
    return;
   }
   // After Shuffle tapped or "Tap On Bubble" visible (Free Mode): tap any bubble
   if(ZongLogic.isTapOnBubble(screen)||(shuffleTried>0&&ZongLogic.isFreeMode(screen))){
    sub=2;
    if(bubbleTried>=3){
     svc.zongFinish("Zong stopped: tapped bubble but Proceed popup did not appear.");
     return;
    }
    bubbleTried++;
    if(tapAnyBubble(svc,nodes,root)){
     lastAction=now+1500;
     Store.log(svc,"Zong: tapped bubble ("+bubbleTried+"/3)");
     return;
    }
    // Safe fallback: center-middle bubble from video (x=42%..50%, y=51%)
    Rect rb=new Rect();root.getBoundsInScreen(rb);
    if(rb.width()>0&&rb.height()>0){
     int[] xs={(int)(rb.width()*0.41f),(int)(rb.width()*0.79f),(int)(rb.width()*0.50f)};
     int[] ys={(int)(rb.height()*0.52f),(int)(rb.height()*0.44f),(int)(rb.height()*0.33f)};
     int idx=(bubbleTried-1)%xs.length;
     svc.dispatchTapAt(xs[idx],ys[idx],"zong-bubble");
     lastAction=now+1500;
     Store.log(svc,"Zong: tapped bubble coords ("+bubbleTried+"/3)");
     return;
    }
    return;
   }
   // Free Mode with Shuffle button: tap Shuffle
   if(ZongLogic.isFreeMode(screen)||shuffleTried==0){
    sub=1;
    if(shuffleTried>=3){
     svc.zongFinish("Zong stopped: Shuffle did not start Free Mode.");
     return;
    }
    for(AccessibilityNodeInfo n:nodes){
     String t=nodeText(n);
     if(ZongLogic.isShuffleButton(t)){
      shuffleTried++;
      if(tapNodeOrGesture(svc,n,root,"zong-shuffle")){
       lastAction=now+1800;
       Store.log(svc,"Zong: tapped Shuffle ("+shuffleTried+"/3)");
       return;
      }
     }
    }
    // Pink Shuffle circle fallback from video (~x=74% width, y=42% height)
    Rect rb=new Rect();root.getBoundsInScreen(rb);
    if(rb.width()>0&&rb.height()>0){
     shuffleTried++;
     svc.dispatchTapAt((int)(rb.width()*0.74f),(int)(rb.height()*0.42f),"zong-shuffle-coords");
     lastAction=now+1800;
     Store.log(svc,"Zong: tapped Shuffle coords ("+shuffleTried+"/3)");
     return;
    }
   }
   return;
  }
  // Step 2 & 3: MyZong Home screen -> find & tap "Free MBs" tile (scroll down if needed)
  if(ZongLogic.isHome(screen)){
   sub=0;
   Rect rb=new Rect();root.getBoundsInScreen(rb);
   for(AccessibilityNodeInfo n:nodes){
    String t=nodeText(n);
    if(ZongLogic.isFreeMbsTile(t)){
     Rect r=new Rect();n.getBoundsInScreen(r);
     if(r.width()>0&&r.height()>0&&r.top>rb.height()*0.05&&r.bottom<rb.height()*0.94&&r.centerY()>0){
      if(tapNodeOrGesture(svc,n,root,"zong-free-mbs")){
       lastAction=now+1600;
       Store.log(svc,"Zong: opened Free MBs tile");
       return;
      }
     }
    }
   }
   if(scrolls<10){
    scrolls++;
    svc.zongScrollDown(root);
    lastAction=now+1000;
    Store.log(svc,"Zong: scrolling Home to Free MBs ("+scrolls+"/10)");
    return;
   }
   svc.zongFinish("Zong stopped: Free MBs tile not found after scrolling. MyZong layout may differ; send screenshot.");
   return;
  }
  // Unknown screen (other brands/layouts): first search Free MBs tile anywhere.
  {Rect rb=new Rect();root.getBoundsInScreen(rb);
   for(AccessibilityNodeInfo n:nodes){String t=nodeText(n);
    if(ZongLogic.isFreeMbsTile(t)){Rect r=new Rect();n.getBoundsInScreen(r);
     if(r.width()>0&&r.bottom<rb.height()*0.94&&tapNodeOrGesture(svc,n,root,"zong-free-mbs-any")){
      lastAction=now+1600;Store.log(svc,"Zong: opened Free MBs tile (generic screen)");return;}}}
   if(scrolls<10){scrolls++;svc.zongScrollDown(root);lastAction=now+1000;
    Store.log(svc,"Zong: generic scroll searching Free MBs ("+scrolls+"/10)");return;}
   if(homeNavTried<2){for(AccessibilityNodeInfo n:nodes){String t=nodeText(n);
    if(ZongLogic.isHomeNavLabel(t)){Rect r=new Rect();n.getBoundsInScreen(r);
     if(r.centerY()>rb.height()*0.75){homeNavTried++;scrolls=0;
      if(tapNodeOrGesture(svc,n,root,"zong-home-nav")){lastAction=now+1400;Store.log(svc,"Zong: tapped Home tab");return;}}}}}
  }
  if(unknownSince==0)unknownSince=now;
  if(now-unknownSince>45000){svc.zongFinish("Zong stopped: unknown MyZong screen 45s. Send screenshot.");return;}
  if(backs<6){
   backs++;
   svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK);
   lastAction=now+1200;
   Store.log(svc,"Zong: Back to reach MyZong Home ("+backs+"/6)");
   return;
  }
  svc.zongFinish("Zong stopped: could not reach MyZong Home.");
 }
 private boolean tapAnyBubble(QuizAccessibilityService svc,List<AccessibilityNodeInfo> nodes,AccessibilityNodeInfo root){
  Rect rb=new Rect();root.getBoundsInScreen(rb);
  int minY=(int)(rb.height()*0.23f),maxY=(int)(rb.height()*0.73f);
  for(AccessibilityNodeInfo n:nodes){
   String t=nodeText(n);
   if(ZongLogic.isForbidden(t)||ZongLogic.isNonBubbleLabel(t))continue;
   if(!n.isClickable()||!n.isEnabled())continue;
   Rect r=new Rect();n.getBoundsInScreen(r);
   int w=r.width(),h=r.height();
   // Bubble circles are compact square-ish clickable views inside the playfield.
   if(w<=0||h<=0||w>rb.width()*0.38||h>rb.height()*0.18)continue;
   if(r.centerY()<minY||r.centerY()>maxY)continue;
   if(Math.abs(w-h)>Math.max(w,h)*0.45)continue;
   if(tapNodeOrGesture(svc,n,root,"zong-bubble-node"))return true;
  }
  return false;
 }
 private boolean tapProofCloseX(QuizAccessibilityService svc,List<AccessibilityNodeInfo> nodes,AccessibilityNodeInfo root){
  Rect rb=new Rect();root.getBoundsInScreen(rb);
  for(AccessibilityNodeInfo n:nodes){
   String t=nodeText(n);
   if(ZongLogic.isCloseX(t)){
    Rect r=new Rect();n.getBoundsInScreen(r);
    if(r.width()>0&&r.height()>0&&r.centerX()>rb.width()*0.72&&r.centerY()<rb.height()*0.32){
     if(tapNodeOrGesture(svc,n,root,"zong-close-x"))return true;
    }
   }
  }
  return false;
 }
 private boolean tapNodeOrGesture(QuizAccessibilityService svc,AccessibilityNodeInfo n,AccessibilityNodeInfo root,String label){
  String t=nodeText(n);
  if(ZongLogic.isForbidden(t))return false;
  Rect r=new Rect();n.getBoundsInScreen(r);
  if(r.width()<=0||r.height()<=0)return false;
  AccessibilityNodeInfo cur=n;
  for(int i=0;i<3&&cur!=null;i++){
   if(cur.isClickable()&&cur.isEnabled()){
    Rect pr=new Rect();cur.getBoundsInScreen(pr);
    boolean same=(cur==n)||(pr.width()<=Math.max(r.width()*2,r.width()+140)&&pr.height()<=Math.max(r.height()*3,r.height()+120));
    if(same&&cur.performAction(AccessibilityNodeInfo.ACTION_CLICK))return true;
    break;
   }
   cur=cur.getParent();
  }
  return svc.dispatchTapAt(r.centerX(),r.centerY(),label);
 }
 private String nodeText(AccessibilityNodeInfo n){
  CharSequence a=n.getText(),b=n.getContentDescription();
  return ((a==null?"":a.toString())+" "+(b==null?"":b.toString())).trim();
 }
}
