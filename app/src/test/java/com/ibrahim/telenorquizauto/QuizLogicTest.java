package com.ibrahim.telenorquizauto;
import java.util.*;
public class QuizLogicTest{static int n=0;static void t(boolean b,String s){n++;if(!b)throw new AssertionError(s);}
public static void main(String[]a){
 // version single source
 t(Config.VERSION_CODE==7,"versionCode 7");t("2.1".equals(Config.VERSION_NAME),"versionName 2.1");
 t(Config.MAX_ANSWERS==10,"max 10 answers");
 t(QuizLogic.validAnswerCount(10),"10 ok");t(QuizLogic.validAnswerCount(5),"5 ok");
 t(!QuizLogic.validAnswerCount(11),"11 refused");t(!QuizLogic.validAnswerCount(0),"0 refused");
 // matching / blocked / forbidden
 t(QuizLogic.textMatch("Guitar","guitar"),"exact");t(QuizLogic.textMatch("A. Guitar","Guitar"),"contains");t(!QuizLogic.textMatch("Drum","Guitar"),"diff");
 t(QuizLogic.isBlocked("Enter OTP"),"otp");t(!QuizLogic.isBlocked("Buy Package Recharge Free MBs Play & Win"),"home not blocked");
 t(QuizLogic.isForbidden("Buy Now"),"buy forbidden");t(QuizLogic.isForbidden("EasyLoad"),"easyload");t(QuizLogic.isForbidden("Explore Packages"),"explore");t(!QuizLogic.isForbidden("Claim"),"claim ok");
 // ad CLAIM NOW: never a claim button, never Next, always forbidden
 t(QuizLogic.isAdClaimNow("CLAIM NOW"),"ad claim now detected");
 t(!QuizLogic.isClaimButton("CLAIM NOW"),"claim now not claim button");
 t(!QuizLogic.isClaimButton("Claim Now"),"claim now mixed case");
 t(QuizLogic.isForbidden("CLAIM NOW"),"claim now forbidden");
 t(!QuizLogic.isNext("CLAIM NOW"),"claim now not next");
 t(QuizLogic.isClaimButton("Collect"),"collect");t(QuizLogic.isClaimButton("Claim"),"claim");
 t(!QuizLogic.isClaimButton("Buy Now"),"no buy claim");
 // proof screens only
 t(QuizLogic.isAlreadyPlayed("You have already played today Come again tomorrow to win rewards"),"already");
 t(QuizLogic.isFreeMbsDone("Tomorrow's Reward will be Ready 08hrs"),"freembs done");
 t(QuizLogic.isFreeMbsProof("Already availed"),"freembs proof availed");
 t(QuizLogic.isFreeMbsProof("25 MBs added to your account"),"freembs proof added");
 t(!QuizLogic.isFreeMbsProof("Free MBs DAY 1 25 MBs Claim"),"claim button screen is not proof");
 t(QuizLogic.isQuizProof("Congratulations You Win 100 MBs"),"quiz proof win");
 t(QuizLogic.isQuizProof("You have already played today"),"quiz proof already");
 t(!QuizLogic.isQuizProof("Play & Win CLAIM NOW"),"ad is not quiz proof");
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
 t(QuizLogic.claimEnabled(false),"enabled before claim");
 t(!QuizLogic.claimEnabled(true),"disabled after proof claim");
 t("question did not match.".equals(QuizLogic.shortFailure("Stopped: question did not match. Send debug report.")),"short failure strips stop/debug");
 t(QuizLogic.shortFailure("").contains("retry"),"short failure empty retries");
 t(QuizLogic.shortFailure("x".repeat(200)).length()<=92,"short failure one line cap");
 System.out.println("Tests passed: "+n);}}
