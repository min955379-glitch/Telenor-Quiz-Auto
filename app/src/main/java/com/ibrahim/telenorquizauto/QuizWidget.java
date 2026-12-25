package com.ibrahim.telenorquizauto;
import android.app.*;import android.appwidget.*;import android.content.*;import android.widget.RemoteViews;
// Two-button widget: Free MBs and Play & Win (yellow Claim MBs button removed in v2.16).
// Each button starts its own mode directly through the running Accessibility service.
// Tapping the currently running button cancels. Accessibility OFF opens setup card.
public class QuizWidget extends AppWidgetProvider{
 static final String ACTION_CLAIM="com.ibrahim.telenorquizauto.WIDGET_CLAIM";
 static final String EXTRA_TOKEN="token";
 static final String EXTRA_MODE="mode";
 public void onUpdate(Context c,AppWidgetManager m,int[] ids){
  Store.migrate(c);
  for(int id:ids)m.updateAppWidget(id,views(c,id));
 }
 public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,android.os.Bundle o){
  Store.migrate(c);m.updateAppWidget(id,views(c,id));
 }
 public void onEnabled(Context c){Store.migrate(c);updateAll(c);}
 public void onDisabled(Context c){}
 public void onReceive(Context c,Intent i){
  if(i==null)return;
  String a=i.getAction();
  if(ACTION_CLAIM.equals(a)){
   if(!Store.widgetTokenValid(c,i.getStringExtra(EXTRA_TOKEN))){updateAll(c);return;}
   Store.migrate(c);
   int mode=QuizLogic.normalizeMode(i.getIntExtra(EXTRA_MODE,QuizLogic.MODE_FREE));
   if(mode==QuizLogic.MODE_ALL)mode=QuizLogic.MODE_FREE;
   boolean partDone=Store.claimedToday(c,mode==QuizLogic.MODE_FREE?"free_mbs_claimed_date":"quiz_claimed_date");
   if(Store.running(c)){
    if(Store.runMode(c)==mode)Store.cancel(c);
    updateAll(c);return;
   }
   if(partDone){updateAll(c);return;}
   if(!A11yCheck.reallyOn(c)||QuizAccessibilityService.instance==null){
    Intent open=new Intent(c,MainActivity.class);
    open.putExtra("setup",true);
    open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
    try{c.startActivity(open);}catch(Exception ignored){}
    updateAll(c);return;
   }
   QuizAccessibilityService.instance.beginClaim(mode);
   updateAll(c);
   return;
  }
  super.onReceive(c,i);
 }
 static RemoteViews views(Context c){return views(c,0);}
 static RemoteViews views(Context c,int widgetId){
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget);
  boolean run=Store.running(c);
  int runMode=Store.runMode(c);
  boolean freeDone=Store.claimedToday(c,"free_mbs_claimed_date");
  boolean quizDone=Store.claimedToday(c,"quiz_claimed_date");
  v.setTextViewText(R.id.widget_free,QuizLogic.singleLabel(QuizLogic.MODE_FREE,run,runMode,freeDone));
  v.setTextViewText(R.id.widget_play,QuizLogic.singleLabel(QuizLogic.MODE_QUIZ,run,runMode,quizDone));
  v.setInt(R.id.widget_free,"setBackgroundResource",freeDone?R.drawable.widget_btn_grey:R.drawable.widget_btn_gold);
  v.setInt(R.id.widget_play,"setBackgroundResource",quizDone?R.drawable.widget_btn_grey:R.drawable.widget_btn_gold);
  String fail=Store.failure(c);
  v.setTextViewText(R.id.widget_title,fail.isEmpty()?"Telenor Quiz Auto":QuizLogic.shortFailure(fail));
  String tok=Store.widgetToken(c);
  Intent freeI=new Intent(c,QuizWidget.class);freeI.setAction(ACTION_CLAIM);
  freeI.putExtra(EXTRA_TOKEN,tok);freeI.putExtra(EXTRA_MODE,QuizLogic.MODE_FREE);
  v.setOnClickPendingIntent(R.id.widget_free,
   PendingIntent.getBroadcast(c,1000+widgetId*2,freeI,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
  Intent playI=new Intent(c,QuizWidget.class);playI.setAction(ACTION_CLAIM);
  playI.putExtra(EXTRA_TOKEN,tok);playI.putExtra(EXTRA_MODE,QuizLogic.MODE_QUIZ);
  v.setOnClickPendingIntent(R.id.widget_play,
   PendingIntent.getBroadcast(c,1001+widgetId*2,playI,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
  return v;
 }
 static void updateAll(Context c){
  AppWidgetManager m=AppWidgetManager.getInstance(c);
  int[] ids=m.getAppWidgetIds(new ComponentName(c,QuizWidget.class));
  for(int id:ids)m.updateAppWidget(id,views(c,id));
 }
}
