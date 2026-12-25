package com.ibrahim.telenorquizauto;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;
// Coordinates Private DNS state, profile preference, Layer 1 direct switch,
// Layer 2 Accessibility handoff, and Layer 3 manual fallback.
final class DnsEngine{
 static final int MODE_DNS=20;
 static final String ACTION_PRIVATE_DNS="android.settings.PRIVATE_DNS_SETTINGS";
 static final String K_PROFILE="dns_profile_idx";
 static final String K_PENDING_ON="dns_pending_on";
 static final String K_PENDING_HOST="dns_pending_host";
 static final String K_PENDING_AT="dns_pending_at";
 static final long PENDING_TIMEOUT_MS=60000L;

 static boolean isSupported(){return Build.VERSION.SDK_INT>=Build.VERSION_CODES.P;}
 static int profileIndex(Context c){return DnsProfiles.clamp(Store.safeInt(c,K_PROFILE,DnsProfiles.DEFAULT_INDEX));}
 static void setProfileIndex(Context c,int idx){
  Store.p(c).edit().putInt(K_PROFILE,DnsProfiles.clamp(idx)).commit();
  updateWidget(c);
 }
 static String selectedHost(Context c){return DnsProfiles.host(profileIndex(c));}
 static String selectedName(Context c){return DnsProfiles.name(profileIndex(c));}
 static boolean hasDirectPermission(Context c){
  return c.checkSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS)==PackageManager.PERMISSION_GRANTED;
 }
 static DnsState readState(Context c){
  if(!isSupported())return new DnsState(null,null);
  try{
   return new DnsState(
    Settings.Global.getString(c.getContentResolver(),DnsState.KEY_MODE),
    Settings.Global.getString(c.getContentResolver(),DnsState.KEY_SPECIFIER));
  }catch(Exception e){return new DnsState("unreadable",null);}
 }
 static String statusText(Context c){
  if(!isSupported())return "Private DNS needs Android 9+";
  DnsState s=readState(c);
  if(s.isOn()){
   int idx=DnsProfiles.indexOfHost(s.specifier);
   return "ON • "+(idx>=0?DnsProfiles.name(idx):s.specifier);
  }
  if(s.isOff())return "OFF";
  if(s.isAutomatic())return "Automatic (not provider ON)";
  return "Unknown";
 }
 static boolean hasPending(Context c){
  long at=Store.safeLong(c,K_PENDING_AT,0);
  if(at<=0)return false;
  if(System.currentTimeMillis()-at>PENDING_TIMEOUT_MS){clearPending(c);return false;}
  return true;
 }
 static void setPending(Context c,boolean wantOn,String host){
  Store.p(c).edit()
   .putBoolean(K_PENDING_ON,wantOn)
   .putString(K_PENDING_HOST,DnsProfiles.normalizeHostname(host))
   .putLong(K_PENDING_AT,System.currentTimeMillis())
   .commit();
 }
 static void clearPending(Context c){
  Store.p(c).edit().remove(K_PENDING_ON).remove(K_PENDING_HOST).remove(K_PENDING_AT).commit();
 }
 static DirectSwitch.Result tryDirect(Context c,boolean wantOn,String host){
  if(!isSupported())return DirectSwitch.Result.WRITE_REJECTED;
  return DirectSwitch.execute(new DirectSwitch.Backend(){
   public boolean permissionGranted(){return hasDirectPermission(c);}
   public boolean write(String key,String value){return Settings.Global.putString(c.getContentResolver(),key,value);}
   public DnsState read(){return readState(c);}
  },wantOn?DnsState.Target.ON:DnsState.Target.OFF,host);
 }
 // Returns: "done" | "a11y" | "manual" | "unsupported"
 static String requestSwitch(Context c,boolean wantOn){
  if(!isSupported()){toast(c,"Private DNS requires Android 9 or newer.");return "unsupported";}
  String host=selectedHost(c);
  DnsState cur=readState(c);
  if(cur.matchesTarget(wantOn?DnsState.Target.ON:DnsState.Target.OFF,host)){
   toast(c,wantOn?"Private DNS already ON ("+selectedName(c)+")":"Private DNS already OFF");
   updateWidget(c);
   return "done";
  }
  // Layer 1: Direct write if phone granted WRITE_SECURE_SETTINGS.
  if(hasDirectPermission(c)){
   DirectSwitch.Result r=tryDirect(c,wantOn,host);
   if(r==DirectSwitch.Result.SUCCESS){
    Store.log(c,"DNS direct "+(wantOn?"ON "+host:"OFF")+" verified");
    toast(c,wantOn?"Private DNS ON • "+selectedName(c):"Private DNS OFF");
    updateWidget(c);
    return "done";
   }
   Store.log(c,"DNS direct failed: "+r);
  }
  // Layer 2: Accessibility Settings automation (if service is ON).
  if(A11yCheck.reallyOn(c)&&QuizAccessibilityService.instance!=null){
   setPending(c,wantOn,host);
   Store.log(c,"DNS Accessibility started: "+(wantOn?"ON "+host:"OFF"));
   toast(c,wantOn?"Turning Private DNS ON…":"Turning Private DNS OFF…");
   openPrivateDnsSettings(c);
   return "a11y";
  }
  // Layer 3: Guided manual fallback — copy hostname for ON, open Settings.
  if(wantOn){
   try{
    ClipboardManager cm=(ClipboardManager)c.getSystemService(Context.CLIPBOARD_SERVICE);
    if(cm!=null)cm.setPrimaryClip(ClipData.newPlainText("dns_host",host));
   }catch(Exception ignored){}
   toast(c,"Copied hostname! Pick 'Private DNS provider hostname', paste & Save.");
  }else{
   toast(c,"Select 'Off' and tap Save.");
  }
  openPrivateDnsSettings(c);
  return "manual";
 }
 static boolean openPrivateDnsSettings(Context c){
  String[] actions={ACTION_PRIVATE_DNS,Settings.ACTION_WIRELESS_SETTINGS,Settings.ACTION_SETTINGS};
  for(String act:actions){
   try{
    Intent i=new Intent(act);
    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
    c.startActivity(i);
    return true;
   }catch(Exception ignored){}
  }
  return false;
 }
 static void updateWidget(Context c){
  try{DnsWidget.updateAll(c);}catch(Exception ignored){}
 }
 static void toast(Context c,String msg){
  try{Toast.makeText(c,msg,Toast.LENGTH_LONG).show();}catch(Exception ignored){}
 }
}
