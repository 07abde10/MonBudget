package com.example.monbudget;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

// receives the budget alert (sent by AlerteBudget) and shows a notification
public class BudgetAlertReceiver extends BroadcastReceiver {

    private static final String CANAL_ID = "alertes_budget";

    @Override
    public void onReceive(Context context, Intent intent) {
        String titre = intent.getStringExtra("titre");
        String message = intent.getStringExtra("message");
        if (titre == null) {
            return;
        }

        // Android 13+: no notification if the user refused the permission
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        // Android 8+: a notification needs a channel
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel canal = new NotificationChannel(CANAL_ID,
                    context.getString(R.string.notif_canal), NotificationManager.IMPORTANCE_DEFAULT);
            manager.createNotificationChannel(canal);
        }

        // tap on the notification = open the Budgets screen
        Intent ouvrir = new Intent(context, BudgetsActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(context, 0, ouvrir,
                PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CANAL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(titre)
                .setContentText(message)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        manager.notify(titre.hashCode(), builder.build());
    }
}
