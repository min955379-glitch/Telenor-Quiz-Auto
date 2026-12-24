package com.ibrahim.telenorquizauto;
import android.content.Context;import org.json.*;import java.io.*;import java.net.*;import java.util.*;
// Shared by the app screen and the widget (via the Accessibility service),
// so both start paths load answers exactly the same way.
final class AnswersLoader{
 static String load(Context c){
  try{JSONArray a=fetch();Store.saveAnswers(c,a,false);return "Loaded "+a.length()+" answers";}
  catch(Exception e){
   String msg="Answer load failed: "+e.getMessage();
   try{
    List<String>m=QuizLogic.parseManual(Store.p(c).getString("manual",""));
    if(!m.isEmpty()&&QuizLogic.validAnswerCount(m.size())){
     JSONArray a=new JSONArray();
     for(String s:m){JSONObject o=new JSONObject();o.put("question_text","");o.put("correct_text",s);a.put(o);}
     Store.saveAnswers(c,a,true);return "Using "+m.size()+" manual answers";
    }
    if(m.size()>Config.MAX_ANSWERS)msg="Manual answers: maximum "+Config.MAX_ANSWERS;
   }catch(Exception ignored){}
   throw new IllegalStateException(msg);
  }
 }
 static JSONArray fetch()throws Exception{
  HttpURLConnection c=(HttpURLConnection)new URL(Config.ANSWERS_URL+"?t="+System.currentTimeMillis()).openConnection();
  try{
   c.setConnectTimeout(12000);c.setReadTimeout(12000);c.setRequestProperty("Cache-Control","no-cache");c.setUseCaches(false);
   if(c.getResponseCode()!=200)throw new IOException("Answers server HTTP "+c.getResponseCode());
   JSONObject j=new JSONObject(read(c.getInputStream()));
   if(!Store.today().equals(j.optString("date")))throw new IOException("Today answers not uploaded yet ("+j.optString("date","no date")+")");
   JSONArray a=j.getJSONArray("answers");
   if(!QuizLogic.validAnswerCount(a.length()))throw new IOException("Answers must be 1-"+Config.MAX_ANSWERS+", got "+a.length());
   for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);
    if(o==null||o.optString("correct_text").trim().isEmpty())throw new IOException("Answer Q"+(i+1)+" is empty");}
   return a;
  }finally{c.disconnect();}
 }
 static String read(InputStream in)throws Exception{
  try(InputStream src=in){
   ByteArrayOutputStream o=new ByteArrayOutputStream();byte[]b=new byte[8192];int n;
   while((n=src.read(b))>0)o.write(b,0,n);return o.toString("UTF-8");
  }
 }
}