package com.ibrahim.telenorquizauto;
import android.app.*;import android.appwidget.*;import android.content.*;import android.widget.RemoteViews;
// One-button widget, same state as the app: Claim MBs / Claiming… / Claimed ✓.
// Tap starts directly through the running Accessibility service (only
// My Telenor opens). Tap while claiming cancels. Accessibility OFF opens
// the app setup card. Same provider + layout ids as v2.0, so existing
// widgets keep working after update.
public class QuizWidget extends AppWidgetProvider{
 static final String ACTION_CLAIM="com.ibrahim.telenorquizauto.WIDGET_CLAIM";
 public void onUpdate(Context c,AppWidgetManager m,int[] ids){
  Store.migrate(c);
  for(int id:ids)m.updateAppWidget(id,views(c));
 }
 public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,android.os.Bundle o){
  Store.migrate(c);m.updateAppWidget(id,views(c));
 }
 public void onReceive(Context c,Intent i){
  super.onReceive(c,i);
  if(!ACTION_CLAIM.equals(i.getAction()))return;
  Store.migrate(c);
  if(Store.doneToday(c)){updateAll(c);return;}
  if(Store.running(c)){Store.cancel(c);updateAll(c);return;}
  if(!A11yCheck.reallyOn(c)||QuizAccessibilityService.instance==null){
   Intent open=new Intent(c,MainActivity.class);
   open.putExtra("setup",true);
   open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
   try{c.startActivity(open);}catch(Exception ignored){}
   updateAll(c);return;
  }
  QuizAccessibilityService.instance.beginClaim();
  updateAll(c);
 }
 static RemoteViews views(Context c){
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget);
  boolean run=Store.running(c),done=Store.doneToday(c);
  v.setTextViewText(R.id.widget_start,QuizLogic.claimLabel(run,done));
  // Keep button enabled so a next-day tap always triggers onReceive even if
  // the launcher has not run a midnight refresh yet; onReceive itself ignores
  // taps when doneToday(c) is still true.
  v.setBoolean(R.id.widget_start,"setEnabled",true);
  v.setInt(R.id.widget_start,"setBackgroundResource",
   done?R.drawable.widget_btn_grey:R.drawable.widget_btn_gold);
  Intent claim=new Intent(c,QuizWidget.class);claim.setAction(ACTION_CLAIM);
  v.setOnClickPendingIntent(R.id.widget_start,
   PendingIntent.getBroadcast(c,1,claim,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
  return v;
 }
 static void updateAll(Context c){
  AppWidgetManager m=AppWidgetManager.getInstance(c);
  int[] ids=m.getAppWidgetIds(new ComponentName(c,QuizWidget.class));
  for(int id:ids)m.updateAppWidget(id,views(c));
 }
}