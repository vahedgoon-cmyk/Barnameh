package ir.roozman.app;

import android.content.Context;
import android.content.Intent;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.os.Build;
import android.webkit.JavascriptInterface;

public class ReminderBridge {
  private final Context context;
  ReminderBridge(Context c) { context = c; }
  @JavascriptInterface public void requestPermission() {
    if (context instanceof MainActivity) ((MainActivity)context).askNotificationPermission();
    else context.startActivity(new Intent(context, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
  }
  @JavascriptInterface public void schedule(String id, String title, long triggerAt, String repeat) {
    ReminderReceiver.store(context, id, title, triggerAt, repeat);
    ReminderReceiver.schedule(context, id, title, triggerAt, repeat);
  }
  @JavascriptInterface public void cancel(String id) { ReminderReceiver.cancel(context, id); }
}
