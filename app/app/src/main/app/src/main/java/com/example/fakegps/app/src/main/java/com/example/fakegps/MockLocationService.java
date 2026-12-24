package com.example.fakegps;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.location.Criteria;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.SystemClock;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

public class MockLocationService extends Service {

    public static final String CHANNEL_ID = "fake_gps_channel";
    private static final String PROVIDER = LocationManager.GPS_PROVIDER;

    private LocationManager locationManager;
    private final Handler handler = new Handler();
    private double lat = 0, lng = 0;

    @Override
    public void onCreate() {
        super.onCreate();
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);

        try {
            locationManager.removeTestProvider(PROVIDER);
        } catch (Exception ignored) {}

        try {
            locationManager.addTestProvider(PROVIDER,
                    false, false, false, false,
                    true, true, true,
                    Criteria.POWER_LOW, Criteria.ACCURACY_FINE);
            locationManager.setTestProviderEnabled(PROVIDER, true);
        } catch (SecurityException e) {
            // لم يتم تفعيل التطبيق كنطاق موقع وهمي
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null) {
            lat = intent.getDoubleExtra("lat", 0);
            lng = intent.getDoubleExtra("lng", 0);
        }

        Notification notif = createNotification();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(1, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
        } else {
            startForeground(1, notif);
        }

        startMocking();
        return START_STICKY;
    }

    private void startMocking() {
        handler.post(new Runnable() {
            @Override
            public void run() {
                setMockLocation();
                handler.postDelayed(this, 1000);
            }
        });
    }

    private void setMockLocation() {
        try {
            Location loc = new Location(PROVIDER);
            loc.setLatitude(lat);
            loc.setLongitude(lng);
            loc.setAltitude(100);
            loc.setAccuracy(5f);
            loc.setTime(System.currentTimeMillis());
            loc.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                loc.setVerticalAccuracyMeters(1f);
                loc.setSpeedAccuracyMetersPerSecond(1f);
                loc.setBearingAccuracyDegrees(1f);
            }
            locationManager.setTestProviderLocation(PROVIDER, loc);
        } catch (SecurityException ignored) {}
    }

    private Notification createNotification() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "الموقع الوهمي", NotificationManager.IMPORTANCE_LOW);
            nm.createNotificationChannel(ch);
        }
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("الموقع الوهمي نشط")
                .setContentText("Lat: " + lat + "  Lng: " + lng)
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setOngoing(true)
                .build();
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        try {
            locationManager.removeTestProvider(PROVIDER);
        } catch (Exception ignored) {}
        super.onDestroy();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
