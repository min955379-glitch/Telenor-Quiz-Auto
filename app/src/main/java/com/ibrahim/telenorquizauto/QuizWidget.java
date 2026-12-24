package com.ibrahim.telenorquizauto;
import android.app.*;import android.appwidget.*;import android.content.*;import android.widget.RemoteViews;
// One-button widget, same state as the app: Claim MBs / Claiming… / Claimed ✓.
// Tap starts directly through the running Accessibility service (only
// My Telenor opens). Tap while claiming cancels. Accessibility OFF opens
// the app setup card. Same provider + layout ids as v2.0, so existing
// widgets keep working after update.
// v2.10 fixes: explicit BroadcastReceiver dispatch (no super.onReceive
// crash for our custom action), per-widget PendingIntent ids, next-day
// refresh, failure reason line, content descriptions.
public class QuizWidget extends AppWidgetProvider{
 static final String ACTION_CLAIM="com.ibrahim.telenorquizauto.WIDGET_CLAIM";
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
  String a=i.getAction();
  if(ACTION_CLAIM.equals(a)){
   // Fixes C6: only our own PendingIntent (carries private per-install
   // token) may start/cancel a run; other apps' broadcasts are ignored.
   if(!Store.widgetTokenValid(c,i.getStringExtra(EXTRA_TOKEN))){updateAll(c);return;}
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
   return;
  }
  // Standard widget actions only -> super handles onUpdate/options/etc.
  // (Fixes: calling super.onReceive for our custom action used to be
  // harmless, but explicit dispatch is correct for all API levels.)
  super.onReceive(c,i);
 }
 static RemoteViews views(Context c){return views(c,0);}
 static RemoteViews views(Context c,int widgetId){
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget);
  boolean run=Store.running(c),done=Store.doneToday(c);
  v.setTextViewText(R.id.widget_start,QuizLogic.claimLabel(run,done));
  v.setContentDescription(R.id.widget_start,"Claim daily free MBs with one tap");
  // Keep button enabled so a next-day tap always triggers onReceive even if
  // the launcher has not run a midnight refresh yet; onReceive itself ignores
  // taps when doneToday(c) is still true.
  v.setBoolean(R.id.widget_start,"setEnabled",true);
  v.setInt(R.id.widget_start,"setBackgroundResource",
   done?R.drawable.widget_btn_grey:R.drawable.widget_btn_gold);
  // Fixes M40: show today's failure reason in the widget title area.
  String fail=Store.failure(c);
  v.setTextViewText(R.id.widget_title,fail.isEmpty()?"Telenor Quiz Auto":QuizLogic.shortFailure(fail));
  v.setContentDescription(R.id.widget_title,"Telenor Quiz Auto");
  Intent claim=new Intent(c,QuizWidget.class);claim.setAction(ACTION_CLAIM);
  // Fixes C6: private token so only our PendingIntent can trigger the run.
  claim.putExtra(EXTRA_TOKEN,Store.widgetToken(c));
  // Fixes M41: unique requestCode per widget instance.
  v.setOnClickPendingIntent(R.id.widget_start,
   PendingIntent.getBroadcast(c,1000+widgetId,claim,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
  return v;
 }
 static void updateAll(Context c){
  AppWidgetManager m=AppWidgetManager.getInstance(c);
  int[] ids=m.getAppWidgetIds(new ComponentName(c,QuizWidget.class));
  for(int id:ids)m.updateAppWidget(id,views(c,id));
 }
}
