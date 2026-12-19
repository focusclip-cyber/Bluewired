package com.bluewired.audio;

import android.content.Context;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Enumeration;

final class AdbClient {
    interface Callback { void done(String text, Exception error); }
    private final Context context;
    private final SecureKeyStore secure;
    private final File home, androidHome, adb;
    AdbClient(Context c) {
        context = c; secure = new SecureKeyStore(c);
        home = new File(c.getFilesDir(), "adbhome"); androidHome = new File(home, ".android");
        adb = new File(c.getApplicationInfo().nativeLibraryDir, "libadb.so");
    }
    private void ready() throws Exception {
        androidHome.mkdirs();
        String key = secure.load();
        if (key != null) {
            String[] parts = key.split("\n--PUB--\n", 2);
            try (FileOutputStream out = new FileOutputStream(new File(androidHome, "adbkey"))) { out.write(parts[0].getBytes(StandardCharsets.UTF_8)); }
            if (parts.length == 2) try (FileOutputStream out = new FileOutputStream(new File(androidHome, "adbkey.pub"))) { out.write(parts[1].getBytes(StandardCharsets.UTF_8)); }
        }
        if (!adb.exists()) throw new IOException("Bundled ADB client is missing.");
    }
    private String run(String... args) throws Exception {
        synchronized (AdbClient.class) {
        ready(); ProcessBuilder b = new ProcessBuilder();
        java.util.ArrayList<String> cmd = new java.util.ArrayList<>(); cmd.add(adb.getAbsolutePath()); java.util.Collections.addAll(cmd, args); b.command(cmd);
        b.environment().put("HOME", home.getAbsolutePath()); b.environment().put("ANDROID_USER_HOME", androidHome.getAbsolutePath());
        b.environment().put("ADB_VENDOR_KEYS", new File(androidHome, "adbkey").getAbsolutePath());
        b.redirectErrorStream(true); Process p = b.start(); ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (InputStream in = p.getInputStream()) { byte[] buf = new byte[4096]; int n; while ((n = in.read(buf)) >= 0) bytes.write(buf, 0, n); }
        if (!p.waitFor(35, TimeUnit.SECONDS)) { p.destroyForcibly(); throw new IOException("ADB command timed out."); }
        String out = bytes.toString("UTF-8");
        File key = new File(androidHome, "adbkey");
        if (key.isFile()) {
            String privateKey = new String(java.nio.file.Files.readAllBytes(key.toPath()), StandardCharsets.UTF_8);
            File pub = new File(androidHome, "adbkey.pub");
            String publicKey = pub.isFile() ? new String(java.nio.file.Files.readAllBytes(pub.toPath()), StandardCharsets.UTF_8) : "";
            secure.save(privateKey + "\n--PUB--\n" + publicKey);
        }
        int exit=p.exitValue();
        stopServerAndWipeKey();
        if (exit != 0) throw new IOException(out.trim().isEmpty() ? "ADB command failed." : out.trim());
        return out;
        }
    }
    private void stopServerAndWipeKey() {
        try {
            Process k=new ProcessBuilder(adb.getAbsolutePath(),"kill-server").redirectErrorStream(true).start();
            k.waitFor(3,TimeUnit.SECONDS); k.destroy();
        } catch(Exception ignored) { }
        new File(androidHome,"adbkey").delete();new File(androidHome,"adbkey.pub").delete();
    }
    private void requireLocalHost(String host) throws Exception {
        if("localhost".equalsIgnoreCase(host)||"127.0.0.1".equals(host)||"::1".equals(host))return;
        InetAddress requested=InetAddress.getByName(host);
        Enumeration<NetworkInterface> interfaces=NetworkInterface.getNetworkInterfaces();
        while(interfaces!=null&&interfaces.hasMoreElements()){
            Enumeration<InetAddress> addresses=interfaces.nextElement().getInetAddresses();
            while(addresses.hasMoreElements())if(requested.equals(addresses.nextElement()))return;
        }
        throw new IOException("For safety, BlueWired only pairs with this phone's own local IP address.");
    }
    void pair(String host, String pairPort, String code, String connectPort, Callback cb) { async(() -> {
        requireLocalHost(host);
        String endpoint = host + ":" + pairPort;
        String paired = run("pair", endpoint, code);
        if (!paired.toLowerCase().contains("successfully paired")) throw new IOException(paired.trim());
        String connected = run("connect", host + ":" + connectPort);
        context.getSharedPreferences("adb_connection",0).edit().putString("host",host).putString("port",connectPort).apply();
        return paired.trim() + "\n" + connected.trim();
    }, cb); }
    void queryRoute(String host,String port,Callback cb) { async(() -> {
        requireLocalHost(host);
        String endpoint=host+":"+port;
        run("connect",endpoint);
        String policy=run("-s",endpoint,"shell","dumpsys media.audio_policy");
        for(String line:policy.split("\n")) if(line.contains("Strategy(5)")&&line.contains("USB_HEADSET")&&line.contains("BLUETOOTH_A2DP")) return "ROUTE_ON";
        return "ROUTE_OFF";
    },cb); }
    void enable(String host, String port, Callback cb) { audioAction(host, port, "enable", cb); }
    void restore(String host, String port, Callback cb) { audioAction(host, port, "rollback", cb); }
    private void audioAction(String host, String port, String action, Callback cb) { async(() -> {
        requireLocalHost(host);
        String endpoint = host + ":" + port;
        String connected = run("connect", endpoint);
        String remote = "/data/local/tmp/bluewired-routing-helper.jar";
        File helper = new File(context.getFilesDir(), "routing-helper.jar");
        if (!helper.isFile() || helper.length() == 0) throw new IOException("The preserved audio-routing helper is missing from app storage.");
        String pushed = run("-s", endpoint, "push", helper.getAbsolutePath(), remote);
        String shell = "CLASSPATH=" + remote + " app_process /system/bin org.dualsound.RouteTest " + action;
        String result;
        try { result = run("-s", endpoint, "shell", shell).trim(); }
        catch (Exception e) { try { run("-s", endpoint, "shell", "rm -f " + remote); } catch (Exception ignored) { } throw e; }
        boolean returnedZero=false; for(String line:result.split("\\r?\\n"))if(line.trim().equals("0"))returnedZero=true;
        if (!returnedZero) { try { run("-s", endpoint, "shell", "rm -f " + remote); } catch (Exception ignored) { } throw new IOException("Audio routing helper failed: " + result + ". " + connected.trim()); }
        String policy = run("-s", endpoint, "shell", "dumpsys media.audio_policy");
        boolean both = false;
        for (String line : policy.split("\n")) if (line.contains("Strategy(5)") && line.contains("USB_HEADSET") && line.contains("BLUETOOTH_A2DP")) both = true;
        String state = "enable".equals(action) ? (both ? "Preferred media routing lists Bluetooth + USB." : "Routing command ran, but Android did not confirm both outputs in strategy 5.") : "Default preferred routing restored.";
        run("-s", endpoint, "shell", "rm -f " + remote);
        return state + "\n" + pushed.trim();
    }, cb); }
    private interface Work { String call() throws Exception; }
    private void async(Work w, Callback cb) { new Thread(() -> { try { String s=w.call(); android.os.Handler h=new android.os.Handler(context.getMainLooper()); h.post(() -> cb.done(s,null)); } catch(Exception e) { new android.os.Handler(context.getMainLooper()).post(() -> cb.done(e.getMessage(),e)); } }, "BlueWired-ADB").start(); }
}
