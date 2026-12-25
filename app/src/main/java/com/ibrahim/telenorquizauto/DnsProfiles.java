package com.ibrahim.telenorquizauto;
import java.util.Locale;
// Pure-Java DNS profile catalogue (5 profiles, merged from PrivateDNSToggle).
public final class DnsProfiles{
 private DnsProfiles(){}
 public static final int DEFAULT_INDEX=0;
 public static final String[] NAMES={
  "Ad Blocking",
  "Family / Adult Blocking",
  "Fast Web Loading",
  "Ads & Tracking Blocking",
  "Security / Malware Blocking"
 };
 public static final String[] HOSTS={
  "dns.adguard-dns.com",      // 0: Ad Blocking (default)
  "family.adguard-dns.com",   // 1: Family / Adult Blocking
  "one.one.one.one",          // 2: Fast Web Loading
  "p2.freedns.controld.com",  // 3: Ads & Tracking Blocking
  "dns.quad9.net"             // 4: Security / Malware Blocking
 };
 public static int count(){return HOSTS.length;}
 public static int clamp(int idx){return (idx<0||idx>=HOSTS.length)?DEFAULT_INDEX:idx;}
 public static String name(int idx){return NAMES[clamp(idx)];}
 public static String host(int idx){return HOSTS[clamp(idx)];}
 public static int indexOfHost(String host){
  if(host==null)return -1;
  String h=normalizeHostname(host);
  for(int i=0;i<HOSTS.length;i++)if(HOSTS[i].equalsIgnoreCase(h))return i;
  return -1;
 }
 public static String normalizeHostname(String host){
  return host==null?"":host.trim().toLowerCase(Locale.ROOT);
 }
 public static boolean isValidHostname(String host){
  if(host==null)return false;
  String h=host.trim();
  if(h.length()<3||h.length()>253)return false;
  if(h.contains("://")||h.contains(" ")||h.contains("/")||h.contains(":")||h.contains("?")||h.contains("#"))return false;
  if(!h.contains(".")||h.startsWith(".")||h.endsWith(".")||h.contains(".."))return false;
  for(int i=0;i<h.length();i++){
   char c=h.charAt(i);
   boolean ok=(c>='a'&&c<='z')||(c>='A'&&c<='Z')||(c>='0'&&c<='9')||c=='-'||c=='.';
   if(!ok)return false;
  }
  String[] labels=h.split("\\.");
  boolean allNum=true;
  for(String l:labels){
   if(l.isEmpty()||l.length()>63||l.startsWith("-")||l.endsWith("-"))return false;
   if(!digitsOnly(l))allNum=false;
  }
  return !allNum&&!digitsOnly(labels[labels.length-1]);
 }
 private static boolean digitsOnly(String s){
  if(s.isEmpty())return false;
  for(int i=0;i<s.length();i++)if(s.charAt(i)<'0'||s.charAt(i)>'9')return false;
  return true;
 }
}
