package com.ibrahim.telenorquizauto;
import android.app.Activity;import android.content.*;import android.content.pm.PackageManager;
// Honest Shizuku support in this build: detect install + permission and guide
// the user. There is NO Shizuku API library / UserService binder in this APK,
// so it cannot inject taps into My Telenor. Direct mode therefore never sets
// RUNNING and never silently falls back; MainActivity prompts the user.
final class ShizukuCheck{
 static boolean installed(Context c){
  try{c.getPackageManager().getPackageInfo(Config.SHIZUKU_PACKAGE,0);return true;}
  catch(Exception e){return false;}
 }
 static boolean permissionGranted(Context c){
  try{return c.checkSelfPermission(Config.SHIZUKU_PERMISSION)==PackageManager.PERMISSION_GRANTED;}
  catch(Exception e){return false;}
 }
 static int state(Context c){return QuizLogic.shizukuState(installed(c),permissionGranted(c));}
 static String stateText(Context c){
  switch(state(c)){
   case 0:return "Shizuku: not installed";
   case 2:return "Shizuku: installed, permission granted (tap injection not in this build)";
   default:return "Shizuku: installed, permission not granted";
  }
 }
 static boolean openShizuku(Context c){
  try{Intent i=c.getPackageManager().getLaunchIntentForPackage(Config.SHIZUKU_PACKAGE);
   if(i==null)return false;i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);c.startActivity(i);return true;}
  catch(Exception e){return false;}
 }
 static void requestPermission(Activity a){
  try{a.requestPermissions(new String[]{Config.SHIZUKU_PERMISSION},77);}catch(Exception ignored){}
 }
}
