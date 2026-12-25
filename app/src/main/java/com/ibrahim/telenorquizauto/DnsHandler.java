package com.ibrahim.telenorquizauto;
import android.accessibilityservice.*;
import android.graphics.*;
import android.os.Bundle;
import android.view.accessibility.*;
import java.util.*;
// Handles Private DNS automation inside Android Settings when DnsEngine.hasPending(svc).
// Completely separate from Telenor and Zong.
// Always selects "Private DNS provider hostname" for ON — NEVER "Automatic".
final class DnsHandler{
 private static final Set<String> SETTINGS_PREFIXES=new HashSet<>(Arrays.asList(
  "com.android.settings","com.samsung.android.settings","com.miui.settings",
  "com.xiaomi.settings","com.coloros.settings","com.coloros.wirelesssettings",
  "com.oplus.settings","com.oplus.wirelesssettings","com.heytap.settings",
  "com.oppo.settings","com.realme.settings","com.oneplus.settings",
  "com.vivo.settings","com.bbk.settings","com.iqoo.settings",
  "com.huawei.settings","com.hihonor.settings","com.motorola.settings",
  "com.transsion.settings","com.infinix.settings","com.tecno.settings",
  "com.itel.settings","com.google.android.settings"
 ));
 private long lastAction=0;
 private boolean hostTyped=false,optionTapped=false,saveTapped=false;
 private int scrollTries=0;
 void reset(){lastAction=0;hostTyped=false;optionTapped=false;saveTapped=false;scrollTries=0;}
 static boolean isSettingsPackage(String pkg){
  if(pkg==null||pkg.isEmpty())return false;
  if(SETTINGS_PREFIXES.contains(pkg))return true;
  return pkg.endsWith(".settings")||pkg.endsWith(".settings.intelligence")||pkg.endsWith(".wirelesssettings");
 }
 void process(QuizAccessibilityService svc,AccessibilityNodeInfo root,List<AccessibilityNodeInfo> nodes,String screen,long now){
  if(!DnsEngine.hasPending(svc)){reset();return;}
  boolean wantOn=Store.safeBool(svc,DnsEngine.K_PENDING_ON,true);
  String wantHost=Store.p(svc).getString(DnsEngine.K_PENDING_HOST,"");
  // Check real state first — if already at target, finish cleanly!
  DnsState cur=DnsEngine.readState(svc);
  if(cur.matchesTarget(wantOn?DnsState.Target.ON:DnsState.Target.OFF,wantHost)){
   DnsEngine.clearPending(svc);reset();
   DnsEngine.updateWidget(svc);
   Store.log(svc,"DNS Accessibility verified: "+(wantOn?"ON "+wantHost:"OFF"));
   svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME);
   DnsEngine.toast(svc,wantOn?"Private DNS ON • "+DnsEngine.selectedName(svc):"Private DNS OFF");
   return;
  }
  if(now<lastAction)return;
  String low=screen.toLowerCase(Locale.ROOT);
  boolean isDnsDialog=low.contains("private dns")&&(low.contains("save")||low.contains("provider hostname")||low.contains("automatic")||low.contains("off"));
  if(isDnsDialog){
   // Step 1: Select exact target option ("Private DNS provider hostname" for ON, "Off" for OFF)
   // NEVER select "Automatic" / "opportunistic".
   if(!optionTapped){
    for(AccessibilityNodeInfo n:nodes){
     String t=nodeText(n).toLowerCase(Locale.ROOT);
     boolean match=wantOn
      ?(t.contains("provider hostname")||t.contains("designated private dns")||t.contains("specified private dns"))
      :(t.equals("off")||t.equals("off off"));
     if(match){
      if(tapNode(svc,n,"dns-option")){
       optionTapped=true;lastAction=now+700;
       Store.log(svc,"DNS: tapped option '"+nodeText(n)+"'");
       return;
      }
     }
    }
   }
   // Step 2: If ON, enter hostname into EditText.
   if(wantOn&&!hostTyped){
    for(AccessibilityNodeInfo n:nodes){
     if(n.isEditable()){
      Bundle args=new Bundle();
      args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,wantHost);
      if(n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,args)){
       hostTyped=true;lastAction=now+600;
       Store.log(svc,"DNS: typed hostname "+wantHost);
       return;
      }
     }
    }
    // Wait a tick for the EditText to appear/enable after tapping provider hostname.
    if(optionTapped){lastAction=now+500;return;}
   }
   // Step 3: Tap Save button (never Cancel).
   if(!saveTapped){
    for(AccessibilityNodeInfo n:nodes){
     String t=nodeText(n).toLowerCase(Locale.ROOT).trim();
     String id=n.getViewIdResourceName()==null?"":n.getViewIdResourceName().toLowerCase(Locale.ROOT);
     if(id.endsWith("button2")||t.equals("cancel"))continue;
     if(id.endsWith("button1")||t.equals("save")||t.equals("save save")){
      if(n.isEnabled()&&tapNode(svc,n,"dns-save")){
       saveTapped=true;lastAction=now+1200;
       Store.log(svc,"DNS: tapped Save");
       return;
      }
     }
    }
   }
   return;
  }
  // Not in dialog yet: look for the "Private DNS" row in Settings.
  for(AccessibilityNodeInfo n:nodes){
   String t=nodeText(n).toLowerCase(Locale.ROOT).trim();
   if(t.equals("private dns")||t.equals("private dns private dns")||t.startsWith("private dns ")){
    if(tapNode(svc,n,"dns-row")){
     lastAction=now+900;
     Store.log(svc,"DNS: opened Private DNS row");
     return;
    }
   }
  }
  // Scroll Settings list down a few times looking for Private DNS.
  if(scrollTries<4){
   scrollTries++;
   svc.zongScrollDown(root);
   lastAction=now+900;
   Store.log(svc,"DNS: scrolling Settings ("+scrollTries+"/4)");
  }
 }
 private boolean tapNode(QuizAccessibilityService svc,AccessibilityNodeInfo n,String label){
  Rect r=new Rect();n.getBoundsInScreen(r);
  if(r.width()<=0||r.height()<=0)return false;
  AccessibilityNodeInfo cur=n;
  for(int i=0;i<4&&cur!=null;i++){
   if(cur.isClickable()&&cur.isEnabled()&&cur.performAction(AccessibilityNodeInfo.ACTION_CLICK))return true;
   cur=cur.getParent();
  }
  return svc.dispatchTapAt(r.centerX(),r.centerY(),label);
 }
 private String nodeText(AccessibilityNodeInfo n){
  CharSequence a=n.getText(),b=n.getContentDescription();
  return ((a==null?"":a.toString())+" "+(b==null?"":b.toString())).trim();
 }
}
