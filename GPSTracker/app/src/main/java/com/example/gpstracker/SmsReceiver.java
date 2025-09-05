package com.example.gpstracker;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.telephony.SmsMessage;
import android.util.Log;

public class SmsReceiver extends BroadcastReceiver {
    private final String SECURITY_KEY = "get loc";
    private static final String TAG = "SmsReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        Log.d(TAG, "onReceive called");

        Bundle bundle = intent.getExtras();
        if (bundle != null) {
            Object[] pdus = (Object[]) bundle.get("pdus");
            String format = bundle.getString("format");

            if (pdus != null) {
                for (Object pdu : pdus) {
                    SmsMessage message;
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        message = SmsMessage.createFromPdu((byte[]) pdu, format);
                    } else {
                        message = SmsMessage.createFromPdu((byte[]) pdu);
                    }

                    String sender = message.getOriginatingAddress();
                    String body = message.getMessageBody().trim();

                    Log.d(TAG, "SMS received from: " + sender + ", body: " + body);

                    if (body.equalsIgnoreCase(SECURITY_KEY) && sender != null) {
                        Log.d(TAG, "Security key matched, starting LocationService");

                        Intent serviceIntent = new Intent(context, LocationService.class);
                        serviceIntent.putExtra("phoneNumber", sender);

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            context.startForegroundService(serviceIntent);
                        } else {
                            context.startService(serviceIntent);
                        }
                    }
                }
            } else {
                Log.d(TAG, "No PDUs found in SMS bundle");
            }
        } else {
            Log.d(TAG, "SMS bundle is null");
        }
    }
}
