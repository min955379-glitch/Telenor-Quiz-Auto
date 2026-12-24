package com.ibrahim.telenorquizauto;
import java.util.*;
import java.util.regex.*;
public final class QuizLogic {
 private static final Pattern PROGRESS_PATTERN=Pattern.compile("(?i)(?:question|q)[\\s|:.-]{0,12}(\\d{1,2})\\s*(?:/|of)\\s*(\\d{1,2})");
 private static final Pattern PROGRESS_BARE_PATTERN=Pattern.compile("(?:^|\\s)(\\d{1,2})\\s*/\\s*(\\d{1,2})(?:\\s|$)");
 private static final Pattern DAY_PATTERN=Pattern.compile("\\bday\\s+(\\d{1,2})\\b");
 private static final Pattern TIMER_PATTERN=Pattern.compile("\\d+\\s*(hrs|hr|hours|hour|h)\\b|\\d+\\s*min\\b|\\d{1,2}:\\d{2}(:\\d{2})?");
 public static String norm(String s){ if(s==null)return ""; return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9 ]"," ").replaceAll("\\s+"," ").trim(); }
 // Node text() joins getText + contentDescription; when both carry the
 // same label it arrives doubled ("Free MBs Free MBs", "CLAIM CLAIM").
 // Collapse an exactly doubled/tripled label so exact-match checks work.
 // Fixes H12: handles 2x and 3x repetition.
 public static String cleanLabel(String s){String a=norm(s);String[] w=a.split(" ");
  if(w.length>=2&&w.length%2==0){int h=w.length/2;boolean same=true;
   for(int i=0;i<h;i++)if(!w[i].equals(w[i+h]))same=false;
   if(same)return String.join(" ",java.util.Arrays.copyOf(w,h));}
  if(w.length>=3&&w.length%3==0){int h=w.length/3;boolean same=true;
   for(int i=0;i<h;i++)if(!w[i].equals(w[i+h])||!w[i].equals(w[i+2*h]))same=false;
   if(same)return String.join(" ",java.util.Arrays.copyOf(w,h));}
  return a;}
 public static boolean labelEquals(String s,String target){return cleanLabel(s).equals(norm(target));}
 // Safe option matching: exact match (after collapsing doubled labels),
 // or whole-word match inside a short option label (e.g. "A. Guitar").
 // Never reverse-matches (b.contains(a)) so short nodes like "a" or "Water"
 // cannot match "Solar panel" or "Waterwheel", and never matches long
 // question sentences containing "?".
 // Fixes H6: allows short answers (>=2 chars) like "Yes" in "A. Yes",
 // and allows longer option labels (up to +30 chars, was +14).
 public static boolean textMatch(String node,String target){
  if(node==null||target==null)return false;
  if(node.contains("?"))return false;
  String a=cleanLabel(node),b=cleanLabel(target);
  if(a.isEmpty()||b.isEmpty())return false;
  if(a.equals(b))return true;
  if(b.length()<2)return false;
  if(a.length()>b.length()+30)return false;
  return (" "+a+" ").contains(" "+b+" ");
 }
 public static double similarity(String a,String b){ Set<String>x=new HashSet<>(Arrays.asList(norm(a).split(" "))),y=new HashSet<>(Arrays.asList(norm(b).split(" "))); x.remove("");y.remove(""); if(x.isEmpty()||y.isEmpty())return 0; int n=0; for(String w:x)if(y.contains(w))n++; return (double)n/Math.max(x.size(),y.size()); }
 // Fixes H3: broader login/OTP detection (whole-word where needed).
 public static boolean isBlocked(String s){ String a=" "+norm(s)+" "; String[] b={" enter otp "," otp code "," captcha "," verify you are human "," enter password "," pin code "," login to continue "," sign in "," log in "," enter cnic "," biometric "," face id "," verification code "," send otp "," resend otp "," session expired "," account locked "," please login "," enter mobile number "," enter number "," two factor "," enter code "," otp "," login "}; for(String w:b)if(a.contains(w))return true; return false; }
 // "CLAIM NOW" is also an ad pattern. Blocked everywhere except a
 // confirmed Free MBs reward screen or quiz result after our own answers
 // (context check below); tap() enforces the same rule.
 public static boolean isAdClaimNow(String s){ return norm(s).contains("claim now"); }
 public static boolean claimNowAllowed(String label,String screen,boolean quizAnsweredAll){
  if(!labelEquals(label,"claim now"))return false;
  if(isFreeMbsScreen(screen)&&!isFreeMbsProof(screen))return true;
  return quizAnsweredAll&&(norm(screen).contains("claim now"));
 }
 // Fixes H5/C10: whole-word phrase matching (no substring false positives
 // like "recharge" in "rechargeable"), plus broader money-action list.
 // Quiz answer tapping no longer uses this to block exact options (see
 // QuizAccessibilityService.quizStage), so a legit answer containing
 // e.g. "rechargeable" is not blocked.
 public static boolean isForbidden(String s){ String a=" "+norm(s)+" "; if(isAdClaimNow(s))return true; String[] b={" buy now "," buy package "," easyload "," easy load "," recharge "," explore packages "," subscribe "," make your own package "," get loan "," buy "," purchase "," pay now "," checkout "," get package "," activate package "," renew package "," upgrade "," borrow "," advance loan "," get loan "," loan "," payment "," pay "," order now "}; for(String w:b)if(a.contains(w))return true; return false; }
 public static boolean isAlreadyPlayed(String s){ String a=norm(s); return a.contains("already played today")||a.contains("come again tomorrow to win"); }
 public static boolean isFreeMbsClaimable(String s){ String a=norm(s); return a.contains("tap below to claim"); }
 public static boolean isFreeMbsDone(String s){ String a=norm(s);
  if(isFreeMbsClaimable(s))return false; // banner says claimable: NOT proof
  boolean timer=a.matches(".*\\d+\\s*hrs.*")||a.matches(".*\\d+\\s*hr\\b.*")||a.matches(".*\\b\\d{1,2} \\d{2}( \\d{2})?\\b.*")||a.matches(".*\\d+\\s*min.*"); // norm() strips ':' so HH:MM:SS arrives as "HH MM SS"
  return (a.contains("tomorrow s reward will be ready")&&timer)||a.contains("already availed")||a.contains("already collected")||a.contains("already claimed")||((a.contains("next reward")||a.contains("reward is ready"))&&timer); }
 // Claimed is marked ONLY on a proof screen, never because a button was tapped.
 // Fixes H2: broader proof phrases.
 // Real Free MBs "Congratulations" reward popup seen on phone:
 // "Congratulations / Come back tomorrow to earn Bigger Rewards / Today's Reward / N MBs / OK".
 // Works for ANY day/position/MBs amount (25/50/80/100/125/150/250/etc.) and
 // fires even though the dimmed Free MBs screen behind it still says "Tap Below to Claim!".
 public static boolean isFreeMbsCongratsPopup(String s){
  String a=norm(s);
  if(!a.contains("congratulations"))return false;
  return a.contains("come back tomorrow to earn")||a.contains("bigger rewards")
   ||a.contains("today s reward")||a.contains("todays reward");
 }
 public static boolean isOkButton(String s){
  String a=cleanLabel(s);
  return a.equals("ok")||a.equals("okay")||a.equals("got it")||a.equals("done");
 }
 public static boolean isFreeMbsProof(String s){
  if(isFreeMbsCongratsPopup(s))return true;
  if(isFreeMbsClaimable(s))return false;
  String a=norm(s);
  return isFreeMbsDone(s)||a.contains("reward added")||a.contains("mbs added")||a.contains("successfully availed")||a.contains("successfully collected")||a.contains("free mbs claimed")||a.contains("mbs credited")||a.contains("reward credited")||a.contains("credited successfully")||a.contains("claimed successfully");
 }
 public static boolean isQuizResult(String s){ String a=norm(s);
  return (a.contains("you won")||a.contains("you win"))&&a.contains("claim now"); }
 public static boolean isRewardReceived(String s){ String a=norm(s);
  return a.contains("received the reward")||a.contains("reward received"); }
 // Fixes C11: caller must also guard with !isFreeMbsScreen (see service).
 public static boolean isQuizProof(String s){ String a=norm(s); if(isAlreadyPlayed(s))return true;
  if(isRewardReceived(s))return true;
  if(isQuizResult(s))return false; // must tap Claim Now first
  return a.contains("reward added")||a.contains("mbs added")||a.contains("prize added")||a.contains("mbs credited")||a.contains("reward credited")||a.contains("prize credited"); }
 // Fixes H1: broader Free MBs screen detection.
 public static boolean isFreeMbsScreen(String s){ if(isFreeMbsCongratsPopup(s))return true; String a=norm(s); return (a.contains("free mbs")||a.contains("free mb")||a.contains("daily free")||a.contains("free data")||a.contains("free internet"))&&(a.matches(".*\\bday [0-9].*")||a.contains("availed")||a.contains("reward will be")||a.contains("internet mbs")||a.contains("tap below to claim")||a.contains("tomorrow s reward")); }
 // Real Play & Win quiz / entry / result screen (not Home).
 // Fixes H1: also accept "daily quiz"/"quiz" context.
 public static boolean isQuizScreen(String s){
  if(s==null||isHomeScreen(s))return false;
  if(isAlreadyPlayed(s)||isQuizResult(s)||isRewardReceived(s))return true;
  String a=norm(s);
  boolean hasPlay=a.contains("play win")||a.contains("play and win")||a.contains("daily quiz")||a.contains("test your skills");
  if(!hasPlay)return false;
  return a.contains("test your skills")||parseQuestionProgress(s)>0||s.contains("?");
 }
 public static boolean isClaimButton(String s){ String a=cleanLabel(s); if(isForbidden(s))return false; return a.equals("claim")||a.equals("collect")||a.equals("avail")||a.equals("claim reward")||a.equals("collect reward")||a.equals("get reward")||a.equals("collect now"); }
 // Free MBs day rows from screenshots: "DAY n" + "NN MBs" (+ "Availed").
 // Today's candidate is the lowest day not availed; the page title
 // "Free MBs" is never a candidate. Returns day number or -1.
 // Fixes H9: also parses "day N availed" in a single node / joined text.
 public static int todayFreeDay(List<String> texts){
  Set<Integer> days=new TreeSet<>(),availed=new HashSet<>();int last=-1;
  for(String t:texts){String a=norm(t);Matcher m=DAY_PATTERN.matcher(a);
   boolean found=false;
   while(m.find()){int d=Integer.parseInt(m.group(1));days.add(d);last=d;found=true;
    if(a.contains("availed")||a.contains("collected")||a.contains("claimed"))availed.add(d);}
   if(!found&&last>0&&(a.contains("availed")||a.contains("collected")||a.contains("claimed")))availed.add(last);}
  // Fallback: joined screen may carry "day N availed" together.
  if(days.isEmpty())return -1;
  for(int d:days)if(!availed.contains(d))return d;return -1; }
 // v2.12: hidden CLAIM buttons on availed days: pick vertically closest to today's DAY row.
 public static int closestClaimIndex(int[] claimCenterYs,int dayCenterY){
  if(claimCenterYs==null||claimCenterYs.length==0)return -1;
  if(dayCenterY<=0)return 0;
  int best=0,bestDist=Math.abs(claimCenterYs[0]-dayCenterY);
  for(int i=1;i<claimCenterYs.length;i++){int d=Math.abs(claimCenterYs[i]-dayCenterY);if(d<bestDist){bestDist=d;best=i;}}
  return best; }
 public static boolean isTitleOnly(String s){String a=cleanLabel(s);return a.equals("free mbs")||a.equals("play win")||a.equals("play and win")||a.equals("home");}
 // Header guard: top app-bar titles ("Play & Win", "Free MBs") sit in the
 // top ~20% of the screen and must never be tapped as Home content tiles.
 // Fixes H10: 16% -> 20% for large-font / dense app bars.
 public static boolean isHeaderPosition(int top,int bottom,int screenHeight){
  if(screenHeight<=0||bottom<=top)return false;
  return bottom<(int)(screenHeight*0.20);
 }
 // Splash + partial-load screens seen on real phone 2026-12-24 video:
 // "Ufone Telenor / Ab Aik Network" splash, then "Loading..." over a
 // half-drawn Home. Neither is Home yet and neither may finish the run.
 // Guard against false positives if a loaded Home/Free MBs/Quiz screen
 // ever mentions the brand name "Ufone Telenor".
 public static boolean isLoading(String s){String a=norm(s);
  if(a.isEmpty())return true;
  if(a.contains("please wait"))return true;
  if((" "+a+" ").contains(" loading "))return true;
  if((a.contains("ufone telenor")||a.contains("ab aik network"))
     &&!isHomeScreen(s)&&!isFreeMbsScreen(s)&&!isQuizScreen(s))return true;
  return false;}
 // Home-recovery decision. WAIT=0 splash/loading/transition, keep waiting;
 // GO=1 Home reached; TAP_HOME=2 bottom nav present, tap Home tab;
 // FINISH=3 only after a long grace with no Home; BACK=4 non-Home screen
 // without bottom nav (e.g. Settings/Quiz), back out to Home.
 public static final int HOME_WAIT=0,HOME_GO=1,HOME_TAP=2,HOME_FINISH=3,HOME_BACK=4;
 public static final int HOME_MAX_BACKS=8;
 public static final long HOME_GRACE_MS=35000;
 public static int homeAction(String s,long elapsedMs,int homeTaps){
  return homeAction(s,elapsedMs,homeTaps,-1);
 }
 public static int homeAction(String s,long elapsedMs,int homeTaps,int homeBacks){
  if(isHomeScreen(s))return HOME_GO;
  if(isLoading(s))return elapsedMs>=HOME_GRACE_MS?HOME_FINISH:HOME_WAIT;
  if(elapsedMs>=HOME_GRACE_MS)return HOME_FINISH;
  if(hasBottomNav(s)&&homeTaps<2&&elapsedMs>=2500)return HOME_TAP;
  if(homeBacks>=0&&homeBacks<HOME_MAX_BACKS&&elapsedMs>=1200)return HOME_BACK;
  return HOME_WAIT;}
 // Popup detection: whole-word dismiss phrases. Fixes H4: now also
 // detected on Home/Quiz (ad popups there must be dismissed), but still
 // whole-word so "skipping"/"skipper" in a quiz question never match.
 public static boolean isPopup(String s){
  if(isHomeScreen(s)||isQuizScreen(s))return false;
  String a=" "+norm(s)+" ";
  return a.contains(" not now ")||a.contains(" maybe later ")||a.contains(" skip ")||a.contains(" later ")||a.contains(" dismiss ")||a.contains(" no thanks ")||a.contains(" not interested ")||a.contains(" remind me later ");
 }
 // Fixes M47: threshold 8 -> 6 (catch short Urdu labels).
 public static boolean looksUrdu(String s){if(s==null)return false;int n=0;for(char c:s.toCharArray())if(c>=0x0600&&c<=0x06FF)n++;return n>=6;}
 public static String classify(String s){
  if(isLoading(s))return "Loading";if(isBlocked(s))return "Login";
  if(isFreeMbsScreen(s))return "Free MBs";
  if(isQuizScreen(s))return "Play & Win";
  if(isHomeScreen(s))return "Home";if(isPopup(s))return "Popup";return "Unknown"; }
 // Fixes H14: broader redaction (dashed/spaced phones, integer Rs,
 // colon balance, PKR, CNIC).
 public static String redact(String s){if(s==null)return "";
  return s.replaceAll("\\b0\\d{10}\\b","[phone]").replaceAll("\\+92[\\s-]?\\d{3}[\\s-]?\\d{7}","[phone]")
          .replaceAll("\\b03\\d{2}[\\s-]?\\d{7}\\b","[phone]")
          .replaceAll("\\b\\d{5}-\\d{7}-\\d\\b","[cnic]")
          .replaceAll("(?i)balance\\s*:?\\s*(rs\\.?|pkr)?\\s*[0-9.,]+","Balance Rs [hidden]")
          .replaceAll("(?i)(rs\\.?|pkr)\\s*[0-9]+(\\.[0-9]{2})?","Rs [hidden]"); }
 // Fixes H1: broader Home detection (accept "rewards"/"hello"/"my telenor"
 // variants; hasBottomNav accepts 2-of-5 nav labels).
 public static boolean isHomeScreen(String s){ String a=norm(s);
  if(isFreeMbsScreen(s)||a.contains("already played today"))return false;
  if(hasBottomNav(s)&&(a.contains("remaining usage")||a.contains("rewards zone")||a.contains("rewards")
     ||a.contains("digital services")||a.contains("balance")||a.contains("hello")||a.contains("my telenor")))return true;
  if(a.contains("rewards zone")&&(a.contains("free mbs")||a.contains("play win")))return true;
  if(a.contains("remaining usage")&&(a.contains("buy package")||a.contains("recharge")))return true;
  if(a.contains("rewards zone")&&a.contains("remaining usage"))return true;
  return false; }
 public static boolean hasBottomNav(String s){ String a=" "+norm(s)+" "; int n=0; if(a.contains(" packages "))n++; if(a.contains(" self service "))n++; if(a.contains(" infotainment "))n++; if(a.contains(" home "))n++; if(a.contains(" services "))n++; return n>=2; }
 public static boolean needsHomeRecovery(String s){ return !isHomeScreen(s); }
 public static boolean isNav(String s){ String a=norm(s); return a.equals("play win")||a.equals("play and win")||a.contains("test your skills")||a.equals("free mbs")||a.equals("free mb")||a.contains("daily quiz")||a.equals("quiz"); }
 public static boolean isNext(String s){ String a=cleanLabel(s); if(isForbidden(s))return false; return a.equals("next")||a.equals("submit")||a.equals("claim")||a.equals("claim reward")||a.equals("done")||a.equals("continue")||a.equals("play")||a.equals("start quiz"); }
 public static boolean isBackArrow(String s){ String a=cleanLabel(s); if(s!=null&&(s.contains("←")||s.contains("‹")||s.trim().equals("<")))return true; return a.equals("back")||a.equals("go back")||a.equals("navigate up")||a.equals("previous")||a.equals("back button"); }
 public static boolean screenChanged(String before,String after){ return !norm(before).equals(norm(after)); }
 // Fixes H27: significant change ignores countdown timers (hrs/min/sec,
 // HH:MM:SS) so a ticking timer does not fake-verify a Back.
 public static boolean screenChangedSignificant(String before,String after){
  String b=TIMER_PATTERN.matcher(norm(before)).replaceAll(" timer ");
  String a=TIMER_PATTERN.matcher(norm(after)).replaceAll(" timer ");
  return !b.equals(a); }
 // A content tile is safe to tap only when fully on screen and not hidden
 // behind the bottom navigation bar. bottomBarTop<=0 means "unknown": use
 // the bottom 12% of the screen as the reserved bar area.
 public static boolean tileSafe(int top,int bottom,int screenHeight,int bottomBarTop){
  if(screenHeight<=0||bottom<=top||top<0||bottom>screenHeight)return false;
  int limit=bottomBarTop>0?bottomBarTop:(int)(screenHeight*0.88);
  return bottom<=limit; }
 public static boolean validAnswerCount(int n){ return n>=1&&n<=Config.MAX_ANSWERS; }
 public static List<String> parseManual(String raw){ List<String>o=new ArrayList<>(); if(raw==null)return o; for(String l:raw.split("\\n")){ String s=l.trim().replaceFirst("(?i)^Q\\d+\\s*[:.-]?\\s*(Answer\\s*:\\s*)?","").trim(); if(!s.isEmpty())o.add(s);} return o; }
 // Pick the most likely question text from visible node texts.
 // Fixes H8: accepts >=20-char candidates (was 30) so shorter questions work.
 public static String extractQuestionCandidate(List<String> texts){
  String best="",bestQ="";
  for(String t:texts){ if(t==null)continue; String s=t.trim(); if(s.length()<12)continue;
   if(isBlocked(s))continue; String a=norm(s);
   if(a.split(" ").length<4)continue;
   if(s.contains("?")&&s.length()>bestQ.length())bestQ=s;
   if(s.length()>best.length())best=s; }
  if(!bestQ.isEmpty())return bestQ;
  return best.length()>=20?best:""; }
 // Match the on-screen question to today's answers by question_text.
 // Returns: index >=0 confident match; -1 unsure (caller must stop, not
 // guess); -2 no question_text supplied at all (order fallback allowed
 // ONLY for manual answers; remote empty question_text must stop).
 // Fixes H7: thresholds 0.45->0.40, margin 0.10->0.08.
 public static int matchQuestion(String onScreen,List<String> questionTexts,Set<Integer> used){
  boolean any=false; for(String q:questionTexts)if(q!=null&&!norm(q).isEmpty())any=true;
  if(!any)return -2;
  if(onScreen==null||norm(onScreen).isEmpty())return -1;
  int best=-1; double bestScore=0,second=0;
  for(int i=0;i<questionTexts.size();i++){ if(used!=null&&used.contains(i))continue;
   double sc=similarity(onScreen,questionTexts.get(i));
   if(sc>bestScore){second=bestScore;bestScore=sc;best=i;} else if(sc>second)second=sc; }
  if(best<0||bestScore<0.40)return -1;
  if(bestScore-second<0.08)return -1;
  return best; }
 // Supports both "Question 3 of 10" / "Q10/10" and split-node format
 // seen in Ufone Telenor ("Question | 1/5"), plus bare "1/5" when the
 // screen is clearly a quiz screen (fixes H13).
 public static int parseQuestionProgress(String s){
  if(s==null)return 0;
  Matcher m=PROGRESS_PATTERN.matcher(s);
  if(m.find()){int n=Integer.parseInt(m.group(1)),tot=Integer.parseInt(m.group(2));
   if(n>=1&&n<=Config.MAX_ANSWERS&&tot>=n&&tot<=Config.MAX_ANSWERS)return n;}
  // Bare "N/M" fallback only in quiz context (avoids promo false positives).
  String a=norm(s);
  if(a.contains("play win")||a.contains("play and win")||a.contains("test your skills")||a.contains("question")||a.contains("quiz")){
   Matcher b=PROGRESS_BARE_PATTERN.matcher(s);
   if(b.find()){int n=Integer.parseInt(b.group(1)),tot=Integer.parseInt(b.group(2));
    if(n>=1&&n<=Config.MAX_ANSWERS&&tot>=n&&tot<=Config.MAX_ANSWERS)return n;}}
  return 0; }
 // Parse Settings.Secure ENABLED_ACCESSIBILITY_SERVICES (colon separated
 // flattened components) and check our service is really listed.
 public static boolean accessibilityListed(String setting,String pkg,String className){
  if(setting==null||setting.trim().isEmpty())return false;
  for(String part:setting.split(":")){ String p=part.trim(); if(p.isEmpty())continue;
   int slash=p.indexOf('/'); if(slash<0)continue;
   String pp=p.substring(0,slash),cc=p.substring(slash+1);
   if(!pp.equals(pkg))continue;
   if(cc.equals(className)||cc.equals("."+className.substring(className.lastIndexOf('.')+1))
      ||cc.equals(className.substring(className.lastIndexOf('.')+1)))return true; }
  return false; }
 // One-button UI state, shared by app and widget.
 public static String claimLabel(boolean running,boolean claimed){
  if(claimed)return "Claimed ✓";
  return running?"Claiming…":"Claim MBs"; }
 // App main button label aware of single-part mode: when Free MBs or
 // Play & Win is running, show "Cancel" so it is clear how to stop
 // without implying Claim MBs is also running.
 public static String claimLabel(boolean running,boolean claimed,int runningMode){
  if(claimed)return "Claimed ✓";
  if(!running)return "Claim MBs";
  return normalizeMode(runningMode)==MODE_ALL?"Claiming…":"Cancel"; }
 public static boolean claimEnabled(boolean claimed){ return !claimed; }
 // Re-check is ALWAYS visible on the main screen, even when Claimed ✓
 // is showing, so a false claimed can be cleared and re-proved.
 public static boolean recheckVisible(boolean running,boolean claimed){ return true; }
 public static boolean recheckEnabled(boolean running){ return !running; }
 public static String recheckLabel(boolean running){ return running?"Re-checking…":"Re-check"; }
 // Only show "Re-checking…" when the active run was actually started via Re-check.
 public static String recheckLabel(boolean running,boolean isRecheck){
  return (running&&isRecheck)?"Re-checking…":"Re-check"; }
 public static boolean updateAvailable(int remote,int current){ return remote>current; }
 // v2.8 run modes. ALL = main Claim MBs / Re-check / widget (unchanged:
 // Free MBs then Play & Win quiz). FREE / QUIZ = app-only single-part
 // buttons: run only that part, update only that part's proof, then
 // mobile home + stop. Single-part runs never enter the other part.
 public static final int MODE_ALL=0,MODE_FREE=1,MODE_QUIZ=2;
 public static int normalizeMode(int mode){ return (mode==MODE_FREE||mode==MODE_QUIZ)?mode:MODE_ALL; }
 public static String modeName(int mode){
  return mode==MODE_FREE?"Free MBs only":mode==MODE_QUIZ?"Play & Win only":"Free MBs + Quiz"; }
 public static boolean runsFree(int mode){ return normalizeMode(mode)!=MODE_QUIZ; }
 public static boolean runsQuiz(int mode){ return normalizeMode(mode)!=MODE_FREE; }
 // Start is blocked only by the proof this mode needs: ALL needs both
 // parts unclaimed to be worth running (existing doneToday rule), a
 // single-part button is blocked only by its own part's proof.
 public static boolean startBlocked(int mode,boolean freeClaimed,boolean quizClaimed){
  if(mode==MODE_FREE)return freeClaimed;
  if(mode==MODE_QUIZ)return quizClaimed;
  return freeClaimed&&quizClaimed; }
 // First stage of a run. ALL keeps the existing rule exactly (Free proof
 // already saved, Quiz missing: straight to Play & Win stage 2; else
 // home recovery -1). Single-part runs always start at home recovery so
 // the one part is reached from Home / its own screen, never skipped.
 public static int initialStage(int mode,boolean freeClaimed,boolean quizClaimed){
  if(mode==MODE_ALL)return (freeClaimed&&!quizClaimed)?2:-1;
  return -1; }
 // Stage after My Telenor Home is reached: FREE -> go Free MBs (0),
 // QUIZ -> go Play & Win (2), ALL -> existing rule (Free proof saved
 // means go straight to Play & Win, else Free MBs first).
 public static int homeGoStage(int mode,boolean freeClaimed){
  if(mode==MODE_QUIZ)return 2;
  if(mode==MODE_FREE)return 0;
  return freeClaimed?2:0; }
 // A single-part run succeeds on its own part's proof alone; the other
 // part not being claimed is not a failure (it was not run).
 public static boolean singleSuccess(int mode,boolean freeClaimed,boolean quizClaimed){
  return (mode==MODE_FREE&&freeClaimed)||(mode==MODE_QUIZ&&quizClaimed); }
 // App-only single-part button state: proof shows a tick and disables,
 // running this mode shows an ellipsis, any run disables both buttons.
 // Fixes M13: buttons stay enabled when claimed so a single-part
 // re-check (clear own proof + rerun) is possible; label still shows ✓.
 public static String singleLabel(int mode,boolean running,int runningMode,boolean partClaimed){
  String base=mode==MODE_QUIZ?"Play & Win":"Free MBs";
  if(partClaimed)return base+" ✓";
  if(running&&normalizeMode(runningMode)==mode)return base+"…";
  return base; }
 public static boolean singleEnabled(boolean running,boolean partClaimed){
  return !running; }
 // One short failure line for the main screen / widget.
 public static String shortFailure(String s){
  if(s==null||s.trim().isEmpty())return "Something went wrong. Tap to retry.";
  String v=s.replaceAll("\\s+"," ").trim();
  v=v.replaceFirst("(?i)^Stopped:\\s*","");
  v=v.replaceAll("(?i)\\s*Send debug report\\.?","");
  v=v.replaceAll("(?i)\\s*Check My Telenor yourself\\.?","");
  if(v.length()>92)v=v.substring(0,89).trim()+"…";
  return v; }
}
