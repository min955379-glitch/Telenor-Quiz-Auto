package com.ibrahim.telenorquizauto;
import java.util.*;
public class QuizLogicTest{static int n=0;static void t(boolean b,String s){n++;if(!b)throw new AssertionError(s);}
public static void main(String[]a){
 // version single source
 t(Config.VERSION_CODE==24,"versionCode 24");t("2.18".equals(Config.VERSION_NAME),"versionName 2.18");t(Config.UPDATE_API_URL.contains("api.github.com"),"update api url");t(Config.UPDATE_URL.endsWith("/main/version.json"),"update raw url");
 t(QuizLogic.updateAvailable(15,14),"update newer");t(!QuizLogic.updateAvailable(15,15),"update same no");t(!QuizLogic.updateAvailable(14,15),"update older no");
 t(Config.MAX_ANSWERS==10,"max 10 answers");
 t(QuizLogic.validAnswerCount(10),"10 ok");t(QuizLogic.validAnswerCount(5),"5 ok");
 t(!QuizLogic.validAnswerCount(11),"11 refused");t(!QuizLogic.validAnswerCount(0),"0 refused");
 // matching / blocked / forbidden
 t(QuizLogic.textMatch("Guitar","guitar"),"exact");t(QuizLogic.textMatch("A. Guitar","Guitar"),"contains");t(!QuizLogic.textMatch("Drum","Guitar"),"diff");
 // v2.9 Bug4: short/reverse substring and question-sentence must NOT match
 t(QuizLogic.textMatch("Solar panel","Solar panel"),"exact solar panel");
 t(QuizLogic.textMatch("Solar panel Solar panel","Solar panel"),"doubled solar panel");
 t(!QuizLogic.textMatch("a","Solar panel"),"single char must not match");
 t(!QuizLogic.textMatch("p","Pulley"),"single char p must not match");
 t(!QuizLogic.textMatch("Water","Waterwheel"),"short word must not match longer answer");
 t(!QuizLogic.textMatch("Water tank","Waterwheel"),"water tank must not match waterwheel");
 t(!QuizLogic.textMatch("Which rooftop device uses a Solar panel?","Solar panel"),"question sentence must not match option");
 t(!QuizLogic.textMatch("Limited time promo Solar panel discount offer","Solar panel"),"long promo text must not match option");
 t(QuizLogic.isBlocked("Enter OTP"),"otp");t(!QuizLogic.isBlocked("Buy Package Recharge Free MBs Play & Win"),"home not blocked");
 t(QuizLogic.isForbidden("Buy Now"),"buy forbidden");t(QuizLogic.isForbidden("EasyLoad"),"easyload");t(QuizLogic.isForbidden("Explore Packages"),"explore");t(!QuizLogic.isForbidden("Claim"),"claim ok");
 // ad CLAIM NOW: never a claim button, never Next, always forbidden
 t(QuizLogic.isAdClaimNow("CLAIM NOW"),"ad claim now detected");
 t(!QuizLogic.isClaimButton("CLAIM NOW"),"claim now not claim button");
 t(!QuizLogic.isClaimButton("Claim Now"),"claim now mixed case");
 t(QuizLogic.isForbidden("CLAIM NOW"),"claim now forbidden by default");
 // Bug3: Claim Now only on confirmed Free MBs / after own quiz answers
 t(QuizLogic.claimNowAllowed("Claim Now","Free MBs DAY 6 150 MBs Internet MBs",false),"claim now free screen");
 t(!QuizLogic.claimNowAllowed("Claim Now","Home Rewards Zone CLAIM NOW",false),"claim now home ad blocked");
 t(!QuizLogic.claimNowAllowed("Claim Now","Play & Win Test Your Skills CLAIM NOW",false),"claim now before quiz blocked");
 t(QuizLogic.claimNowAllowed("Claim Now","You Win Claim Now",true),"claim now after answers");
 t(!QuizLogic.claimNowAllowed("Buy Now","Free MBs DAY 6",false),"buy never allowed");
 t(!QuizLogic.isNext("CLAIM NOW"),"claim now not next");
 t(QuizLogic.isClaimButton("Collect"),"collect");t(QuizLogic.isClaimButton("Claim"),"claim");
 t(!QuizLogic.isClaimButton("Buy Now"),"no buy claim");
 // proof screens only
 t(QuizLogic.isAlreadyPlayed("You have already played today Come again tomorrow to win rewards"),"already");
 t(QuizLogic.isFreeMbsDone("Tomorrow's Reward will be Ready 08hrs 47min 11Sec DAY 6 150 MBs"),"freembs done timer");t(!QuizLogic.isFreeMbsProof("Free MBs Tomorrow's Reward will be Ready Tap Below to Claim DAY 6 150 MBs CLAIM"),"tap below claimable not proof");t(QuizLogic.isFreeMbsClaimable("Tap Below to Claim"),"claimable banner");
 t(QuizLogic.isFreeMbsProof("Already availed"),"freembs proof availed");
 t(QuizLogic.isFreeMbsProof("25 MBs added to your account"),"freembs proof added");
 t(!QuizLogic.isFreeMbsProof("Free MBs DAY 1 25 MBs Claim"),"claim button screen is not proof");
 t(!QuizLogic.isQuizProof("Congratulations YOU WON 5/5 answers were correct Internet 100 MBs Claim Now"),"you won not proof before claim");t(QuizLogic.isQuizResult("Congratulations YOU WON Claim Now"),"quiz result");t(QuizLogic.isQuizProof("Congratulations You have received the reward Explore Packages"),"received proof");
 t(QuizLogic.isQuizProof("You have already played today"),"quiz proof already");
 t(!QuizLogic.isQuizProof("Play & Win CLAIM NOW"),"ad is not quiz proof");
 t(!QuizLogic.isQuizProof("You Win CLAIM NOW"),"you win ad alone not proof");
 t(!QuizLogic.isQuizProof("Question 3 of 10 Next Claim"),"quiz screen is not proof");
 t(QuizLogic.isFreeMbsScreen("Free MBs DAY 1 25 MBs Availed"),"freembs screen");
 t(QuizLogic.isNav("Play & Win"),"nav");t(QuizLogic.isNav("Free MBs"),"nav free");t(QuizLogic.isNext("Next"),"next");t(!QuizLogic.isNext("Buy Now"),"next not buy");
 t(QuizLogic.parseManual("Q1: Answer: Guitar\nQ2: Drum").size()==2,"manual");
 StringBuilder ten=new StringBuilder();for(int i=1;i<=10;i++)ten.append("Q").append(i).append(": Answer").append(i).append("\n");
 t(QuizLogic.parseManual(ten.toString()).size()==10,"manual 10");
 // home recovery
 t(QuizLogic.isHomeScreen("Hello MUHAMMAD Balance Rs 0 Remaining Usage Rewards Zone Free MBs Play & Win Home Packages Self Service Infotainment"),"home1");
 t(QuizLogic.isHomeScreen("Rewards Zone Free MBs Play & Win Recharge Bonus Digital Services Home Packages Self Service Infotainment"),"home2");
 t(!QuizLogic.isHomeScreen("Free MBs DAY 1 25 MBs Availed Tomorrow's Reward will be Ready"),"freembs not home");
 t(!QuizLogic.isHomeScreen("Play & Win You have already played today Explore Packages"),"playwin not home");
 t(!QuizLogic.isHomeScreen("Settings Notifications Language Privacy"),"settings not home");
 t(QuizLogic.needsHomeRecovery("Settings Notifications"),"needs recovery");
 t(QuizLogic.hasBottomNav("Home Packages Self Service Infotainment"),"bottom nav");
 // Bug1 fake Home top: Rewards Zone below fold, still Home
 t(QuizLogic.isHomeScreen("Hello Balance Rs 0 Remaining Usage Social Data Data Buy Package Recharge Home Packages Self Service Infotainment"),"home top no rewards visible");
 // Bug2 fake Free MBs: title never candidate, lowest non-availed day
 t(QuizLogic.todayFreeDay(Arrays.asList("Free MBs","DAY 1","25 MBs | Availed","DAY 2","50 MBs | Availed","DAY 3","80 MBs"))==3,"today day 3");
 t(QuizLogic.todayFreeDay(Arrays.asList("Free MBs","DAY 1","25 MBs | Availed"))==-1,"all availed no today");
 t(QuizLogic.isTitleOnly("Free MBs"),"title only free");
 t(QuizLogic.isTitleOnly("Play & Win"),"title only play win");
 // v2.9 Bug1: header position guard & real Play & Win quiz screen detection from video
 String realQuizScreen="Play & Win | Question | 1/5 | Which rooftop device works best in sunlight and produces less power in shade? | Water tank | Satellite dish | Solar panel | Aerial | Next | Recommended for you | Weekly Power Max | Buy Now";
 t(QuizLogic.isHeaderPosition(80,180,2400),"top bar header detected");
 t(!QuizLogic.isHeaderPosition(900,1150,2400),"home tile not header");
 t(QuizLogic.isQuizScreen(realQuizScreen),"real video quiz screen detected");
 t(!QuizLogic.isQuizScreen("Rewards Zone Free MBs Play & Win Home Packages Self Service Infotainment"),"home not quiz screen");
 t("Play & Win".equals(QuizLogic.classify(realQuizScreen)),"classify real quiz screen");
 t(QuizLogic.parseQuestionProgress(realQuizScreen)==1,"progress Question | 1/5");
 t(QuizLogic.parseQuestionProgress("Question | 5/5")==5,"progress Question | 5/5");
 // engine classify / popup / loading / urdu / redact
 t("Home".equals(QuizLogic.classify("Remaining Usage Home Packages Self Service Infotainment")),"classify home");
 t("Free MBs".equals(QuizLogic.classify("Free MBs DAY 1 Availed")),"classify free");
 t(QuizLogic.isLoading("Please wait"),"loading");
 t(!QuizLogic.isLoading("Ufone Telenor | Remaining Usage | Rewards Zone | Home | Packages | Self Service | Infotainment"),"loaded home with brand name not loading");
 t(QuizLogic.isPopup("Special offer Not now"),"popup");
 t(QuizLogic.isPopup("Promo banner Skip"),"popup whole word skip");
 t(!QuizLogic.isPopup("Play & Win | Question | 1/5 | Which rope game involves skipping? | Skipping | Running"),"skipping in quiz not popup");
 t(!QuizLogic.isPopup("Settings Skipper Profile"),"skipper substring not popup");
 t(QuizLogic.looksUrdu("یہ ایک اردو اسکرین ہے براہ کرم"),"urdu detect");
 t(!QuizLogic.redact("03485581969 Balance Rs 0.00").contains("0348"),"redact phone/balance");
 t(!QuizLogic.hasBottomNav("Settings Notifications"),"no bottom nav");
 // tile behind bottom bar
 t(QuizLogic.tileSafe(400,600,2000,1800),"tile above bar safe");
 t(!QuizLogic.tileSafe(1700,1900,2000,1800),"tile behind bar unsafe");
 t(!QuizLogic.tileSafe(1750,1850,2000,0),"tile in bottom 12% unsafe");
 t(QuizLogic.tileSafe(400,600,2000,0),"tile mid safe no bar info");
 t(!QuizLogic.tileSafe(-10,600,2000,1800),"tile off top unsafe");
 t(!QuizLogic.tileSafe(400,2100,2000,1800),"tile off bottom unsafe");
 // back verification helpers
 t(QuizLogic.screenChanged("Settings Notifications","Home Rewards Zone"),"screen changed");
 t(!QuizLogic.screenChanged("Settings","settings"),"screen same");
 t(QuizLogic.isBackArrow("Back"),"back arrow text");
 t(QuizLogic.isBackArrow("Navigate up"),"navigate up");
 t(QuizLogic.isBackArrow("←"),"back arrow glyph");
 t(QuizLogic.isBackArrow("<"),"back arrow chevron");
 t(!QuizLogic.isBackArrow("Next"),"next not back");
 // question matching by question_text similarity, unsure stops
 List<String> qs=Arrays.asList(
  "Which instrument has six strings and is played by strumming?",
  "Which instrument do you hit with sticks to make a beat?",
  "What is the capital city of Pakistan?");
 t(QuizLogic.matchQuestion("Which instrument has six strings and is played by strumming",qs,new HashSet<Integer>())==0,"match Q1");
 t(QuizLogic.matchQuestion("What is the capital city of Pakistan?",qs,new HashSet<Integer>())==2,"match Q3 out of order");
 t(QuizLogic.matchQuestion("Who wrote the national anthem of a far away country long ago?",qs,new HashSet<Integer>())==-1,"unsure unknown question");
 t(QuizLogic.matchQuestion("",qs,new HashSet<Integer>())==-1,"unsure no question");
 t(QuizLogic.matchQuestion("Which instrument has six strings and is played by strumming",qs,new HashSet<Integer>(Arrays.asList(0)))==-1,"used answer not reused, unsure");
 t(QuizLogic.matchQuestion("anything",Arrays.asList("","",""),new HashSet<Integer>())==-2,"no question_text order fallback");
 List<String> dup=Arrays.asList("What colour is the sky on a clear day?","What colour is the sky on a clear day?");
 t(QuizLogic.matchQuestion("What colour is the sky on a clear day?",dup,new HashSet<Integer>())==-1,"ambiguous duplicate unsure");
 // question candidate extraction + progress
 t("Which instrument has six strings?".equals(QuizLogic.extractQuestionCandidate(
   Arrays.asList("Free MBs","Guitar","Which instrument has six strings?","Next"))),"extract question");
 t(QuizLogic.extractQuestionCandidate(Arrays.asList("Home","Next","Claim")).isEmpty(),"no candidate");
 t(QuizLogic.parseQuestionProgress("Question 3 of 10")==3,"progress 3 of 10");
 t(QuizLogic.parseQuestionProgress("Q10/10")==10,"progress q10");
 t(QuizLogic.parseQuestionProgress("Balance Rs 100")==0,"no progress");
 // Accessibility really ON: Settings.Secure parsing
 String pkg="com.ibrahim.telenorquizauto",cls=pkg+".QuizAccessibilityService";
 t(QuizLogic.accessibilityListed(pkg+"/.QuizAccessibilityService",pkg,cls),"a11y listed short");
 t(QuizLogic.accessibilityListed("com.other/.Svc:"+pkg+"/"+cls,pkg,cls),"a11y listed full");
 t(!QuizLogic.accessibilityListed("com.other/.Svc",pkg,cls),"a11y not listed");
 t(!QuizLogic.accessibilityListed("",pkg,cls),"a11y empty setting");
 t(!QuizLogic.accessibilityListed(null,pkg,cls),"a11y null setting");
 t(!QuizLogic.accessibilityListed(pkg+"/.OtherService",pkg,cls),"a11y wrong service");
 // One-button claim UI state (app + widget share this)
 t("Claim MBs".equals(QuizLogic.claimLabel(false,false)),"label idle");
 t("Claiming\u2026".equals(QuizLogic.claimLabel(true,false)),"label running");
 t("Claimed \u2713".equals(QuizLogic.claimLabel(false,true)),"label claimed");
 t("Claimed \u2713".equals(QuizLogic.claimLabel(true,true)),"claimed wins over running");
 t("Cancel".equals(QuizLogic.claimLabel(true,false,QuizLogic.MODE_QUIZ)),"single quiz shows cancel on main button");
 t("Cancel".equals(QuizLogic.claimLabel(true,false,QuizLogic.MODE_FREE)),"single free shows cancel on main button");
 t("Claiming\u2026".equals(QuizLogic.claimLabel(true,false,QuizLogic.MODE_ALL)),"mode all shows claiming");
 t(QuizLogic.claimEnabled(false),"enabled before claim");
 t(!QuizLogic.claimEnabled(true),"disabled after proof claim");
 // Re-check always visible, even Claimed; only running disables it
 t(QuizLogic.recheckVisible(false,false),"recheck visible idle");
 t(QuizLogic.recheckVisible(false,true),"recheck visible when claimed");
 t(QuizLogic.recheckVisible(true,true),"recheck visible running claimed");
 t(QuizLogic.recheckEnabled(false),"recheck enabled not running");
 t(!QuizLogic.recheckEnabled(true),"recheck disabled while running");
 t("Re-check".equals(QuizLogic.recheckLabel(false)),"recheck label");
 t(QuizLogic.recheckLabel(true).startsWith("Re-checking"),"rechecking label");
 t("Re-check".equals(QuizLogic.recheckLabel(true,false)),"non-recheck run keeps Re-check label");
 t(QuizLogic.recheckLabel(true,true).startsWith("Re-checking"),"actual recheck run shows Re-checking");
 t("question did not match.".equals(QuizLogic.shortFailure("Stopped: question did not match. Send debug report.")),"short failure strips stop/debug");
 t(QuizLogic.shortFailure("").contains("retry"),"short failure empty retries");
 t(QuizLogic.shortFailure("x".repeat(200)).length()<=92,"short failure one line cap");
 // v2.7 real-phone video 2026-12-24: splash + Loading... must WAIT
 t(QuizLogic.isLoading("Ufone Telenor Ab Aik Network"),"splash is loading");
 t(QuizLogic.isLoading("Loading... Remaining Usage Data 0 GB Buy Package Recharge Home Packages Self Service Infotainment"),"partial home loading");
 t(QuizLogic.isLoading(""),"empty loading");
 t(!QuizLogic.isLoading("Remaining Usage Buy Package Recharge Rewards Zone Home Packages Self Service Infotainment"),"loaded home not loading");
 t(QuizLogic.homeAction("Ufone Telenor Ab Aik Network",500,0)==QuizLogic.HOME_WAIT,"splash waits, no instant finish");
 t(QuizLogic.homeAction("Loading... Remaining Usage",2000,0)==QuizLogic.HOME_WAIT,"loading waits");
 t(QuizLogic.homeAction("Some Unknown Transition",500,0)==QuizLogic.HOME_WAIT,"unknown early waits");
 t(QuizLogic.homeAction("Some Unknown Transition",20000,0)==QuizLogic.HOME_WAIT,"unknown within grace waits");
 t(QuizLogic.homeAction("Some Unknown Transition",36000,0)==QuizLogic.HOME_FINISH,"unknown after grace finishes");
 t(QuizLogic.homeAction("Ufone Telenor Ab Aik Network",36000,0)==QuizLogic.HOME_FINISH,"splash forever finishes after grace");
 t(QuizLogic.homeAction("Remaining Usage Buy Package Recharge Rewards Zone Home Packages Self Service Infotainment",3000,0)==QuizLogic.HOME_GO,"home go");
 t(QuizLogic.isHomeScreen("Remaining Usage Buy Package Recharge"),"home signs without nav labels");
 t(QuizLogic.homeAction("Packages Self Service Infotainment Settings",5000,0)==QuizLogic.HOME_TAP,"bottom nav tap home");
 t(QuizLogic.homeAction("Packages Self Service Infotainment Settings",5000,2)==QuizLogic.HOME_WAIT,"home taps capped, still wait");
 t(QuizLogic.homeAction("Packages Self Service Infotainment Settings",1000,0)==QuizLogic.HOME_WAIT,"no home tap during transition");
 // v2.9 Bug7: 4-arg homeAction backs out of Settings / unknown sub-screens without bottom nav
 t(QuizLogic.homeAction("Settings Notifications Language",3000,0,0)==QuizLogic.HOME_BACK,"sub-screen without nav backs out");
 t(QuizLogic.homeAction("Settings Notifications Language",1000,0,0)==QuizLogic.HOME_WAIT,"sub-screen waits before back");
 t(QuizLogic.homeAction("Settings Notifications Language",3000,0,7)==QuizLogic.HOME_BACK,"back up to 8th");
  t(QuizLogic.homeAction("Settings Notifications Language",5000,0,8)==QuizLogic.HOME_WAIT,"back capped at 8");
  t(QuizLogic.closestClaimIndex(new int[]{520,700,880,1060,1240,1450},1445)==5,"closest CLAIM picks DAY 6");
  t(QuizLogic.closestClaimIndex(new int[]{1450},0)==0,"single CLAIM fallback");
  t(QuizLogic.closestClaimIndex(new int[]{},1445)==-1,"empty CLAIM -1");
 // doubled text+contentDescription labels
 t(QuizLogic.labelEquals("Free MBs Free MBs","free mbs"),"doubled free tile");
 t(QuizLogic.labelEquals("Play & Win Play & Win","play win"),"doubled play tile");
 t(QuizLogic.isClaimButton("CLAIM CLAIM"),"doubled claim button");
 t(QuizLogic.isNext("Next Next"),"doubled next");
 t(QuizLogic.claimNowAllowed("Claim Now Claim Now","Free MBs DAY 6 150 MBs",false),"doubled claim now free");
 t(!QuizLogic.labelEquals("Free MBs Daily","free mbs"),"extra words not exact");
 t("claim".equals(QuizLogic.cleanLabel("Claim Claim")),"clean doubled");
 // v2.8 single-part modes: Free-only / Quiz-only, ALL unchanged
 t(QuizLogic.normalizeMode(0)==QuizLogic.MODE_ALL,"mode all");
 t(QuizLogic.normalizeMode(1)==QuizLogic.MODE_FREE,"mode free");
 t(QuizLogic.normalizeMode(2)==QuizLogic.MODE_QUIZ,"mode quiz");
 t(QuizLogic.normalizeMode(99)==QuizLogic.MODE_ALL,"bad mode falls back all");
 t(QuizLogic.runsFree(QuizLogic.MODE_FREE)&&!QuizLogic.runsQuiz(QuizLogic.MODE_FREE),"free only runs no quiz");
 t(QuizLogic.runsQuiz(QuizLogic.MODE_QUIZ)&&!QuizLogic.runsFree(QuizLogic.MODE_QUIZ),"quiz only runs no free");
 t(QuizLogic.runsFree(QuizLogic.MODE_ALL)&&QuizLogic.runsQuiz(QuizLogic.MODE_ALL),"all runs both");
 // start blocked only by own part proof; ALL blocked only when both done
 t(!QuizLogic.startBlocked(QuizLogic.MODE_FREE,false,false),"free start none claimed");
 t(QuizLogic.startBlocked(QuizLogic.MODE_FREE,true,false),"free start blocked own proof");
 t(!QuizLogic.startBlocked(QuizLogic.MODE_FREE,false,true),"free start quiz proof does not block");
 t(!QuizLogic.startBlocked(QuizLogic.MODE_QUIZ,false,false),"quiz start none claimed");
 t(QuizLogic.startBlocked(QuizLogic.MODE_QUIZ,false,true),"quiz start blocked own proof");
 t(!QuizLogic.startBlocked(QuizLogic.MODE_QUIZ,true,false),"quiz start free proof does not block");
 t(!QuizLogic.startBlocked(QuizLogic.MODE_ALL,true,false),"all start free only claimed");
 t(!QuizLogic.startBlocked(QuizLogic.MODE_ALL,false,true),"all start quiz only claimed");
 t(QuizLogic.startBlocked(QuizLogic.MODE_ALL,true,true),"all start both claimed blocked");
 // initial stage: ALL rule preserved exactly, single-part always home recovery
 t(QuizLogic.initialStage(QuizLogic.MODE_ALL,false,false)==-1,"all initial home recovery");
 t(QuizLogic.initialStage(QuizLogic.MODE_ALL,true,false)==2,"all initial free done goes quiz");
 t(QuizLogic.initialStage(QuizLogic.MODE_ALL,false,true)==-1,"all initial quiz done home recovery");
 t(QuizLogic.initialStage(QuizLogic.MODE_FREE,false,true)==-1,"free initial home recovery");
 t(QuizLogic.initialStage(QuizLogic.MODE_QUIZ,true,false)==-1,"quiz initial home recovery not free stage");
 // home reached routing: free->0 (never quiz), quiz->2 (never free), all old rule
 t(QuizLogic.homeGoStage(QuizLogic.MODE_FREE,false)==0,"free home goes free stage");
 t(QuizLogic.homeGoStage(QuizLogic.MODE_FREE,true)==0,"free home never quiz stage");
 t(QuizLogic.homeGoStage(QuizLogic.MODE_QUIZ,false)==2,"quiz home goes quiz stage");
 t(QuizLogic.homeGoStage(QuizLogic.MODE_QUIZ,true)==2,"quiz home never free stage");
 t(QuizLogic.homeGoStage(QuizLogic.MODE_ALL,false)==0,"all home free first");
 t(QuizLogic.homeGoStage(QuizLogic.MODE_ALL,true)==2,"all home free done goes quiz");
 // single success on own proof alone; other part missing is not failure
 t(QuizLogic.singleSuccess(QuizLogic.MODE_FREE,true,false),"free success own proof");
 t(!QuizLogic.singleSuccess(QuizLogic.MODE_FREE,false,true),"free no success quiz proof only");
 t(QuizLogic.singleSuccess(QuizLogic.MODE_QUIZ,false,true),"quiz success own proof");
 t(!QuizLogic.singleSuccess(QuizLogic.MODE_QUIZ,true,false),"quiz no success free proof only");
 t(!QuizLogic.singleSuccess(QuizLogic.MODE_ALL,true,true),"all is not single success");
 // single button labels/enabled
 t("Free MBs".equals(QuizLogic.singleLabel(QuizLogic.MODE_FREE,false,QuizLogic.MODE_ALL,false)),"free label idle");
 t("Play & Win".equals(QuizLogic.singleLabel(QuizLogic.MODE_QUIZ,false,QuizLogic.MODE_ALL,false)),"play label idle");
 t(QuizLogic.singleLabel(QuizLogic.MODE_FREE,false,QuizLogic.MODE_ALL,true).endsWith("\u2713"),"free label proof tick");
 t(QuizLogic.singleLabel(QuizLogic.MODE_QUIZ,false,QuizLogic.MODE_ALL,true).endsWith("\u2713"),"play label proof tick");
 t(QuizLogic.singleLabel(QuizLogic.MODE_FREE,true,QuizLogic.MODE_FREE,false).endsWith("\u2026"),"free label running own mode");
 t("Play & Win".equals(QuizLogic.singleLabel(QuizLogic.MODE_QUIZ,true,QuizLogic.MODE_FREE,false)),"play label plain while free runs");
 t(QuizLogic.singleEnabled(false,false),"single enabled idle unclaimed");
 t(!QuizLogic.singleEnabled(true,false),"single disabled while any run");
 t(QuizLogic.singleEnabled(false,true),"single enabled own proof for recheck");
 t(!QuizLogic.singleEnabled(true,true),"single disabled while any run even claimed");

 // v2.10 bug-fix coverage
 // H6: short answers and long options now match
 t(QuizLogic.textMatch("A. Yes","Yes"),"short yes in option");
 t(QuizLogic.textMatch("Solar panel with battery storage system","Solar panel"),"long option matches answer");
 // H5: whole-word forbidden (rechargeable is NOT forbidden)
 t(!QuizLogic.isForbidden("Rechargeable battery"),"rechargeable answer not forbidden");
 t(QuizLogic.isForbidden("Recharge now"),"recharge phrase forbidden");
 t(QuizLogic.isForbidden("Buy"),"bare buy forbidden");
 t(QuizLogic.isForbidden("Get loan"),"loan phrase forbidden");
 t(!QuizLogic.isForbidden("Claim MBs"),"claim mbs not forbidden");
 // H3: broader login detection
 t(QuizLogic.isBlocked("Sign in to continue"),"sign in blocked");
 t(QuizLogic.isBlocked("Enter CNIC"),"cnic blocked");
 t(QuizLogic.isBlocked("Session expired"),"session expired blocked");
 t(!QuizLogic.isBlocked("Free MBs DAY 6 Claim"),"free screen not blocked");
 // H2: broader proof
 t(QuizLogic.isFreeMbsProof("MBs credited successfully"),"mbs credited proof");
 t(QuizLogic.isQuizProof("Prize credited"),"prize credited proof");
 // H1: broader screen detection
 t(QuizLogic.isFreeMbsScreen("Free MBs Daily free internet DAY 3 100 MBs"),"free mbs variant");
 t(QuizLogic.isHomeScreen("Hello Ayesha Balance Rs 50 Rewards Home Packages Self Service"),"home rewards variant");
 // H10: header position 20%
 t(QuizLogic.isHeaderPosition(0,300,2000),"header in top 20%");
 t(!QuizLogic.isHeaderPosition(500,700,2000),"content below header");
 // H12: tripled labels
 t("claim".equals(QuizLogic.cleanLabel("Claim Claim Claim")),"tripled label collapsed");
 // H13: bare N/M in quiz context
 t(QuizLogic.parseQuestionProgress("Play & Win 2/5 Which device?")==2,"bare progress in quiz");
 // H14: redaction variants
 t(!QuizLogic.redact("0348-5581969").contains("5581969"),"dashed phone redacted");
 t(!QuizLogic.redact("Balance: Rs 100").contains("100"),"colon balance redacted");
 t(!QuizLogic.redact("Rs 100").contains("100"),"integer rs redacted");
 // H27: timer ticks ignored
 t(!QuizLogic.screenChangedSignificant("Tomorrow's Reward 08 hrs 47 min","Tomorrow's Reward 08 hrs 46 min"),"timer tick not a change");
 t(QuizLogic.screenChangedSignificant("Free MBs","Home Rewards Zone"),"real change detected");
 // C11 guard input sanity: Free MBs screen is not quiz screen
 t(!QuizLogic.isQuizScreen("Free MBs DAY 6 150 MBs Availed"),"free screen not quiz screen");
 // M47: short urdu
 t(QuizLogic.looksUrdu("یہ اردو ہے"),"short urdu detected");
 t(!QuizLogic.looksUrdu("Home Rewards Zone"),"english not urdu");
 // H8: shorter question candidate accepted
 t("What is the national fruit of Pakistan?".equals(QuizLogic.extractQuestionCandidate(Arrays.asList("Play & Win","Guitar","What is the national fruit of Pakistan?","Next"))),"shorter question extracted");

 // v2.14 regression tests
 t(Config.VERSION_CODE==24,"v2.18 code 24");
 t("2.18".equals(Config.VERSION_NAME),"v2.18 name");
 t(!QuizLogic.isFreeMbsProof("Free MBs Tap Below to Claim! Reward credited"),"claimable banner blocks false proof");
 t(!QuizLogic.isFreeMbsDone("Free MBs next reward tomorrow"),"bare next reward not proof");
 t(QuizLogic.isFreeMbsDone("Next reward in 12:34:56"),"next reward with timer is proof");
 t(!QuizLogic.isPopup("Play & Win 2/5 Which event came later?"),"quiz question with later not popup");
 t("Which country should people pay visit?".equals(QuizLogic.extractQuestionCandidate(Arrays.asList("Play & Win","Which country should people pay visit?","Next"))),"question with pay word kept");
 t(QuizLogic.closestClaimIndex(new int[]{400,600,1300},1295)==2,"closest CLAIM picks DAY 6");
 // v2.15 Free MBs Congratulations popup + dynamic day/amount tests
 t(QuizLogic.isFreeMbsCongratsPopup("Free MBs Tap Below to Claim! Congratulations Come back tomorrow to earn Bigger Rewards Today's Reward 150 MBs Internet MBs OK"),"congrats popup proof even with dimmed Tap Below banner");
 t(QuizLogic.isFreeMbsProof("Free MBs Tap Below to Claim! Congratulations Come back tomorrow to earn Bigger Rewards Today's Reward 25 MBs Internet MBs OK"),"congrats popup proof for 25 MBs");
 t(QuizLogic.isFreeMbsCongratsPopup("Congratulations Today's Reward 250 MBs Internet MBs OK"),"congrats popup proof for 250 MBs");
 t(QuizLogic.isFreeMbsScreen("Congratulations Come back tomorrow to earn Bigger Rewards Today's Reward 80 MBs OK"),"congrats popup recognized as Free MBs screen");
 t(!QuizLogic.isFreeMbsCongratsPopup("Free MBs Tap Below to Claim! DAY 6 150 MBs CLAIM"),"claimable screen is not congrats popup");
 t(QuizLogic.isOkButton("OK"),"OK button matched");
 t(QuizLogic.isOkButton("OK OK"),"doubled OK button matched");
 t(QuizLogic.todayFreeDay(Arrays.asList("DAY 1","25 MBs","DAY 2","50 MBs"))==1,"dynamic day 1 (25 MBs)");
 t(QuizLogic.todayFreeDay(Arrays.asList("DAY 1","25 MBs | Availed","DAY 2","50 MBs | Availed","DAY 3","80 MBs"))==3,"dynamic day 3 (80 MBs)");
 t(QuizLogic.todayFreeDay(Arrays.asList("DAY 1","25 MBs | Availed","DAY 2","50 MBs | Availed","DAY 3","80 MBs | Availed","DAY 4","100 MBs | Availed","DAY 5","125 MBs | Availed","DAY 6","150 MBs | Availed","DAY 7","250 MBs"))==7,"dynamic day 7 (250 MBs)");
 // v2.17 ZongLogic tests
 t("com.zong.customercare".equals(Config.ZONG_PACKAGE),"zong package");
 t(ZongLogic.isHome("Hello, Muhammad! Recharge Pay Loan 400 MB remaining Telecom Free MBs Home Usage Lumo Bundles Z Play"),"zong home detected");
 t(ZongLogic.isFreeMbsTile("Free MBs"),"zong Free MBs tile");
 t(ZongLogic.isDailyRewards("Daily Rewards Free Mode 100 MB Shuffle Rules History"),"zong daily rewards free mode");
 t(ZongLogic.isFreeMode("Daily Rewards Free Mode Shuffle"),"zong free mode true");
 t(!ZongLogic.isFreeMode("Daily Rewards Paid Mode Tap On Bubble"),"zong free mode false on paid");
 t(ZongLogic.isPaidMode("Daily Rewards Paid Mode Tap On Bubble"),"zong paid mode true");
 t(ZongLogic.isShuffleButton("Shuffle"),"zong shuffle button");
 t(ZongLogic.isTapOnBubble("Daily Rewards Free Mode Tap On Bubble"),"zong tap on bubble");
 t(ZongLogic.isProceedPopup("Enjoy your free daily reward after this short Ad. Proceed"),"zong proceed popup");
 t(ZongLogic.isProceedButton("Proceed"),"zong proceed button");
 t(ZongLogic.isPaidGameProofPopup("PAID GAME Congratulations! You have received 30MB in Free game today. You can come back tomorrow for free game. 7 Hrs 25 Mins 45 Secs"),"zong proof popup 30MB");
 t(ZongLogic.isPaidGameProofPopup("Congratulations! You have received 250MB in Free game today."),"zong proof popup 250MB");
 t(ZongLogic.isCloseX("×")&&ZongLogic.isCloseX("X"),"zong close X");
 t(ZongLogic.isForbidden("Pay Now"),"zong Pay Now forbidden");
 t(ZongLogic.isForbidden("Paid Game 1"),"zong Paid Game forbidden");
 t(ZongLogic.isForbidden("Pay Loan"),"zong Pay Loan forbidden");
 t(ZongLogic.isForbidden("Recharge"),"zong Recharge forbidden");
 t(ZongLogic.isForbidden("My Bundles"),"zong My Bundles forbidden");
 t(ZongLogic.isForbidden("Rs. 100 Shop"),"zong Rs 100 Shop forbidden");
 t(ZongLogic.isBlocked("Enter OTP code"),"zong OTP blocked");
 t(ZongLogic.isNonBubbleLabel("Shuffle")&&ZongLogic.isNonBubbleLabel("Rules")&&ZongLogic.isNonBubbleLabel("History"),"zong non-bubble labels skipped");
 t(!ZongLogic.isNonBubbleLabel(""),"zong empty label bubble ok");
 // v2.18 generic Zong other-phones tests
 t(ZongLogic.isHome("Free MBs"),"zong generic tile-only home");
 t(ZongLogic.isHome("Hello Zong data remaining"),"zong generic 2-signal home");
 t(ZongLogic.isFreeMbsTile("Free Data")&&ZongLogic.isFreeMbsTile("Daily Rewards"),"zong generic tile variants");
 t(ZongLogic.isDismissLabel("Not now")&&ZongLogic.isDismissLabel("Skip")&&!ZongLogic.isDismissLabel("Pay Now"),"zong dismiss safe only");
 t(ZongLogic.isAdOrPopup("Special offer Not now"),"zong popup detected");
 t(ZongLogic.isDailyRewards("Shuffle Tap on Bubble Free Mode"),"zong generic daily rewards");
 // v2.18 Private DNS merge tests
 t(DnsProfiles.count()==5,"dns 5 profiles");
 t("dns.adguard-dns.com".equals(DnsProfiles.host(0)),"dns profile 0 adguard");
 t("family.adguard-dns.com".equals(DnsProfiles.host(1)),"dns profile 1 family");
 t("one.one.one.one".equals(DnsProfiles.host(2)),"dns profile 2 cloudflare");
 t("p2.freedns.controld.com".equals(DnsProfiles.host(3)),"dns profile 3 controld");
 t("dns.quad9.net".equals(DnsProfiles.host(4)),"dns profile 4 quad9");
 t(DnsProfiles.isValidHostname("dns.adguard-dns.com"),"dns valid host");
 t(!DnsProfiles.isValidHostname("https://dns.adguard-dns.com"),"dns scheme rejected");
 t(!DnsProfiles.isValidHostname("1.1.1.1"),"dns IP rejected");
 t(new DnsState("hostname","dns.adguard-dns.com").isOn(),"dns hostname is ON");
 t(!new DnsState("opportunistic","").isOn(),"dns automatic is NOT ON");
 t(new DnsState("off","").isOff(),"dns off is OFF");
 t(!new DnsState("opportunistic","").matchesTarget(DnsState.Target.ON,"dns.adguard-dns.com"),"dns ON never matches automatic");
 t(DirectSwitch.execute(new DirectSwitch.Backend(){
  String m="off",h="";
  public boolean permissionGranted(){return true;}
  public boolean write(String k,String v){if(DnsState.KEY_MODE.equals(k))m=v;else h=v;return true;}
  public DnsState read(){return new DnsState(m,h);}
 },DnsState.Target.ON,"dns.adguard-dns.com")==DirectSwitch.Result.SUCCESS,"dns direct ON verified");
 System.out.println("Tests passed: "+n);}}