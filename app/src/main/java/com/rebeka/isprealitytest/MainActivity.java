package com.rebeka.isprealitytest;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.content.*;
import java.net.*;
import java.io.*;
import java.util.concurrent.*;
import java.util.*;

public class MainActivity extends Activity {
    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private TextView status, downView, upView, pingView, jitterView, lossView, historyView, serverView;
    private EditText targetInput;
    private Button runButton;
    private final String downloadUrl = "https://speed.cloudflare.com/__down?bytes=25000000";
    private final String uploadUrl = "https://speed.cloudflare.com/__up";
    private final String[] latencyUrls = {
        "https://speed.cloudflare.com/cdn-cgi/trace",
        "https://www.google.com/generate_204",
        "https://www.cloudflare.com/cdn-cgi/trace"
    };

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.rgb(16,24,39));
        getWindow().setNavigationBarColor(Color.rgb(16,24,39));
        buildUi();
        loadHistory();
    }

    private TextView text(String s, int size, int color) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        t.setPadding(0, 8, 0, 8); return t;
    }
    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this); page.setOrientation(1);
        page.setPadding(28, 26, 28, 28); page.setBackgroundColor(Color.rgb(245,247,251));
        scroll.addView(page);
        TextView title = text("ISP REALITY TEST", 24, Color.rgb(16,24,39)); title.setGravity(Gravity.CENTER);
        page.addView(title);
        TextView sub = text("Independent route check • Android 11+", 13, Color.DKGRAY); sub.setGravity(Gravity.CENTER);
        page.addView(sub);

        TextView targetLabel = text("Your advertised package (Mbps)", 14, Color.DKGRAY);
        page.addView(targetLabel);
        targetInput = new EditText(this); targetInput.setSingleLine(true); targetInput.setText("25");
        targetInput.setInputType(2); page.addView(targetInput);

        serverView = text("Test server: Cloudflare speed endpoint", 13, Color.DKGRAY);
        page.addView(serverView);
        runButton = new Button(this); runButton.setText("START PRO TEST"); page.addView(runButton);

        status = text("Ready. For best results, pause downloads and stand near the Wi-Fi router.", 14, Color.rgb(40,55,75));
        page.addView(status);
        downView = metric("DOWNLOAD"); page.addView(downView);
        upView = metric("UPLOAD"); page.addView(upView);
        pingView = metric("PING"); page.addView(pingView);
        jitterView = metric("JITTER"); page.addView(jitterView);
        lossView = metric("ENDPOINT REACHABILITY"); page.addView(lossView);
        TextView note = text("Important: this app measures the route to the selected test server. It cannot bypass ISP routing, congestion, data caps or throttling. Results can vary by server and time.", 13, Color.rgb(90,65,25));
        note.setBackgroundColor(Color.rgb(255,244,214)); note.setPadding(14,14,14,14); page.addView(note);
        TextView hist = text("Recent tests", 18, Color.rgb(16,24,39)); page.addView(hist);
        historyView = text("No tests yet.", 13, Color.DKGRAY); page.addView(historyView);

        runButton.setOnClickListener(v -> startTest());
        setContentView(scroll);
    }
    private TextView metric(String name) {
        TextView t = text(name + "\\n—", 19, Color.rgb(16,24,39));
        t.setBackgroundColor(Color.WHITE); t.setPadding(16,16,16,16);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(0,10,0,0); t.setLayoutParams(p);
        return t;
    }

    private void startTest() {
        final double target;
        try { target = Double.parseDouble(targetInput.getText().toString().trim()); }
        catch(Exception e) { status.setText("Enter a valid package speed."); return; }
        if(target <= 0) { status.setText("Package speed must be greater than zero."); return; }
        runButton.setEnabled(false); status.setText("Testing download, upload and latency…");
        downView.setText("DOWNLOAD\nMeasuring…"); upView.setText("UPLOAD\nMeasuring…");
        pingView.setText("PING\nMeasuring…"); jitterView.setText("JITTER\nMeasuring…");
        lossView.setText("ENDPOINT REACHABILITY\nChecking…");
        pool.execute(() -> {
            double down = testDownload();
            double up = testUpload();
            long[] p = testPing();
            final double d=down, u=up;
            runOnUiThread(() -> {
                downView.setText(String.format(Locale.US,"DOWNLOAD\n%.2f Mbps (%.2f MB/s)", d, d/8.0));
                upView.setText(u >= 0 ? String.format(Locale.US,"UPLOAD\n%.2f Mbps",u) : "UPLOAD\nNot available");
                pingView.setText(p[0] >= 0 ? "PING\n"+p[0]+" ms average" : "PING\nFailed");
                jitterView.setText(p[1] >= 0 ? "JITTER\n"+p[1]+" ms" : "JITTER\nUnavailable");
                lossView.setText("ENDPOINT REACHABILITY\n"+p[2]+"/5 responses");
                double pct = d / target * 100.0;
                status.setText(String.format(Locale.US,"Download is %.1f%% of your %.2f Mbps package. This is a single-server result, not proof of ISP fault.",pct,target));
                saveHistory(d,u,p[0],target);
                runButton.setEnabled(true);
            });
        });
    }

    private double testDownload() {
        HttpURLConnection c=null; long bytes=0, start=System.nanoTime();
        try {
            c=(HttpURLConnection)new URL(downloadUrl).openConnection(); c.setConnectTimeout(12000); c.setReadTimeout(20000);
            c.setRequestProperty("Cache-Control","no-cache"); c.connect();
            InputStream in=c.getInputStream(); byte[] buf=new byte[65536]; int n;
            long deadline=System.nanoTime()+10_000_000_000L;
            while((n=in.read(buf))!=-1 && System.nanoTime()<deadline) bytes+=n;
            in.close();
            double sec=(System.nanoTime()-start)/1e9;
            return sec>0 ? bytes*8.0/sec/1_000_000.0 : -1;
        } catch(Exception e) { return -1; }
        finally { if(c!=null)c.disconnect(); }
    }

    private double testUpload() {
        HttpURLConnection c=null;
        try {
            byte[] data=new byte[5*1024*1024]; new Random(7).nextBytes(data);
            c=(HttpURLConnection)new URL(uploadUrl).openConnection();
            c.setRequestMethod("POST"); c.setDoOutput(true); c.setConnectTimeout(12000); c.setReadTimeout(20000);
            c.setFixedLengthStreamingMode(data.length); c.setRequestProperty("Content-Type","application/octet-stream");
            long start=System.nanoTime();
            OutputStream out=c.getOutputStream(); out.write(data); out.flush(); out.close();
            int code=c.getResponseCode();
            long end=System.nanoTime();
            InputStream response=(code>=400)?c.getErrorStream():c.getInputStream();
            if(response!=null){byte[] b=new byte[1024]; while(response.read(b)!=-1){} response.close();}
            if(code<200 || code>=300) return -1;
            return data.length*8.0/((end-start)/1e9)/1_000_000.0;
        } catch(Exception e) { return -1; }
        finally { if(c!=null)c.disconnect(); }
    }

    private long[] testPing() {
        ArrayList<Long> times=new ArrayList<>(); int ok=0;
        for(int i=0;i<5;i++){
            HttpURLConnection c=null;
            try{
                long s=System.nanoTime(); c=(HttpURLConnection)new URL(latencyUrls[i%latencyUrls.length]).openConnection();
                c.setConnectTimeout(5000); c.setReadTimeout(5000); c.setUseCaches(false);
                int code=c.getResponseCode(); long ms=(System.nanoTime()-s)/1_000_000;
                if(code>=200 && code<500){times.add(ms);ok++;}
            }catch(Exception ignored){} finally{if(c!=null)c.disconnect();}
        }
        if(times.isEmpty()) return new long[]{-1,-1,ok};
        long sum=0; for(long x:times)sum+=x; long avg=sum/times.size();
        long min=Collections.min(times), max=Collections.max(times);
        return new long[]{avg,max-min,ok};
    }

    private void saveHistory(double d,double u,long ping,double target){
        String line=String.format(Locale.US,"%.2f Mbps down | %.2f Mbps up | %d ms ping | target %.1f Mbps",d,u,ping,target);
        SharedPreferences sp=getSharedPreferences("history",0);
        String old=sp.getString("items","");
        String all=line+(old.isEmpty()?"":"\n"+old);
        String[] rows=all.split("\n"); StringBuilder b=new StringBuilder();
        for(int i=0;i<Math.min(5,rows.length);i++){if(i>0)b.append("\n");b.append(rows[i]);}
        sp.edit().putString("items",b.toString()).apply(); historyView.setText(b.toString());
    }
    private void loadHistory(){ historyView.setText(getSharedPreferences("history",0).getString("items","No tests yet.")); }
    @Override protected void onDestroy(){super.onDestroy();pool.shutdownNow();}
}
