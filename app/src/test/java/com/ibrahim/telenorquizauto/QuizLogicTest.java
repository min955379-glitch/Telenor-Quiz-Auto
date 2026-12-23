package com.ibrahim.telenorquizauto;
public class QuizLogicTest{static int n=0;static void t(boolean b,String s){n++;if(!b)throw new AssertionError(s);}
public static void main(String[]a){
 t(QuizLogic.textMatch("Guitar","guitar"),"exact");t(QuizLogic.textMatch("A. Guitar","Guitar"),"contains");t(!QuizLogic.textMatch("Drum","Guitar"),"diff");
 t(QuizLogic.isBlocked("Enter OTP"),"otp");t(!QuizLogic.isBlocked("Buy Package Recharge Free MBs Play & Win"),"home not blocked");
 t(QuizLogic.isForbidden("Buy Now"),"buy forbidden");t(QuizLogic.isForbidden("EasyLoad"),"easyload");t(QuizLogic.isForbidden("Explore Packages"),"explore");t(!QuizLogic.isForbidden("Claim"),"claim ok");
 t(QuizLogic.isAlreadyPlayed("You have already played today Come again tomorrow to win rewards"),"already");
 t(QuizLogic.isFreeMbsDone("Tomorrow's Reward will be Ready 08hrs"),"freembs done");
 t(QuizLogic.isFreeMbsScreen("Free MBs DAY 1 25 MBs Availed"),"freembs screen");
 t(QuizLogic.isClaimButton("Collect"),"collect");t(!QuizLogic.isClaimButton("Buy Now"),"no buy claim");
 t(QuizLogic.isNav("Play & Win"),"nav");t(QuizLogic.isNav("Free MBs"),"nav free");t(QuizLogic.isNext("Next"),"next");t(!QuizLogic.isNext("Buy Now"),"next not buy");
 t(QuizLogic.parseManual("Q1: Answer: Guitar\nQ2: Drum").size()==2,"manual");
 t(QuizLogic.isHomeScreen("Hello MUHAMMAD Balance Rs 0 Remaining Usage Rewards Zone Free MBs Play & Win Home Packages Self Service Infotainment"),"home1");
 t(QuizLogic.isHomeScreen("Rewards Zone Free MBs Play & Win Recharge Bonus Digital Services Home Packages Self Service Infotainment"),"home2");
 t(!QuizLogic.isHomeScreen("Free MBs DAY 1 25 MBs Availed Tomorrow's Reward will be Ready"),"freembs not home");
 t(!QuizLogic.isHomeScreen("Play & Win You have already played today Explore Packages"),"playwin not home");
 t(!QuizLogic.isHomeScreen("Settings Notifications Language Privacy"),"settings not home");
 t(QuizLogic.needsHomeRecovery("Settings Notifications"),"needs recovery");
 t(QuizLogic.hasBottomNav("Home Packages Self Service Infotainment"),"bottom nav");
 t(!QuizLogic.hasBottomNav("Settings Notifications"),"no bottom nav");
 System.out.println("Tests passed: "+n);}}
