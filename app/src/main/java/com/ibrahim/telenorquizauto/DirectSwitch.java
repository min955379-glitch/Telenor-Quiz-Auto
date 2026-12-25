package com.ibrahim.telenorquizauto;
// Pure-Java direct Private DNS switching policy with read-back verification.
public final class DirectSwitch{
 public interface Backend{
  boolean permissionGranted();
  boolean write(String key,String value);
  DnsState read();
 }
 public enum Result{SUCCESS,NO_PERMISSION,INVALID_HOST,WRITE_REJECTED,SECURITY_ERROR,READ_FAILED,VERIFY_MISMATCH}
 private DirectSwitch(){}
 public static Result execute(Backend b,DnsState.Target target,String hostname){
  if(!b.permissionGranted())return Result.NO_PERMISSION;
  String host=DnsProfiles.normalizeHostname(hostname);
  if(target==DnsState.Target.ON&&!DnsProfiles.isValidHostname(host))return Result.INVALID_HOST;
  try{
   if(target==DnsState.Target.ON&&!b.write(DnsState.KEY_SPECIFIER,host))return Result.WRITE_REJECTED;
   String mode=target==DnsState.Target.ON?DnsState.VALUE_HOSTNAME:DnsState.VALUE_OFF;
   if(!b.write(DnsState.KEY_MODE,mode))return Result.WRITE_REJECTED;
  }catch(SecurityException e){return Result.SECURITY_ERROR;}
   catch(RuntimeException e){return Result.WRITE_REJECTED;}
  try{
   DnsState after=b.read();
   if(after==null||after.mode==DnsState.Mode.UNKNOWN)return Result.READ_FAILED;
   return after.matchesTarget(target,host)?Result.SUCCESS:Result.VERIFY_MISMATCH;
  }catch(RuntimeException e){return Result.READ_FAILED;}
 }
}
