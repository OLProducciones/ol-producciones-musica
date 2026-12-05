package com.olproducciones.musica;
import android.app.*; import android.content.Intent; import android.os.*;
public class KeepAliveService extends Service {
  @Override public IBinder onBind(Intent i) { return null; }
  @Override public int onStartCommand(Intent i, int f, int id) {
    NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
    if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(new NotificationChannel("play", "Reproducción", NotificationManager.IMPORTANCE_LOW));
    Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, "play") : new Notification.Builder(this);
    b.setContentTitle("OL Producciones música").setContentText("Reproduciendo. Toca para abrir la app.").setSmallIcon(android.R.drawable.ic_media_play)
     .setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE));
    startForeground(1, b.build());
    return START_STICKY;
  }
}
