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
 System.out.println("Tests passed: "+n);}}
