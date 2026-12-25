package com.ibrahim.telenorquizauto;
import android.content.*;import android.os.*;import org.json.*;import java.text.*;import java.util.*;
final class Store{
 static SharedPreferences p(Context c){return c.getSharedPreferences("tqa",0);}
 // v2.1 is Accessibility-only: drop any old mode choice on first run.
 static void migrate(Context c){
  SharedPreferences sp=p(c);
  if(sp.contains("mode"))sp.edit().remove("mode").commit();
  if(!sp.getBoolean("v220_undo_cleaned",false)){
   SharedPreferences.Editor e=sp.edit();
   String[] drop={"zong_claimed_date","zong_fail","zong_fail_date","dns_profile_idx","dns_pending_on","dns_pending_host","dns_pending_at"};
   for(String k:drop)e.remove(k);
   int rm=safeInt(c,"run_mode",QuizLogic.MODE_ALL);
   if(rm!=QuizLogic.MODE_ALL&&rm!=QuizLogic.MODE_FREE&&rm!=QuizLogic.MODE_QUIZ){
    e.putInt("run_mode",QuizLogic.MODE_ALL).putBoolean("active",false);
   }
   e.putBoolean("v220_undo_cleaned",true).commit();
   String[] legacyPrefs={"dns","dns_debug","switch_history","dns_latency"};
   for(String pf:legacyPrefs){try{c.deleteSharedPreferences(pf);}catch(Exception ignored){}}
   try{android.app.job.JobScheduler js=(android.app.job.JobScheduler)c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
    if(js!=null){js.cancel(6102);js.cancel(6001);}}catch(Exception ignored){}
  }
 }
 static String today(){SimpleDateFormat f=new SimpleDateFormat("yyyy-MM-dd",Locale.US);f.setTimeZone(TimeZone.getTimeZone("Asia/Karachi"));return f.format(new Date());}
 // Fixes M35: log timestamps in Asia/Karachi with date (was device tz, time only).
 static synchronized void log(Context c,String s){String old=p(c).getString("log","");SimpleDateFormat f=new SimpleDateFormat("yyyy-MM-dd HH:mm:ss",Locale.US);f.setTimeZone(TimeZone.getTimeZone("Asia/Karachi"));String t=f.format(new Date());String v=t+" "+s+"\n"+old;String[] ls=v.split("\n");if(ls.length>100)v=String.join("\n",java.util.Arrays.copyOf(ls,100));p(c).edit().putString("log",v.substring(0,Math.min(12000,v.length()))).apply();}
 static void saveAnswers(Context c,JSONArray a){saveAnswers(c,a,false);}
 // Fixes C7: commit() (synchronous) for critical answers state.
 static void saveAnswers(Context c,JSONArray a,boolean isManual){
  p(c).edit().putString("answers",a.toString()).putString("answers_date",today())
   .putString("answers_source",isManual?"manual":"remote").commit();
  updateWidget(c);}
 static JSONArray answers(Context c){try{return new JSONArray(p(c).getString("answers","[]"));}catch(Exception e){return new JSONArray();}}
 // Safe accessor for automation: returns today's answers ONLY, never stale
 // cached answers from a previous day.
 static JSONArray todayAnswers(Context c){return answersToday(c)?answers(c):new JSONArray();}
 static boolean answersToday(Context c){return today().equals(p(c).getString("answers_date",""))&&answers(c).length()>0;}
 // Fixes M17: unknown source defaults to "" (not "remote") so a fresh
 // load is attempted instead of trusting stale data.
 static boolean answersFromRemoteToday(Context c){return answersToday(c)&&"remote".equals(p(c).getString("answers_source",""));}
 static boolean answersManualToday(Context c){return answersToday(c)&&"manual".equals(p(c).getString("answers_source",""));}
 static boolean active(Context c){return safeBool(c,"active",false);}
 static boolean running(Context c){return active(c);}
 static int generation(Context c){return safeInt(c,"claim_generation",0);}
 // Fixes C7: commit() so generation is durable before setActive.
 static int nextGeneration(Context c){int g=generation(c)+1;p(c).edit().putInt("claim_generation",g).commit();return g;}
 // v2.8 run mode of the current/last run (QuizLogic MODE_*). Kept after
 // the run stops so finish/debug/labels can still read it.
 static int runMode(Context c){return QuizLogic.normalizeMode(safeInt(c,"run_mode",QuizLogic.MODE_ALL));}
 static boolean isRecheck(Context c){return safeBool(c,"is_recheck",false);}
 static void setActive(Context c,boolean v){setActive(c,v,QuizLogic.MODE_ALL,false);}
 static void setActive(Context c,boolean v,int mode){setActive(c,v,mode,false);}
 // Fixes C7: commit() for active/stage/mode (critical run state).
 static void setActive(Context c,boolean v,int mode,boolean recheck){
  SharedPreferences.Editor e=p(c).edit().putBoolean("active",v);
  if(v){int m=QuizLogic.normalizeMode(mode);
   e.putInt("run_mode",m).putBoolean("is_recheck",recheck)
    .putLong("started",System.currentTimeMillis())
    .putInt("stage",QuizLogic.initialStage(m,claimedToday(c,"free_mbs_claimed_date"),claimedToday(c,"quiz_claimed_date")))
    .remove("fail_reason").remove("fail_date");}
  else{e.putBoolean("is_recheck",false);}
  e.commit();updateWidget(c);}
 static void setFailure(Context c,String reason){
  p(c).edit().putBoolean("active",false).putBoolean("is_recheck",false)
   .putString("fail_reason",QuizLogic.shortFailure(reason)).putString("fail_date",today()).commit();
  updateWidget(c);}
 static String failure(Context c){
  if(running(c)||doneToday(c))return "";
  return today().equals(p(c).getString("fail_date",""))?p(c).getString("fail_reason",""):"";}
 static void cancel(Context c){
  nextGeneration(c);
  p(c).edit().putBoolean("active",false).putBoolean("is_recheck",false)
   .putString("fail_reason","Cancelled. Tap to retry.").putString("fail_date",today()).commit();
  log(c,"Cancelled by you");updateWidget(c);}
 // Fixes C7: commit() for claimed proofs.
 static void markClaimed(Context c,String k){
  boolean wasDone=doneToday(c);
  SharedPreferences.Editor e=p(c).edit().putString(k,today());
  // Fixes H24: do NOT clear global failure on a single part's proof;
  // only clear when both parts are done (doneToday). Part failure for
  // the claimed part is still cleared.
  if(doneTodayAfter(c,k))e.remove("fail_reason").remove("fail_date");
  if("free_mbs_claimed_date".equals(k))e.remove("free_fail").remove("free_fail_date");
  if("quiz_claimed_date".equals(k))e.remove("quiz_fail").remove("quiz_fail_date");
  e.commit();updateWidget(c);
  if(doneToday(c)&&!wasDone)vibrate(c);}
 private static boolean doneTodayAfter(Context c,String k){
  String free="free_mbs_claimed_date".equals(k)?today():p(c).getString("free_mbs_claimed_date","");
  String quiz="quiz_claimed_date".equals(k)?today():p(c).getString("quiz_claimed_date","");
  return today().equals(free)&&today().equals(quiz);}
 static boolean claimedToday(Context c,String k){return today().equals(p(c).getString(k,""));}
 // Re-check: forget saved proof for BOTH parts (false claimed fix).
 // Answers/manual/theme kept. Claimed shows again only on real proof.
 static void clearClaimedProofs(Context c){
  p(c).edit().remove("free_mbs_claimed_date").remove("quiz_claimed_date")
   .remove("free_fail").remove("free_fail_date").remove("quiz_fail").remove("quiz_fail_date")
   .remove("fail_reason").remove("fail_date").commit();
  log(c,"Re-check: cleared saved claimed proof; checking Free MBs + Quiz again");
  updateWidget(c);}
 // Fixes M13: clear only one part's proof for single-part re-check.
 static void clearSingleProof(Context c,String k){
  p(c).edit().remove(k).remove(k.equals("free_mbs_claimed_date")?"free_fail":"quiz_fail")
   .remove(k.equals("free_mbs_claimed_date")?"free_fail_date":"quiz_fail_date")
   .remove("fail_reason").remove("fail_date").commit();
  log(c,"Single re-check: cleared "+k+" proof");updateWidget(c);}
 // Claimed only when BOTH Free MBs and Quiz have proof today.
 static boolean doneToday(Context c){return claimedToday(c,"quiz_claimed_date")&&claimedToday(c,"free_mbs_claimed_date");}
 static void setPartFailure(Context c,String part,String reason){
  p(c).edit().putString(part+"_fail",QuizLogic.shortFailure(reason)).putString(part+"_fail_date",today()).commit();}
 static String partFailure(Context c,String part){
  return today().equals(p(c).getString(part+"_fail_date",""))?p(c).getString(part+"_fail",""):"";}
 static int stage(Context c){return safeInt(c,"stage",0);}
 static void setStage(Context c,int v){p(c).edit().putInt("stage",v).commit();}
 // Fixes C13: persist quiz progress across service restarts.
 static int answeredCount(Context c){return safeInt(c,"answered_count",0);}
 static void setAnsweredCount(Context c,int v){p(c).edit().putInt("answered_count",v).commit();}
 static String usedAnswersCsv(Context c){return p(c).getString("used_answers_csv","");}
 static void setUsedAnswersCsv(Context c,String csv){p(c).edit().putString("used_answers_csv",csv).commit();}
 static void clearProgress(Context c){p(c).edit().putInt("answered_count",0).putString("used_answers_csv","").commit();}
 // Fixes C16/H21: persist pending update across rotation/process death.
 static String pendingApk(Context c){return p(c).getString("pending_apk","");}
 static String pendingSha(Context c){return p(c).getString("pending_sha","");}
 static String pendingName(Context c){return p(c).getString("pending_name","");}
 static void setPendingUpdate(Context c,String apk,String sha,String name){
  p(c).edit().putString("pending_apk",apk).putString("pending_sha",sha).putString("pending_name",name).commit();}
 // Fixes C6: widget tap token (private, unknown to other apps).
 static String widgetToken(Context c){String t=p(c).getString("widget_token","");
  if(t==null||t.isEmpty()){t=UUID.randomUUID().toString();p(c).edit().putString("widget_token",t).commit();}
  return t;}
 static boolean widgetTokenValid(Context c,String t){return t!=null&&!t.isEmpty()&&t.equals(p(c).getString("widget_token",""));}
 // Fixes M36: safe prefs access (corruption -> default, not crash).
 static int safeInt(Context c,String k,int def){try{return p(c).getInt(k,def);}catch(Exception e){return def;}}
 static boolean safeBool(Context c,String k,boolean def){try{return p(c).getBoolean(k,def);}catch(Exception e){return def;}}
 static long safeLong(Context c,String k,long def){try{return p(c).getLong(k,def);}catch(Exception e){return def;}}
 static void updateWidget(Context c){try{QuizWidget.updateAll(c);}catch(Exception ignored){}}
 private static void vibrate(Context c){
  try{Vibrator v=(Vibrator)c.getSystemService(Context.VIBRATOR_SERVICE);if(v==null)return;
   if(Build.VERSION.SDK_INT>=26)v.vibrate(VibrationEffect.createOneShot(90,VibrationEffect.DEFAULT_AMPLITUDE));
   else v.vibrate(90);}catch(Exception ignored){}}
}
