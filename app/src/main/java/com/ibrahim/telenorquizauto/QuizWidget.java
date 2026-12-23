package com.ibrahim.telenorquizauto;
import android.app.*;import android.appwidget.*;import android.content.*;import android.widget.RemoteViews;
// Small resizable home-screen widget: status + Start / Stop.
// Start opens MainActivity (same Accessibility/Shizuku gate as in-app START,
// never runs silently). Stop stops directly and refreshes the widget.
public class QuizWidget extends AppWidgetProvider{
 static final String ACTION_STOP="com.ibrahim.telenorquizauto.WIDGET_STOP";
 public void onUpdate(Context c,AppWidgetManager m,int[] ids){for(int id:ids)m.updateAppWidget(id,views(c));}
 public void onReceive(Context c,Intent i){
  super.onReceive(c,i);
  if(ACTION_STOP.equals(i.getAction())){
   Store.setActive(c,false);Store.log(c,"Stopped from widget");updateAll(c);
  }
 }
 static RemoteViews views(Context c){
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget);
  boolean run=Store.active(c);
  String claimed=Store.claimedToday(c,"quiz_claimed_date")?"Claimed today"
    :Store.claimedToday(c,"free_mbs_claimed_date")?"Free MBs claimed":"Not claimed yet";
  v.setTextViewText(R.id.widget_status,(run?"● RUNNING":"○ STOPPED")+"  •  "+claimed);
  Intent start=new Intent(c,MainActivity.class);
  start.putExtra("autostart",true);
  start.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
  v.setOnClickPendingIntent(R.id.widget_start,
   PendingIntent.getActivity(c,1,start,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
  Intent stop=new Intent(c,QuizWidget.class);stop.setAction(ACTION_STOP);
  v.setOnClickPendingIntent(R.id.widget_stop,
   PendingIntent.getBroadcast(c,2,stop,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
  return v;
 }
 static void updateAll(Context c){
  AppWidgetManager m=AppWidgetManager.getInstance(c);
  int[] ids=m.getAppWidgetIds(new ComponentName(c,QuizWidget.class));
  for(int id:ids)m.updateAppWidget(id,views(c));
 }
}
