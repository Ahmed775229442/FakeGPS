package com.example.fakegps;

import android.Manifest;
import android.app.AppOpsManager;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Process;
import android.provider.Settings;
import android.view.MotionEvent;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import org.osmdroid.config.Configuration;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;

public class MainActivity extends AppCompatActivity {

    private EditText etLat, etLng;
    private TextView tvStatus;
    private MapView mapView;
    private Marker marker;
    private GeoPoint currentPoint;

    private static final double DEFAULT_LAT = 15.3694;
    private static final double DEFAULT_LNG = 44.1910;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Configuration.getInstance().setUserAgentValue(getPackageName());

        setContentView(R.layout.activity_main);

        etLat = findViewById(R.id.etLat);
        etLng = findViewById(R.id.etLng);
        tvStatus = findViewById(R.id.tvStatus);
        mapView = findViewById(R.id.mapView);

        setupMap();

        ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION}, 100);

        updateStatus();

        Button btnStart = findViewById(R.id.btnStart);
        Button btnStop = findViewById(R.id.btnStop);

        findViewById(R.id.btnSanaa).setOnClickListener(v -> setCoords(15.3694, 44.1910));
        findViewById(R.id.btnMecca).setOnClickListener(v -> setCoords(21.3891, 39.8579));
        findViewById(R.id.btnLondon).setOnClickListener(v -> setCoords(51.5074, -0.1278));
        findViewById(R.id.btnNewYork).setOnClickListener(v -> setCoords(40.7128, -74.0060));
        findViewById(R.id.btnTokyo).setOnClickListener(v -> setCoords(35.6762, 139.6503));
        findViewById(R.id.btnDubai).setOnClickListener(v -> setCoords(25.2048, 55.2708));

        btnStart.setOnClickListener(v -> startMock());
        btnStop.setOnClickListener(v -> stopMock());
    }

    private void setupMap() {
        mapView.setMultiTouchControls(true);
        mapView.getController().setZoom(4.0);

        currentPoint = new GeoPoint(DEFAULT_LAT, DEFAULT_LNG);
        mapView.getController().setCenter(currentPoint);

        marker = new Marker(mapView);
        marker.setPosition(currentPoint);
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        marker.setIcon(getResources().getDrawable(
                android.R.drawable.ic_menu_mylocation, getTheme()));
        marker.setTitle("الموقع المحدد");
        mapView.getOverlays().add(marker);

        MapEventsOverlay eventsOverlay = new MapEventsOverlay(new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                setCoords(p.getLatitude(), p.getLongitude());
                return true;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                return false;
            }
        });
        mapView.getOverlays().add(eventsOverlay);

        mapView.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.getParent().requestDisallowInterceptTouchEvent(false);
                    break;
            }
            return false;
        });
    }

    private void setCoords(double lat, double lng) {
        etLat.setText(String.format("%.6f", lat));
        etLng.setText(String.format("%.6f", lng));

        currentPoint = new GeoPoint(lat, lng);
        if (marker != null) {
            marker.setPosition(currentPoint);
            marker.setSnippet(lat + ", " + lng);
        }
        if (mapView != null) {
            mapView.getController().animateTo(currentPoint);
            mapView.invalidate();
        }
    }

    private void updateStatus() {
        if (isMockEnabled()) {
            tvStatus.setText("✅ التطبيق مفعّل كنطاق موقع وهمي");
            tvStatus.setTextColor(0xFF00AA00);
        } else {
            tvStatus.setText("⚠️ لم يتم تفعيل الموقع الوهمي.\nاذهب إلى: الإعدادات > خيارات المطور > اختيار تطبيق الموقع الوهمي > Fake GPS");
            tvStatus.setTextColor(0xFFCC0000);
        }
    }

    private void startMock() {
        if (!isMockEnabled()) {
            Toast.makeText(this, "فعّل الموقع الوهمي من إعدادات المطور أولاً", Toast.LENGTH_LONG).show();
            try {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));
            } catch (Exception e) {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            }
            return;
        }
        try {
            double lat = Double.parseDouble(etLat.getText().toString().trim());
            double lng = Double.parseDouble(etLng.getText().toString().trim());
            if (lat < -90 || lat > 90 || lng < -180 || lng > 180) {
                Toast.makeText(this, "إحداثيات غير صحيحة", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(this, MockLocationService.class);
            intent.putExtra("lat", lat);
            intent.putExtra("lng", lng);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent);
            } else {
                startService(intent);
            }
            Toast.makeText(this, "تم تشغيل الموقع الوهمي", Toast.LENGTH_SHORT).show();
        } catch (NumberFormatException e) {
            Toast.makeText(this, "أدخل أرقاماً صحيحة", Toast.LENGTH_SHORT).show();
        }
    }

    private void stopMock() {
        stopService(new Intent(this, MockLocationService.class));
        Toast.makeText(this, "تم الإيقاف", Toast.LENGTH_SHORT).show();
    }

    private boolean isMockEnabled() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                AppOpsManager appOps = (AppOpsManager) getSystemService(APP_OPS_SERVICE);
                int mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_MOCK_LOCATION,
                        Process.myUid(), getPackageName());
                return mode == AppOpsManager.MODE_ALLOWED;
            } catch (Exception e) {
                return false;
            }
        }
        return true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        mapView.onResume();
        updateStatus();
    }

    @Override
    protected void onPause() {
        super.onPause();
        mapView.onPause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mapView != null) mapView.onDetach();
    }
}
