package com.ibrahim.telenorquizauto;
import android.content.*;import android.provider.Settings;
// Real Accessibility check from Settings.Secure, not a saved flag. The saved
// "a11y" preference can be stale after the user turns the service off.
final class A11yCheck{
 static boolean reallyOn(Context c){
  try{
   if(Settings.Secure.getInt(c.getContentResolver(),Settings.Secure.ACCESSIBILITY_ENABLED,0)!=1)return false;
   String setting=Settings.Secure.getString(c.getContentResolver(),Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
   return QuizLogic.accessibilityListed(setting,c.getPackageName(),QuizAccessibilityService.class.getName());
  }catch(Exception e){return false;}
 }
}
