package com.bluewired.audio;

import android.Manifest;
import android.app.Activity;
import android.app.StatusBarManager;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.graphics.drawable.Icon;
import android.content.ComponentName;
import android.os.*;
import android.media.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.net.*;
import java.util.*;

public final class MainActivity extends Activity {
    private static final int NAVY=Color.rgb(7,17,31), CARD=Color.rgb(13,29,49), BLUE=Color.rgb(47,140,255), WHITE=Color.rgb(240,246,255), MUTED=Color.rgb(151,174,202);
    private final Handler handler=new Handler(Looper.getMainLooper()); private TextView status, btStatus, usbStatus, message; private EditText host,pairPort,code,connectPort; private AdbClient adb; private boolean permissionAsked; private NsdManager nsd; private final List<NsdManager.DiscoveryListener> discoveryListeners=new ArrayList<>();
    @Override public void onCreate(Bundle b){super.onCreate(b); if(Build.VERSION.SDK_INT>=30)getWindow().setDecorFitsSystemWindows(true);getWindow().setStatusBarColor(NAVY);getWindow().setNavigationBarColor(NAVY); adb=new AdbClient(this); nsd=(NsdManager)getSystemService(NSD_SERVICE); try { copyHelper(); } catch(Exception e){} buildUi(); String savedHost=getSharedPreferences("adb_connection",0).getString("host","");String savedPort=getSharedPreferences("adb_connection",0).getString("port","");host.setText(savedHost.isEmpty()?localIp():savedHost);if(!savedPort.isEmpty())connectPort.setText(savedPort);refresh(); handler.postDelayed(new Runnable(){public void run(){refresh();handler.postDelayed(this,2500);}},2500); }
    @Override protected void onDestroy(){for(NsdManager.DiscoveryListener l:discoveryListeners)try{nsd.stopServiceDiscovery(l);}catch(Exception ignored){}super.onDestroy();}
    private void copyHelper() throws Exception { try(java.io.InputStream in=getAssets().open("routing-helper.jar");java.io.OutputStream out=openFileOutput("routing-helper.jar",MODE_PRIVATE)){byte[] b=new byte[8192];int n;while((n=in.read(b))>0)out.write(b,0,n);} }
    private GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(radius);return d;}
    private TextView text(String t,int size,int color,boolean bold){TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(color);if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return v;}
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private void buildUi(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(NAVY);LinearLayout root=column();int sbid=getResources().getIdentifier("status_bar_height","dimen","android");int topInset=sbid>0?getResources().getDimensionPixelSize(sbid):24;root.setPadding(22,topInset+24,22,28);scroll.addView(root);setContentView(scroll);
        TextView brand=text("BLUEWIRED",13,BLUE,true);brand.setLetterSpacing(.18f);root.addView(brand);
        TextView title=text("Wired. Wireless. Together.",25,WHITE,true);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=9;root.addView(title,p);
        TextView sub=text("Bluetooth + USB-C audio routing",14,MUTED,false);p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=5;root.addView(sub,p);
        LinearLayout card=column();card.setPadding(17,15,17,15);card.setBackground(bg(CARD,18));p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=22;root.addView(card,p);
        card.addView(text("CONNECTED AUDIO",11,MUTED,true));btStatus=text("◉  Bluetooth · Checking…",16,WHITE,true);usbStatus=text("♬  USB-C wired · Checking…",16,WHITE,true);p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=12;card.addView(btStatus,p);p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=11;card.addView(usbStatus,p);
        status=text("Routing status · Ready",13,MUTED,false);p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=15;card.addView(status,p);
        TextView on=button("Enable Dual Audio",BLUE,Color.WHITE);p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=19;root.addView(on,p);on.setOnClickListener(v->runRoute(true));
        TextView off=button("Restore Default Audio",Color.rgb(23,42,66),WHITE);p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=10;root.addView(off,p);off.setOnClickListener(v->runRoute(false));
        LinearLayout setup=column();setup.setPadding(16,16,16,16);setup.setBackground(bg(CARD,18));p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=24;root.addView(setup,p);
        setup.addView(text("CONNECT THIS PHONE",12,BLUE,true));TextView help=text("Turn on Developer options → Wireless debugging, then choose Pair device with pairing code. Tap Detect; BlueWired finds this phone and its ADB ports when available. Enter only the temporary pairing code shown by Android.",13,MUTED,false);p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=10;setup.addView(help,p);
        host=field("This phone's Wi-Fi IP");pairPort=field("Pairing port (detected when available)");code=field("Temporary pairing code");connectPort=field("Wireless debugging port (detected when available)");setup.addView(host);setup.addView(pairPort);setup.addView(code);setup.addView(connectPort);
        TextView detect=button("Detect wireless debugging",Color.rgb(20,52,85),WHITE);p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=9;setup.addView(detect,p);detect.setOnClickListener(v->detectWirelessDebugging());
        TextView pair=button("Pair & Connect",Color.rgb(20,52,85),WHITE);p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=9;setup.addView(pair,p);pair.setOnClickListener(v->pair());
        TextView addTile=button("Add BlueWired Quick Settings tile",Color.rgb(20,52,85),WHITE);p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=9;setup.addView(addTile,p);addTile.setOnClickListener(v->addQuickTile());
        message=text("ADB credentials are encrypted with Android Keystore on this device. Audio controls issue only the preserved routing helper, audio-policy status reads, and temporary helper cleanup.",12,MUTED,false);p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=16;root.addView(message,p);
    }
    private void addQuickTile(){
        if(android.os.Build.VERSION.SDK_INT<33){message.setText("Open Quick Settings edit mode and add BlueWired manually.");return;}
        StatusBarManager sb=(StatusBarManager)getSystemService(STATUS_BAR_SERVICE);
        try{sb.requestAddTileService(new ComponentName(this,BlueWiredTileService.class),"BlueWired",Icon.createWithResource(this,R.drawable.ic_dual_audio),getMainExecutor(),result->{
            if(result==StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED)message.setText("BlueWired tile added to Quick Settings.");
            else if(result==StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED)message.setText("BlueWired is already in Quick Settings.");
            else message.setText("Quick Settings tile request was declined or dismissed.");
        });}catch(Exception e){message.setText("Could not request the Quick Settings tile: "+e.getMessage());}
    }
    private EditText field(String hint){EditText e=new EditText(this);e.setSingleLine(true);e.setTextSize(15);e.setTextColor(WHITE);e.setHintTextColor(MUTED);e.setHint(hint);e.setPadding(13,8,13,8);e.setIncludeFontPadding(true);e.setMinHeight(52);e.setBackground(bg(Color.rgb(20,39,62),12));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=8;e.setLayoutParams(p);return e;}
    private TextView button(String label,int color,int textColor){TextView b=text(label,15,textColor,true);b.setGravity(Gravity.CENTER);b.setMinHeight(56);b.setPadding(14,14,14,14);b.setClickable(true);b.setFocusable(true);b.setBackground(bg(color,15));return b;}
    private String localIp(){try{Enumeration<NetworkInterface> all=NetworkInterface.getNetworkInterfaces();while(all.hasMoreElements()){NetworkInterface n=all.nextElement();if(!n.isUp()||n.isLoopback())continue;Enumeration<InetAddress> ips=n.getInetAddresses();while(ips.hasMoreElements()){InetAddress a=ips.nextElement();if(a instanceof Inet4Address&&!a.isLoopbackAddress()&&!a.isLinkLocalAddress())return a.getHostAddress();}}}catch(Exception ignored){}return "";}
    private void detectWirelessDebugging(){String ip=localIp();if(!ip.isEmpty())host.setText(ip);pairPort.setText("");connectPort.setText("");message.setText("Searching local network for this phone's wireless debugging ports…");if(nsd==null){message.setText("Automatic port discovery is unavailable. Copy both ports from Wireless debugging.");return;}discover("_adb-tls-pairing._tcp.",pairPort);discover("_adb-tls-connect._tcp.",connectPort);handler.postDelayed(()->{if(pairPort.length()==0||connectPort.length()==0)message.setText("IP detected. If a port is blank, copy it from the Wireless debugging screen; Android does not expose that port through a public API.");else message.setText("Wireless debugging ports detected. Enter the temporary pairing code and tap Pair & Connect.");},5000);}
    private void discover(String type,EditText target){NsdManager.DiscoveryListener l=new NsdManager.DiscoveryListener(){public void onDiscoveryStarted(String t){}public void onServiceFound(NsdServiceInfo s){if(s.getServiceType()!=null&&s.getServiceType().contains(type.substring(0,type.length()-1)))try{nsd.resolveService(s,new NsdManager.ResolveListener(){public void onResolveFailed(NsdServiceInfo i,int e){}public void onServiceResolved(NsdServiceInfo i){if(target.length()==0)target.setText(Integer.toString(i.getPort()));}});}catch(Exception ignored){}}public void onServiceLost(NsdServiceInfo s){}public void onDiscoveryStopped(String t){}public void onStartDiscoveryFailed(String t,int e){try{nsd.stopServiceDiscovery(this);}catch(Exception ignored){}}public void onStopDiscoveryFailed(String t,int e){try{nsd.stopServiceDiscovery(this);}catch(Exception ignored){}}};discoveryListeners.add(l);try{nsd.discoverServices(type,NsdManager.PROTOCOL_DNS_SD,l);}catch(Exception ignored){}}
    private void pair(){if(host.length()==0||pairPort.length()==0||connectPort.length()==0||code.length()==0){message.setText("Missing connection details. Tap Detect, then enter Android's temporary pairing code.");return;}busy("Pairing and authenticating this app with Android…");adb.pair(host.getText().toString().trim(),pairPort.getText().toString().trim(),code.getText().toString().trim(),connectPort.getText().toString().trim(),(s,e)->{message.setText(e==null?"Pairing successful. This app is connected and authenticated.\n"+s:"Pairing failed: "+(s==null?"Unknown ADB error":s)+"\nCheck the code, IP and ports, then generate a new pairing code.");code.setText("");});}
    private void runRoute(boolean enable){String h=host.getText().toString().trim(),p=connectPort.getText().toString().trim();if(h.isEmpty()||p.isEmpty()){message.setText("Complete wireless debugging pairing first.");return;}busy(enable?"Enabling audio routing…":"Restoring default routing…");AdbClient.Callback cb=(s,e)->{ready(s,e);refresh();};if(enable)adb.enable(h,p,cb);else adb.restore(h,p,cb);}
    private void busy(String s){message.setText(s);}
    private void ready(String s,Exception e){message.setText((e==null?"✓ ":"⚠ ")+(s==null?"":s));if(e==null&&s!=null){if(s.contains("Preferred media routing lists")){status.setText("Routing status · Dual audio preferred");android.service.quicksettings.TileService.requestListeningState(this,new ComponentName(this,BlueWiredTileService.class));}else if(s.contains("Default preferred routing restored")){status.setText("Routing status · System default");android.service.quicksettings.TileService.requestListeningState(this,new ComponentName(this,BlueWiredTileService.class));}}}
    private void refresh(){AudioManager am=(AudioManager)getSystemService(AUDIO_SERVICE);boolean bt=false,usb=false;String bn="Bluetooth";for(AudioDeviceInfo d:am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)){if(d.getType()==AudioDeviceInfo.TYPE_BLUETOOTH_A2DP||d.getType()==AudioDeviceInfo.TYPE_BLE_HEADSET||d.getType()==AudioDeviceInfo.TYPE_BLE_SPEAKER){bt=true;if(d.getProductName()!=null)bn=d.getProductName().toString();}if(d.getType()==AudioDeviceInfo.TYPE_USB_HEADSET||d.getType()==AudioDeviceInfo.TYPE_USB_DEVICE)usb=true;}
      btStatus.setText((bt?"●":"○")+"  Bluetooth · "+(bt?bn:"Not connected"));btStatus.setTextColor(bt?WHITE:MUTED);usbStatus.setText((usb?"●":"○")+"  USB-C wired · "+(usb?"Connected":"Not connected"));usbStatus.setTextColor(usb?WHITE:MUTED);
      if(android.os.Build.VERSION.SDK_INT>=31&&!permissionAsked&&checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED){permissionAsked=true;requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT},12);}
    }
}
