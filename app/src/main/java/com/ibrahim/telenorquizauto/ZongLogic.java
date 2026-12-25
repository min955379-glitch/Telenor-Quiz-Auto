package com.ibrahim.telenorquizauto;
import java.util.*;
// Pure-Java rules for MyZong (com.zong.customercare) Free MBs Daily Rewards.
// Verified frame-by-frame against the user's real-phone screen recording.
// Completely separate from Telenor's QuizLogic so Telenor stays untouched.
public final class ZongLogic{
 public static final int MODE_ZONG=10;
 public static String norm(String s){
  if(s==null)return "";
  String a=s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9 ]"," ");return a.replaceAll(" +"," ").trim();
 }
 public static String cleanLabel(String s){
  String a=norm(s);String[] w=a.split(" ");
  if(w.length>=2&&w.length%2==0){int h=w.length/2;boolean same=true;
   for(int i=0;i<h;i++)if(!w[i].equals(w[i+h]))same=false;
   if(same)return String.join(" ",Arrays.copyOf(w,h));}
  return a;
 }
 // Strict money-action blocklist for MyZong. NEVER tap Pay Now, Paid Game,
 // Recharge, Pay Loan, Pay Bill, My Bundles, My Plan, Buy, Subscribe, etc.
 public static boolean isForbidden(String s){
  String a=" "+norm(s)+" ";
  String[] bad={
   " pay now "," paid game "," paid mode "," pay loan "," pay bill ",
   " recharge "," loan "," my bundles "," my plan "," bundles ",
   " buy now "," buy "," purchase "," subscribe "," explore now ",
   " make your own bundle "," rs 100 shop "," bachat bazar ",
   " zong 4u "," daraz "," book your number "," pay "," payment ",
   " checkout "," upgrade "," borrow "," order now "," charges "
  };
  for(String w:bad)if(a.contains(w))return true;
  return false;
 }
 public static boolean isBlocked(String s){
  String a=" "+norm(s)+" ";
  String[] bad={
   " enter otp "," otp code "," otp "," captcha "," verify you are human ",
   " enter password "," pin code "," login to continue "," sign in "," log in ",
   " enter cnic "," verification code "," session expired "
  };
  for(String w:bad)if(a.contains(w))return true;
  return false;
 }
 public static boolean isLoading(String s){
  String a=norm(s);
  if(a.isEmpty())return true;
  if(a.contains("please wait")||(" "+a+" ").contains(" loading "))return true;
  if((a.contains("aisa hai future")||a.contains("zong 5g"))
     &&!isHome(s)&&!isDailyRewards(s)&&!isProceedPopup(s)&&!isPaidGameProofPopup(s))return true;
  return false;
 }
 // Home screen from video: "Hello, ..." / "Recharge" / "Pay Loan" / "MB remaining" /
 // "Telecom" / "Free MBs" / bottom nav ("Home", "Usage", "Lumo", "Bundles", "Z Play").
 public static boolean isHome(String s){
  String a=norm(s);
  if(isDailyRewards(s)||isProceedPopup(s)||isPaidGameProofPopup(s))return false;
  boolean hasNav=hasBottomNav(s);
  if(hasNav&&(a.contains("mb remaining")||a.contains("telecom")||a.contains("digital vas")
     ||a.contains("hello")||a.contains("recharge")||a.contains("free mbs")||a.contains("step counter")))return true;
  if(a.contains("telecom")&&(a.contains("free mbs")||a.contains("my bundles")||a.contains("digital vas")))return true;
  // Generic other phones/brands: tile or 2 home signals is enough.
  if(a.contains("free mbs")||a.contains("free mb"))return true;
  int sig=0;String[] hs={"hello","mb remaining","remaining mb","telecom","digital vas","step counter","my number","current balance","data remaining","zong"};
  for(String h:hs)if(a.contains(h))sig++;
  return sig>=2;
 }
 public static boolean hasBottomNav(String s){
  String a=" "+norm(s)+" ";
  int n=0;
  if(a.contains(" home "))n++;
  if(a.contains(" usage "))n++;
  if(a.contains(" lumo "))n++;
  if(a.contains(" bundles "))n++;
  if(a.contains(" z play "))n++;
  return n>=2;
 }
 // Daily Rewards screen (both before and after Shuffle).
 public static boolean isDailyRewards(String s){
  String a=norm(s);
  if(isProceedPopup(s)||isPaidGameProofPopup(s))return false;
  if(a.contains("daily rewards")||a.contains("daily reward"))return a.contains("free mode")||a.contains("paid mode")||a.contains("shuffle")||a.contains("tap on bubble")||a.contains("bubble")||a.contains("rules")||a.contains("history")||a.contains("reward");
  return (a.contains("shuffle")||a.contains("tap on bubble"))&&(a.contains("free mode")||a.contains("bubble"));
 }
 public static boolean isFreeMode(String s){
  String a=norm(s);
  return a.contains("free mode")&&!a.contains("paid mode");
 }
 public static boolean isPaidMode(String s){
  String a=norm(s);
  return a.contains("paid mode")&&!a.contains("free mode");
 }
 public static boolean isTapOnBubble(String s){
  String a=norm(s);
  return a.contains("tap on bubble")||a.contains("tap a bubble");
 }
 public static boolean isShuffleButton(String s){
  return cleanLabel(s).equals("shuffle")&&!isForbidden(s);
 }
 public static boolean isFreeMbsTile(String s){
  String a=cleanLabel(s);
  return (a.equals("free mbs")||a.equals("free mb")||a.equals("free data")||a.equals("daily rewards")||a.equals("daily reward")||a.startsWith("free mbs ")||a.endsWith(" free mbs"))&&!isForbidden(s);
 }
 // Popup after tapping bubble: "Enjoy your free daily reward after this short Ad." + "Proceed"
 public static boolean isProceedPopup(String s){
  String a=norm(s);
  return a.contains("enjoy your free daily reward")||(a.contains("short ad")&&a.contains("proceed"));
 }
 public static boolean isProceedButton(String s){
  return cleanLabel(s).equals("proceed")&&!isForbidden(s);
 }
 // Proof popup after Proceed: "PAID GAME / Congratulations! / You have received 30MB in Free game today. / You can come back tomorrow for free game."
 // Works for ANY MB amount (30MB, 50MB, 100MB, 150MB, 250MB, etc.).
 public static boolean isPaidGameProofPopup(String s){
  String a=norm(s);
  if(a.contains("you have received")&&a.contains("free game today"))return true;
  if(a.contains("congratulations")&&a.contains("come back tomorrow for free game"))return true;
  if(a.contains("come back tomorrow for free game")&&a.contains("remaining time"))return true;
  return false;
 }
 // Close X button on PAID GAME popup — never match Pay Now / Paid Game.
 public static boolean isCloseX(String s){
  if(s==null)return false;
  String t=s.trim(),a=cleanLabel(t);
  if(isForbidden(t))return false;
  return t.equals("×")||t.equals("✕")||t.equals("X")||t.equals("x")
   ||a.equals("close")||a.equals("dismiss");
 }
 // Candidate label to skip when searching for a bubble view.
 public static boolean isNonBubbleLabel(String s){
  String a=cleanLabel(s);
  if(a.isEmpty())return false;
  return a.equals("daily rewards")||a.equals("free mode")||a.equals("paid mode")
   ||a.equals("shuffle")||a.equals("tap on bubble")||a.equals("rules")
   ||a.equals("history")||a.equals("read all the rules")||a.equals("your previous rewards")
   ||a.equals("home")||a.equals("usage")||a.equals("lumo")||a.equals("bundles")||a.equals("z play");
 }
 public static String zongLabel(boolean running,boolean claimed){
  if(claimed)return "Claimed ✓";
  return running?"Claiming…":"Claim Free Zong MBs";
 }

 public static boolean isDismissLabel(String s){
  String a=cleanLabel(s);if(isForbidden(s))return false;
  return a.equals("skip")||a.equals("close")||a.equals("dismiss")||a.equals("not now")||a.equals("no thanks")||a.equals("later")||a.equals("maybe later")||a.equals("got it")||a.equals("ok")||a.equals("cancel")||isCloseX(s);
 }
 public static boolean isAdOrPopup(String s){
  String a=norm(s);
  return a.contains("skip ad")||a.contains("advertisement")||a.contains("sponsored")||a.contains("special offer")||a.contains("limited time offer")||a.contains("not now")||a.contains("maybe later");
 }
 public static boolean isHomeNavLabel(String s){return cleanLabel(s).equals("home")&&!isForbidden(s);}
}
