package com.ibrahim.telenorquizauto;
import android.app.*;import android.appwidget.*;import android.content.*;import android.widget.RemoteViews;
// Small resizable Private DNS toggle widget (v2.18).
// One tap toggles ON (selected profile, provider hostname — NEVER Automatic) <-> OFF.
public class DnsWidget extends AppWidgetProvider{
 static final String ACTION_TOGGLE="com.ibrahim.telenorquizauto.DNS_WIDGET_TOGGLE";
 static final String EXTRA_TOKEN="token";
 public void onUpdate(Context c,AppWidgetManager m,int[] ids){
  for(int id:ids)m.updateAppWidget(id,views(c,id));
 }
 public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,android.os.Bundle o){
  m.updateAppWidget(id,views(c,id));
 }
 public void onEnabled(Context c){updateAll(c);}
 public void onDisabled(Context c){}
 public void onReceive(Context c,Intent i){
  if(i==null)return;
  if(ACTION_TOGGLE.equals(i.getAction())){
   if(!Store.widgetTokenValid(c,i.getStringExtra(EXTRA_TOKEN))){updateAll(c);return;}
   DnsState cur=DnsEngine.readState(c);
   boolean wantOn=!cur.isOn();
   if(!DnsEngine.hasDirectPermission(c)&&(!A11yCheck.reallyOn(c)||QuizAccessibilityService.instance==null)){
    Intent open=new Intent(c,DnsActivity.class);
    open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
    try{c.startActivity(open);}catch(Exception ignored){}
    updateAll(c);return;
   }
   DnsEngine.requestSwitch(c,wantOn);
   updateAll(c);
   return;
  }
  super.onReceive(c,i);
 }
 static RemoteViews views(Context c,int widgetId){
  RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.dns_widget);
  boolean isOn=DnsEngine.readState(c).isOn();
  v.setTextViewText(R.id.dns_widget_btn,isOn?"DNS ON":"DNS OFF");
  v.setInt(R.id.dns_widget_btn,"setBackgroundResource",
   isOn?R.drawable.widget_btn_dns_on:R.drawable.widget_btn_dns_off);
  Intent t=new Intent(c,DnsWidget.class);t.setAction(ACTION_TOGGLE);
  t.putExtra(EXTRA_TOKEN,Store.widgetToken(c));
  v.setOnClickPendingIntent(R.id.dns_widget_btn,
   PendingIntent.getBroadcast(c,3000+widgetId,t,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
  return v;
 }
 static void updateAll(Context c){
  AppWidgetManager m=AppWidgetManager.getInstance(c);
  int[] ids=m.getAppWidgetIds(new ComponentName(c,DnsWidget.class));
  for(int id:ids)m.updateAppWidget(id,views(c,id));
 }
}
