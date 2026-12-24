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
    // Fixes M18: preserve original fetch error, append manual problem.
    if(m.size()>Config.MAX_ANSWERS)msg=msg+" (Manual answers: maximum "+Config.MAX_ANSWERS+")";
   }catch(Exception ignored){}
   throw new IllegalStateException(msg);
  }
 }
 static JSONArray fetch()throws Exception{
  HttpURLConnection c=(HttpURLConnection)new URL(Config.ANSWERS_URL+"?t="+System.currentTimeMillis()).openConnection();
  try{
   c.setConnectTimeout(12000);c.setReadTimeout(12000);c.setRequestProperty("Cache-Control","no-cache");c.setUseCaches(false);
   c.setRequestProperty("User-Agent","TelenorQuizAuto/"+Config.VERSION_NAME);
   if(c.getResponseCode()!=200)throw new IOException("Answers server HTTP "+c.getResponseCode());
   // Fixes H16: refuse absurdly large payloads before reading.
   long len=c.getContentLengthLong();
   if(len>1024*1024)throw new IOException("Answers file too large");
   JSONObject j=new JSONObject(read(c.getInputStream()));
   if(!Store.today().equals(j.optString("date")))throw new IOException("Today answers not uploaded yet ("+j.optString("date","no date")+")");
   JSONArray a=j.getJSONArray("answers");
   if(!QuizLogic.validAnswerCount(a.length()))throw new IOException("Answers must be 1-"+Config.MAX_ANSWERS+", got "+a.length());
   // Fixes M52: strict validation (question_no sequence when present,
   // non-empty correct_text). Empty question_text is allowed here for
   // backward compatibility with update-answers.sh, but the quiz stage
   // refuses to guess from order for REMOTE data (C9) — only manual
   // answers (explicit user entry, in order) may use order fallback.
   for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);
    if(o==null||o.optString("correct_text").trim().isEmpty())throw new IOException("Answer Q"+(i+1)+" is empty");
    if(o.has("question_no")){int qn=o.optInt("question_no",i+1);
     if(qn!=i+1)throw new IOException("Answer Q"+(i+1)+" has wrong question_no "+qn);}}
   return a;
  }finally{c.disconnect();}
 }
 static String read(InputStream in)throws Exception{
  try(InputStream src=in){
   ByteArrayOutputStream o=new ByteArrayOutputStream();byte[]b=new byte[8192];int n;
   // Fixes H16: !=-1 loop (was >0) + 1MB cap.
   while((n=src.read(b))!=-1){o.write(b,0,n);if(o.size()>1024*1024)throw new IOException("Answers file too large");}
   return o.toString("UTF-8");
  }
 }
}
