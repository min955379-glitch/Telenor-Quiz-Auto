package com.ibrahim.telenorquizauto;
import android.content.*;import android.os.*;import org.json.*;import java.text.*;import java.util.*;
final class Store{
 static SharedPreferences p(Context c){return c.getSharedPreferences("tqa",0);}
 // v2.1 is Accessibility-only: drop any old mode choice on first run.
 static void migrate(Context c){if(p(c).contains("mode"))p(c).edit().remove("mode").apply();}
 static String today(){SimpleDateFormat f=new SimpleDateFormat("yyyy-MM-dd",Locale.US);f.setTimeZone(TimeZone.getTimeZone("Asia/Karachi"));return f.format(new Date());}
 static void log(Context c,String s){String old=p(c).getString("log","");String t=new SimpleDateFormat("HH:mm:ss",Locale.US).format(new Date());String v=t+" "+s+"\n"+old;p(c).edit().putString("log",v.substring(0,Math.min(4000,v.length()))).apply();}
 static void saveAnswers(Context c,JSONArray a){p(c).edit().putString("answers",a.toString()).putString("answers_date",today()).apply();updateWidget(c);}
 static JSONArray answers(Context c){try{return new JSONArray(p(c).getString("answers","[]"));}catch(Exception e){return new JSONArray();}}
 static boolean answersToday(Context c){return today().equals(p(c).getString("answers_date",""))&&answers(c).length()>0;}
 static boolean active(Context c){return p(c).getBoolean("active",false);}
 static boolean loading(Context c){return p(c).getBoolean("loading",false);}
 static boolean running(Context c){return active(c)||loading(c);}
 static int generation(Context c){return p(c).getInt("claim_generation",0);}
 static int nextGeneration(Context c){int g=generation(c)+1;p(c).edit().putInt("claim_generation",g).apply();return g;}
 static void setLoading(Context c,boolean v){p(c).edit().putBoolean("loading",v).apply();updateWidget(c);}
 static void setActive(Context c,boolean v){
  SharedPreferences.Editor e=p(c).edit().putBoolean("active",v);
  if(v){e.putLong("started",System.currentTimeMillis()).putInt("stage",-1).putBoolean("loading",false).remove("fail_reason").remove("fail_date");}
  e.apply();updateWidget(c);}
 static void setFailure(Context c,String reason){
  p(c).edit().putBoolean("active",false).putBoolean("loading",false)
   .putString("fail_reason",QuizLogic.shortFailure(reason)).putString("fail_date",today()).apply();
  updateWidget(c);}
 static String failure(Context c){
  if(running(c)||doneToday(c))return "";
  return today().equals(p(c).getString("fail_date",""))?p(c).getString("fail_reason",""):"";}
 static void cancel(Context c){
  nextGeneration(c);
  p(c).edit().putBoolean("active",false).putBoolean("loading",false)
   .putString("fail_reason","Cancelled. Tap to retry.").putString("fail_date",today()).apply();
  log(c,"Cancelled by you");updateWidget(c);}
 static void markClaimed(Context c,String k){
  boolean wasDone=doneToday(c);
  SharedPreferences.Editor e=p(c).edit().putString(k,today());
  if("quiz_claimed_date".equals(k))e.remove("fail_reason").remove("fail_date");
  e.apply();updateWidget(c);
  if("quiz_claimed_date".equals(k)&&!wasDone)vibrate(c);}
 static boolean claimedToday(Context c,String k){return today().equals(p(c).getString(k,""));}
 // Proof-based completion of today's tasks (quiz win / already-played proof).
 static boolean doneToday(Context c){return claimedToday(c,"quiz_claimed_date");}
 static int stage(Context c){return p(c).getInt("stage",0);}
 static void setStage(Context c,int v){p(c).edit().putInt("stage",v).apply();}
 static void updateWidget(Context c){try{QuizWidget.updateAll(c);}catch(Exception ignored){}}
 private static void vibrate(Context c){
  try{Vibrator v=(Vibrator)c.getSystemService(Context.VIBRATOR_SERVICE);if(v==null)return;
   if(Build.VERSION.SDK_INT>=26)v.vibrate(VibrationEffect.createOneShot(90,VibrationEffect.DEFAULT_AMPLITUDE));
   else v.vibrate(90);}catch(Exception ignored){}}
}
