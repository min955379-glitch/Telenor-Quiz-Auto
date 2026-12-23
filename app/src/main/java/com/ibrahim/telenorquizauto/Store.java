package com.ibrahim.telenorquizauto;
import android.content.*;import org.json.*;import java.text.*;import java.util.*;
final class Store{
 static SharedPreferences p(Context c){return c.getSharedPreferences("tqa",0);}
 static String today(){SimpleDateFormat f=new SimpleDateFormat("yyyy-MM-dd",Locale.US);f.setTimeZone(TimeZone.getTimeZone("Asia/Karachi"));return f.format(new Date());}
 static void log(Context c,String s){String old=p(c).getString("log","");String t=new SimpleDateFormat("HH:mm:ss",Locale.US).format(new Date());String v=t+" "+s+"\n"+old;p(c).edit().putString("log",v.substring(0,Math.min(4000,v.length()))).apply();}
 static void saveAnswers(Context c,JSONArray a){p(c).edit().putString("answers",a.toString()).putString("answers_date",today()).apply();}
 static JSONArray answers(Context c){try{return new JSONArray(p(c).getString("answers","[]"));}catch(Exception e){return new JSONArray();}}
 static boolean active(Context c){return p(c).getBoolean("active",false);}
 static void setActive(Context c,boolean v){SharedPreferences.Editor e=p(c).edit().putBoolean("active",v);if(v){e.putLong("started",System.currentTimeMillis()).putInt("stage",-1);}e.apply();
  try{QuizWidget.updateAll(c);}catch(Exception ignored){}}
 static void markClaimed(Context c,String k){p(c).edit().putString(k,today()).apply();try{QuizWidget.updateAll(c);}catch(Exception ignored){}}
 static boolean claimedToday(Context c,String k){return today().equals(p(c).getString(k,""));}
 static int stage(Context c){return p(c).getInt("stage",0);}
 static void setStage(Context c,int v){p(c).edit().putInt("stage",v).apply();}
 static String mode(Context c){return p(c).getString("mode",Config.MODE_ACCESSIBILITY);}
 static void setMode(Context c,String m){p(c).edit().putString("mode",m).apply();}
}
