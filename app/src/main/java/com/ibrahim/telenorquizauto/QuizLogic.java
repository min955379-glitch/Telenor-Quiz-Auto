package com.ibrahim.telenorquizauto;
import java.util.*;
public final class QuizLogic {
 public static String norm(String s){ if(s==null)return ""; return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9 ]"," ").replaceAll("\\s+"," ").trim(); }
 public static boolean textMatch(String node,String target){ String a=norm(node),b=norm(target); if(a.isEmpty()||b.isEmpty())return false; if(a.equals(b))return true; if(b.length()>=4&&(a.contains(b)||b.contains(a)))return true; return false; }
 public static double similarity(String a,String b){ Set<String>x=new HashSet<>(Arrays.asList(norm(a).split(" "))),y=new HashSet<>(Arrays.asList(norm(b).split(" "))); x.remove("");y.remove(""); if(x.isEmpty()||y.isEmpty())return 0; int n=0; for(String w:x)if(y.contains(w))n++; return (double)n/Math.max(x.size(),y.size()); }
 public static boolean isBlocked(String s){ String a=norm(s); String[] b={"enter otp","otp code","captcha","verify you are human","enter password","pin code","login to continue"}; for(String w:b)if(a.contains(w))return true; return false; }
 public static boolean isForbidden(String s){ String a=norm(s); String[] b={"buy now","buy package","easyload","easy load","recharge","explore packages","subscribe","make your own package","get loan"}; for(String w:b)if(a.contains(w))return true; return false; }
 public static boolean isAlreadyPlayed(String s){ String a=norm(s); return a.contains("already played today")||a.contains("come again tomorrow to win"); }
 public static boolean isFreeMbsDone(String s){ String a=norm(s); return a.contains("tomorrow s reward will be ready")||a.contains("already availed")||a.contains("already collected"); }
 public static boolean isFreeMbsScreen(String s){ String a=norm(s); return a.contains("free mbs")&&(a.contains("day 1")||a.contains("availed")||a.contains("reward will be")); }
 public static boolean isClaimButton(String s){ String a=norm(s); if(isForbidden(s))return false; return a.equals("claim")||a.equals("collect")||a.equals("avail")||a.equals("claim reward")||a.equals("collect reward")||a.equals("get reward")||a.equals("claim now")||a.equals("collect now"); }
 public static boolean isHomeScreen(String s){ String a=norm(s);
  if(a.contains("rewards zone")&&(a.contains("free mbs")||a.contains("play win")||a.contains("remaining usage")||a.contains("digital services")))return true;
  if(a.contains("remaining usage")&&a.contains("balance")&&a.contains("rewards zone"))return true;
  return false; }
 public static boolean hasBottomNav(String s){ String a=norm(s); return a.contains("packages")&&a.contains("self service")&&a.contains("infotainment"); }
 public static boolean needsHomeRecovery(String s){ return !isHomeScreen(s); }
 public static boolean isNav(String s){ String a=norm(s); return a.equals("play win")||a.equals("play and win")||a.contains("test your skills")||a.equals("free mbs")||a.equals("free mb")||a.contains("daily quiz")||a.equals("quiz"); }
 public static boolean isNext(String s){ String a=norm(s); if(isForbidden(s))return false; return a.equals("next")||a.equals("submit")||a.equals("claim")||a.equals("claim reward")||a.equals("done")||a.equals("continue")||a.equals("play")||a.equals("start quiz"); }
 public static List<String> parseManual(String raw){ List<String>o=new ArrayList<>(); if(raw==null)return o; for(String l:raw.split("\n")){ String s=l.trim().replaceFirst("(?i)^Q\\d+\\s*[:.-]?\\s*(Answer\\s*:\\s*)?","").trim(); if(!s.isEmpty())o.add(s);} return o; }
}
