package com.ibrahim.telenorquizauto;
import java.util.Locale;
// Pure-Java Private DNS state parser (merged from PrivateDNSToggle).
public final class DnsState{
 public enum Mode{OFF,AUTOMATIC,HOSTNAME,UNKNOWN}
 public enum Target{ON,OFF}
 public static final String KEY_MODE="private_dns_mode";
 public static final String KEY_SPECIFIER="private_dns_specifier";
 public static final String VALUE_OFF="off";
 public static final String VALUE_AUTOMATIC="opportunistic";
 public static final String VALUE_HOSTNAME="hostname";
 public final Mode mode;
 public final String specifier;
 public final String rawMode;
 public DnsState(String rawMode,String rawSpecifier){
  this.rawMode=rawMode;
  this.specifier=rawSpecifier==null?"":rawSpecifier.trim();
  if(rawMode==null||rawMode.trim().isEmpty()){this.mode=Mode.AUTOMATIC;}
  else{
   String m=rawMode.trim().toLowerCase(Locale.ROOT);
   if(VALUE_OFF.equals(m))this.mode=Mode.OFF;
   else if(VALUE_AUTOMATIC.equals(m)||"automatic".equals(m))this.mode=Mode.AUTOMATIC;
   else if(VALUE_HOSTNAME.equals(m))this.mode=Mode.HOSTNAME;
   else this.mode=Mode.UNKNOWN;
  }
 }
 // ON means provider hostname ONLY — Automatic (opportunistic) is NOT ON.
 public boolean isOn(){return mode==Mode.HOSTNAME&&!specifier.isEmpty();}
 public boolean isOff(){return mode==Mode.OFF;}
 public boolean isAutomatic(){return mode==Mode.AUTOMATIC;}
 public boolean matchesTarget(Target target,String wantHost){
  if(target==Target.ON)return isOn()&&wantHost!=null&&specifier.equalsIgnoreCase(wantHost.trim());
  return isOff();
 }
}
