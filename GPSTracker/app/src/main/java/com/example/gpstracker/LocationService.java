package com.example.gpstracker;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Build;
import android.os.IBinder;
import android.os.Looper;
import android.telephony.SmsManager;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

public class LocationService extends Service {

    private FusedLocationProviderClient fusedLocationClient;
    private String phoneNumber;
    private static final String TAG = "LocationService";

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        phoneNumber = intent.getStringExtra("phoneNumber");
        Log.d(TAG, "Service started for phone: " + phoneNumber);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        createNotificationChannel();
        Notification notification = new NotificationCompat.Builder(this, "gps_channel")
                .setContentTitle("GPS Tracker")
                .setContentText("Fetching location...")
                .setSmallIcon(R.mipmap.gpstrackerlogo)
                .build();
        startForeground(1, notification);
        Log.d(TAG, "Foreground notification started");

        LocationRequest request = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000)
                .setMinUpdateIntervalMillis(1000)
                .setMaxUpdateDelayMillis(2000)
                .setMaxUpdates(1)
                .build();

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED) {

            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                    .addOnSuccessListener(location -> {
                        if (location != null) {
                            Log.d(TAG, "Location fetched via getCurrentLocation");
                            sendLocationSms(location);
                        } else {
                            Log.d(TAG, "getCurrentLocation returned null, requesting updates");
                            fusedLocationClient.requestLocationUpdates(request, new LocationCallback() {
                                @Override
                                public void onLocationResult(LocationResult result) {
                                    if (result != null && !result.getLocations().isEmpty()) {
                                        Log.d(TAG, "Location fetched via requestLocationUpdates");
                                        sendLocationSms(result.getLastLocation());
                                        fusedLocationClient.removeLocationUpdates(this);
                                        stopSelf();
                                    } else {
                                        Log.d(TAG, "LocationResult empty");
                                    }
                                }
                            }, Looper.getMainLooper());
                        }
                    });
        } else {
            Log.d(TAG, "Location permission not granted");
        }

        return START_NOT_STICKY;
    }

    private void sendLocationSms(Location loc) {
        double lat = loc.getLatitude();
        double lon = loc.getLongitude();
        Log.d(TAG, "Sending SMS: Latitude=" + lat + " Longitude=" + lon + " to " + phoneNumber);

        SmsManager smsManager = SmsManager.getDefault();
        smsManager.sendTextMessage(phoneNumber, null,
                "https://www.google.com/maps?q=" + lat + "," + lon,
                null, null);

        stopSelf();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    "gps_channel",
                    "GPS Tracker",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
