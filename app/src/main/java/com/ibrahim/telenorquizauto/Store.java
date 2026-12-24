package com.ibrahim.telenorquizauto;
import android.content.*;import android.os.*;import org.json.*;import java.text.*;import java.util.*;
final class Store{
 static SharedPreferences p(Context c){return c.getSharedPreferences("tqa",0);}
 // v2.1 is Accessibility-only: drop any old mode choice on first run.
 static void migrate(Context c){if(p(c).contains("mode"))p(c).edit().remove("mode").apply();}
 static String today(){SimpleDateFormat f=new SimpleDateFormat("yyyy-MM-dd",Locale.US);f.setTimeZone(TimeZone.getTimeZone("Asia/Karachi"));return f.format(new Date());}
 static synchronized void log(Context c,String s){String old=p(c).getString("log","");String t=new SimpleDateFormat("HH:mm:ss",Locale.US).format(new Date());String v=t+" "+s+"\n"+old;String[] ls=v.split("\n");if(ls.length>100)v=String.join("\n",java.util.Arrays.copyOf(ls,100));p(c).edit().putString("log",v.substring(0,Math.min(12000,v.length()))).apply();}
 static void saveAnswers(Context c,JSONArray a){saveAnswers(c,a,false);}
 static void saveAnswers(Context c,JSONArray a,boolean isManual){
  p(c).edit().putString("answers",a.toString()).putString("answers_date",today())
   .putString("answers_source",isManual?"manual":"remote").apply();
  updateWidget(c);}
 static JSONArray answers(Context c){try{return new JSONArray(p(c).getString("answers","[]"));}catch(Exception e){return new JSONArray();}}
 // Safe accessor for automation: returns today's answers ONLY, never stale
 // cached answers from a previous day.
 static JSONArray todayAnswers(Context c){return answersToday(c)?answers(c):new JSONArray();}
 static boolean answersToday(Context c){return today().equals(p(c).getString("answers_date",""))&&answers(c).length()>0;}
 static boolean answersFromRemoteToday(Context c){return answersToday(c)&&"remote".equals(p(c).getString("answers_source","remote"));}
 static boolean answersManualToday(Context c){return answersToday(c)&&"manual".equals(p(c).getString("answers_source",""));}
 static boolean active(Context c){return p(c).getBoolean("active",false);}
 static boolean running(Context c){return active(c);}
 static int generation(Context c){return p(c).getInt("claim_generation",0);}
 static int nextGeneration(Context c){int g=generation(c)+1;p(c).edit().putInt("claim_generation",g).apply();return g;}
 // v2.8 run mode of the current/last run (QuizLogic MODE_*). Kept after
 // the run stops so finish/debug/labels can still read it.
 static int runMode(Context c){return QuizLogic.normalizeMode(p(c).getInt("run_mode",QuizLogic.MODE_ALL));}
 static boolean isRecheck(Context c){return p(c).getBoolean("is_recheck",false);}
 static void setActive(Context c,boolean v){setActive(c,v,QuizLogic.MODE_ALL,false);}
 static void setActive(Context c,boolean v,int mode){setActive(c,v,mode,false);}
 static void setActive(Context c,boolean v,int mode,boolean recheck){
  SharedPreferences.Editor e=p(c).edit().putBoolean("active",v);
  if(v){int m=QuizLogic.normalizeMode(mode);
   e.putInt("run_mode",m).putBoolean("is_recheck",recheck)
    .putLong("started",System.currentTimeMillis())
    .putInt("stage",QuizLogic.initialStage(m,claimedToday(c,"free_mbs_claimed_date"),claimedToday(c,"quiz_claimed_date")))
    .remove("fail_reason").remove("fail_date");}
  else{e.putBoolean("is_recheck",false);}
  e.apply();updateWidget(c);}
 static void setFailure(Context c,String reason){
  p(c).edit().putBoolean("active",false).putBoolean("is_recheck",false)
   .putString("fail_reason",QuizLogic.shortFailure(reason)).putString("fail_date",today()).apply();
  updateWidget(c);}
 static String failure(Context c){
  if(running(c)||doneToday(c))return "";
  return today().equals(p(c).getString("fail_date",""))?p(c).getString("fail_reason",""):"";}
 static void cancel(Context c){
  nextGeneration(c);
  p(c).edit().putBoolean("active",false).putBoolean("is_recheck",false)
   .putString("fail_reason","Cancelled. Tap to retry.").putString("fail_date",today()).apply();
  log(c,"Cancelled by you");updateWidget(c);}
 static void markClaimed(Context c,String k){
  boolean wasDone=doneToday(c);
  SharedPreferences.Editor e=p(c).edit().putString(k,today());
  e.remove("fail_reason").remove("fail_date");
  // Proof clears only that part's saved failure; the other part is
  // untouched (single-part runs update only their own part).
  if("free_mbs_claimed_date".equals(k))e.remove("free_fail").remove("free_fail_date");
  if("quiz_claimed_date".equals(k))e.remove("quiz_fail").remove("quiz_fail_date");
  e.apply();updateWidget(c);
  if(doneToday(c)&&!wasDone)vibrate(c);}
 static boolean claimedToday(Context c,String k){return today().equals(p(c).getString(k,""));}
 // Re-check: forget saved proof for BOTH parts (false claimed fix).
 // Answers/manual/theme kept. Claimed shows again only on real proof.
 static void clearClaimedProofs(Context c){
  p(c).edit().remove("free_mbs_claimed_date").remove("quiz_claimed_date")
   .remove("free_fail").remove("free_fail_date").remove("quiz_fail").remove("quiz_fail_date")
   .remove("fail_reason").remove("fail_date").apply();
  log(c,"Re-check: cleared saved claimed proof; checking Free MBs + Quiz again");
  updateWidget(c);}
 // Claimed only when BOTH Free MBs and Quiz have proof today.
 static boolean doneToday(Context c){return claimedToday(c,"quiz_claimed_date")&&claimedToday(c,"free_mbs_claimed_date");}
 static void setPartFailure(Context c,String part,String reason){
  p(c).edit().putString(part+"_fail",QuizLogic.shortFailure(reason)).putString(part+"_fail_date",today()).apply();}
 static String partFailure(Context c,String part){
  return today().equals(p(c).getString(part+"_fail_date",""))?p(c).getString(part+"_fail",""):"";}
 static int stage(Context c){return p(c).getInt("stage",0);}
 static void setStage(Context c,int v){p(c).edit().putInt("stage",v).apply();}
 static void updateWidget(Context c){try{QuizWidget.updateAll(c);}catch(Exception ignored){}}
 private static void vibrate(Context c){
  try{Vibrator v=(Vibrator)c.getSystemService(Context.VIBRATOR_SERVICE);if(v==null)return;
   if(Build.VERSION.SDK_INT>=26)v.vibrate(VibrationEffect.createOneShot(90,VibrationEffect.DEFAULT_AMPLITUDE));
   else v.vibrate(90);}catch(Exception ignored){}}
}