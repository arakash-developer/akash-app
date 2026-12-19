package com.akash.com;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import android.support.v4.media.session.MediaSessionCompat;
import android.support.v4.media.session.PlaybackStateCompat;

import androidx.core.app.NotificationCompat;
import androidx.media.VolumeProviderCompat;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Holds an active MediaSession with a remote VolumeProvider so the phone's hardware volume
 * buttons raise/lower the PC's volume -- even while Akash is backgrounded -- for as long as
 * Akash stays the most-recently-active media session (the same mechanism Chromecast and
 * music apps use for hardware-button volume control without playing local audio).
 */
public class VolumeRemoteService extends Service {
    private static final String CHANNEL_ID = "akash_volume";
    private static final int NOTIF_ID = 1;
    private static final int STEP = 5; // percent per hardware button press

    private MediaSessionCompat session;
    private VolumeProviderCompat provider;
    private final ExecutorService io = Executors.newSingleThreadExecutor();

    @Override
    public void onCreate() {
        super.onCreate();
        startForeground(NOTIF_ID, buildNotification());

        session = new MediaSessionCompat(this, "AkashVolume");
        provider = new VolumeProviderCompat(VolumeProviderCompat.VOLUME_CONTROL_RELATIVE, 100, 50) {
            @Override
            public void onAdjustVolume(int direction) {
                if (direction == 0) return;
                int nv = clamp(getCurrentVolume() + direction * STEP, 0, 100);
                setCurrentVolume(nv);
                sendAdjust(direction * STEP);
            }
        };
        session.setPlaybackToRemote(provider);
        session.setPlaybackState(new PlaybackStateCompat.Builder()
                .setState(PlaybackStateCompat.STATE_PLAYING, 0, 1f)
                .setActions(PlaybackStateCompat.ACTION_PLAY_PAUSE)
                .build());
        session.setActive(true);

        io.execute(this::syncVolume);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        // App swiped away from recents: stop claiming the hardware volume buttons
        stopSelf();
    }

    @Override
    public void onDestroy() {
        if (session != null) { session.setActive(false); session.release(); }
        io.shutdownNow();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }

    // ------------------------------------------------------------------ PC volume

    private void syncVolume() {
        String[] sk = link();
        if (sk == null) return;
        try {
            StringBuilder sb = new StringBuilder();
            HttpURLConnection c = (HttpURLConnection) new URL(sk[0] + "/audio?key=" + sk[1]).openConnection();
            c.setConnectTimeout(5000);
            try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) sb.append(line);
            }
            int vol = new JSONObject(sb.toString()).optInt("volume", 50);
            if (provider != null) provider.setCurrentVolume(vol);
        } catch (Exception ignored) { }
    }

    private void sendAdjust(int delta) {
        io.execute(() -> {
            String[] sk = link();
            if (sk == null) return;
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(sk[0] + "/audio?key=" + sk[1] + "&adjust=" + delta).openConnection();
                c.setConnectTimeout(4000);
                c.getResponseCode();
            } catch (Exception ignored) { }
        });
    }

    /** {server origin, key} parsed from the saved pc_link, or null if not paired yet. */
    private String[] link() {
        SharedPreferences prefs = getSharedPreferences("akash", MODE_PRIVATE);
        String saved = prefs.getString("pc_link", null);
        if (saved == null) return null;
        Uri u = Uri.parse(saved);
        String key = u.getQueryParameter("key");
        if (key == null) return null;
        return new String[]{u.getScheme() + "://" + u.getEncodedAuthority(), key};
    }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }

    // ------------------------------------------------------------------ notification

    private Notification buildNotification() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm.getNotificationChannel(CHANNEL_ID) == null) {
            NotificationChannel ch = new NotificationChannel(CHANNEL_ID, "PC volume control", NotificationManager.IMPORTANCE_MIN);
            ch.setDescription("Volume buttons control the PC while Akash is running");
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Akash")
                .setContentText("Volume buttons control the PC")
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .setOngoing(true)
                .setContentIntent(pi)
                .build();
    }
}
