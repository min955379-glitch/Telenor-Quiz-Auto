package com.ibrahim.telenorquizauto;
import android.app.*;import android.appwidget.*;import android.content.*;import android.widget.RemoteViews;
// Separate one-button widget for Zong Free MBs (v2.17).
public class ZongWidget extends AppWidgetProvider{
 static final String ACTION_CLAIM="com.ibrahim.telenorquizauto.ZONG_WIDGET_CLAIM";
 static final String EXTRA_TOKEN="token";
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
  if(ACTION_CLAIM.equals(i.getAction())){
   if(!Store.widgetTokenValid(c,i.getStringExtra(EXTRA_TOKEN))){updateAll(c);return;}
   Store.migrate(c);
   if(Store.running(c)){
    if(Store.runMode(c)==ZongLogic.MODE_ZONG)Store.cancel(c);
    updateAll(c);return;
   }
   if(Store.claimedToday(c,"zong_claimed_date")){updateAll(c);return;}
   if(!A11yCheck.reallyOn(c)||QuizAccessibilityService.instance==null){
    Intent open=new Intent(c,MainActivity.class);
    open.putExtra("setup",true);
    open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
    try{c.startActivity(open);}catch(Exception ignored){}
    updateAll(c);return;
   }
   QuizAccessibilityService.instance.beginZongClaim();
   updateAll(c);
   return;
  }
  super.onReceive(c,i);
 }
 static RemoteViews views(Context c,int widgetId){
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.zong_widget);
  boolean run=Store.running(c)&&Store.runMode(c)==ZongLogic.MODE_ZONG;
  boolean done=Store.claimedToday(c,"zong_claimed_date");
  v.setTextViewText(R.id.zong_widget_btn,ZongLogic.zongLabel(run,done));
  v.setInt(R.id.zong_widget_btn,"setBackgroundResource",
   done?R.drawable.widget_btn_grey:R.drawable.widget_btn_zong);
  String fail=Store.partFailure(c,"zong");
  v.setTextViewText(R.id.zong_widget_title,fail.isEmpty()?"Zong Free MBs":QuizLogic.shortFailure(fail));
  Intent claim=new Intent(c,ZongWidget.class);claim.setAction(ACTION_CLAIM);
  claim.putExtra(EXTRA_TOKEN,Store.widgetToken(c));
  v.setOnClickPendingIntent(R.id.zong_widget_btn,
   PendingIntent.getBroadcast(c,2000+widgetId,claim,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
  return v;
 }
 static void updateAll(Context c){
  AppWidgetManager m=AppWidgetManager.getInstance(c);
  int[] ids=m.getAppWidgetIds(new ComponentName(c,ZongWidget.class));
  for(int id:ids)m.updateAppWidget(id,views(c,id));
 }
}
