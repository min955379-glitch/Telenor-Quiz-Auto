package com.ibrahim.telenorquizauto;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
// Full Private DNS screen opened by the top-right "DNS Mode" button.
// Supports ON (provider hostname, NEVER Automatic), OFF, and all 5 profiles.
public class DnsActivity extends Activity{
 boolean dark;
 TextView statusTv,modeTv;
 Button onBtn,offBtn;
 LinearLayout profileList;
 protected void onCreate(Bundle b){
  super.onCreate(b);
  dark=Store.p(this).getBoolean("dark",true);
  build();
 }
 protected void onResume(){
  super.onResume();
  dark=Store.p(this).getBoolean("dark",true);
  refresh();
 }
 int dp(float v){return (int)TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP,v,getResources().getDisplayMetrics());}
 GradientDrawable bg(int c,float r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));return d;}
 GradientDrawable cardBg(int c,int st){GradientDrawable d=bg(c,20);d.setStroke(dp(1),st);return d;}
 TextView tv(String s,int sp,int c,boolean bold){
  TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(c);
  if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);return t;
 }
 Button btn(String s,int bgc,int tc){
  Button b=new Button(this);b.setText(s);b.setTextSize(15);b.setTextColor(tc);
  b.setAllCaps(false);b.setTypeface(Typeface.DEFAULT_BOLD);b.setBackground(bg(bgc,18));
  b.setPadding(dp(14),dp(12),dp(14),dp(12));b.setMinHeight(dp(50));b.setMinimumHeight(dp(50));
  b.setStateListAnimator(null);return b;
 }
 LinearLayout.LayoutParams lp(int w,int h,int topDp){
  LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(w,h);p.topMargin=dp(topDp);return p;
 }
 void build(){
  int bgc=dark?0xFF0E1626:0xFFF7F2E7,card=dark?0xFF182238:0xFFFFFFFF,
      stroke=dark?0xFF27334F:0xFFE8DFC9,
      text=dark?0xFFF7F2E7:0xFF16233C,mut=dark?0xFFB9B2A2:0xFF5F6B7E,acc=0xFF2E86DE;
  ScrollView sv=new ScrollView(this);sv.setBackgroundColor(bgc);sv.setFillViewport(true);
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
  root.setPadding(dp(22),dp(24),dp(22),dp(28));
  // Header with Back button
  LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
  Button back=btn("‹",card,text);back.setTextSize(22);back.setMinHeight(dp(44));back.setMinimumHeight(dp(44));
  back.setOnClickListener(v->finish());
  top.addView(back,new LinearLayout.LayoutParams(dp(46),dp(46)));
  TextView title=tv("DNS Mode",24,text,true);title.setPadding(dp(14),0,0,0);
  top.addView(title,new LinearLayout.LayoutParams(0,-2,1));
  root.addView(top);
  // Status card
  LinearLayout sCard=new LinearLayout(this);sCard.setOrientation(LinearLayout.VERTICAL);
  sCard.setPadding(dp(18),dp(16),dp(18),dp(16));sCard.setBackground(cardBg(card,stroke));
  statusTv=tv("",17,text,true);sCard.addView(statusTv);
  modeTv=tv("",13,mut,false);sCard.addView(modeTv,lp(-1,-2,6));
  root.addView(sCard,lp(-1,-2,20));
  // ON / OFF buttons
  LinearLayout row=new LinearLayout(this);
  onBtn=btn("Turn ON",acc,0xFFFFFFFF);
  offBtn=btn("Turn OFF",dark?0xFF22304D:0xFFF1E8D2,text);
  LinearLayout.LayoutParams half=new LinearLayout.LayoutParams(0,-2,1);
  LinearLayout.LayoutParams halfGap=new LinearLayout.LayoutParams(0,-2,1);halfGap.leftMargin=dp(12);
  row.addView(onBtn,half);row.addView(offBtn,halfGap);
  onBtn.setOnClickListener(v->{DnsEngine.requestSwitch(this,true);refresh();});
  offBtn.setOnClickListener(v->{DnsEngine.requestSwitch(this,false);refresh();});
  root.addView(row,lp(-1,-2,16));
  // 5 DNS Profiles
  LinearLayout pCard=new LinearLayout(this);pCard.setOrientation(LinearLayout.VERTICAL);
  pCard.setPadding(dp(18),dp(16),dp(18),dp(16));pCard.setBackground(cardBg(card,stroke));
  pCard.addView(tv("Choose DNS Profile",16,text,true));
  pCard.addView(tv("ON always uses provider hostname (never Automatic).",12,mut,false),lp(-1,-2,4));
  profileList=new LinearLayout(this);profileList.setOrientation(LinearLayout.VERTICAL);
  pCard.addView(profileList,lp(-1,-2,10));
  root.addView(pCard,lp(-1,-2,16));
  // Accessibility shortcut when direct mode is not granted
  if(!DnsEngine.hasDirectPermission(this)){
   Button a11y=btn("Open Accessibility Settings",dark?0xFF22304D:0xFFF1E8D2,text);
   a11y.setOnClickListener(v->{try{startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));}catch(Exception ignored){}});
   root.addView(a11y,lp(-1,-2,14));
  }
  sv.addView(root);
  setContentView(sv);
  refresh();
 }
 void refresh(){
  if(statusTv==null)return;
  statusTv.setText(DnsEngine.statusText(this));
  String via=DnsEngine.hasDirectPermission(this)?"Mode: Direct (automatic, instant)"
   :A11yCheck.reallyOn(this)?"Mode: Accessibility Settings"
   :"Mode: Manual (copies hostname & opens Settings)";
  modeTv.setText(via);
  if(profileList!=null){
   profileList.removeAllViews();
   int sel=DnsEngine.profileIndex(this);
   int text=dark?0xFFF7F2E7:0xFF16233C;
   for(int i=0;i<DnsProfiles.count();i++){
    final int idx=i;
    boolean active=(i==sel);
    Button pb=btn((active?"✓  ":"")+DnsProfiles.name(i),
     active?0xFF2E86DE:(dark?0xFF101A2E:0xFFF7F2E7),
     active?0xFFFFFFFF:text);
    pb.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
    pb.setOnClickListener(v->{DnsEngine.setProfileIndex(this,idx);refresh();});
    profileList.addView(pb,lp(-1,-2,i==0?0:8));
   }
  }
 }
}
