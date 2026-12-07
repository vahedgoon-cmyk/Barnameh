package ir.roozman.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import java.util.Calendar;
import java.util.Map;

public class ReminderReceiver extends BroadcastReceiver {
  static final String CHANNEL = "roozman_reminders";
  static void createChannel(Context c) {
    if (Build.VERSION.SDK_INT >= 26) {
      NotificationChannel ch = new NotificationChannel(CHANNEL, "یادآوری‌های برنامه روز من", NotificationManager.IMPORTANCE_HIGH);
      ch.setDescription("یادآوری فعالیت‌های برنامه روز من");
      ((NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE)).createNotificationChannel(ch);
    }
  }
  static SharedPreferences prefs(Context c) { return c.getSharedPreferences("roozman_reminders", Context.MODE_PRIVATE); }
  static void store(Context c, String id, String title, long at, String repeat) {
    Calendar cal = Calendar.getInstance(); cal.setTimeInMillis(at);
    prefs(c).edit().putString("r_"+id, title+"|"+repeat+"|"+cal.get(Calendar.HOUR_OF_DAY)+"|"+cal.get(Calendar.MINUTE)).apply();
  }
  static PendingIntent pending(Context c, String id, String title, String repeat) {
    Intent i = new Intent(c, ReminderReceiver.class).setAction("ir.roozman.app.REMIND."+id).putExtra("id", id).putExtra("title", title).putExtra("repeat", repeat);
    return PendingIntent.getBroadcast(c, id.hashCode(), i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
  }
  static void schedule(Context c, String id, String title, long at, String repeat) {
    AlarmManager am = (AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
    if (am != null) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, Math.max(at, System.currentTimeMillis()+3000), pending(c,id,title,repeat));
  }
  static void cancel(Context c, String id) {
    String raw = prefs(c).getString("r_"+id, null);
    if (raw != null) { String[] p=raw.split("\\|",4); AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE); if(am!=null) am.cancel(pending(c,id,p[0],p[1])); }
    prefs(c).edit().remove("r_"+id).apply();
  }
  @Override public void onReceive(Context c, Intent intent) {
    String id=intent.getStringExtra("id"), title=intent.getStringExtra("title"), repeat=intent.getStringExtra("repeat");
    if ("BOOT_COMPLETED".equals(intent.getAction())) { restore(c); return; }
    if (id==null || title==null) return;
    createChannel(c);
    Intent open=new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
    PendingIntent tap=PendingIntent.getActivity(c,id.hashCode(),open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,CHANNEL):new Notification.Builder(c);
    b.setSmallIcon(c.getApplicationInfo().icon).setContentTitle("یادآوری برنامه روز من").setContentText(title).setAutoCancel(true).setContentIntent(tap).setPriority(Notification.PRIORITY_HIGH);
    ((NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(id.hashCode(),b.build());
    if (repeat!=null && !"once".equals(repeat)) {
      String raw=prefs(c).getString("r_"+id,null); if(raw==null)return;
      String[] p=raw.split("\\|",4); if(p.length<4)return;
      int hour=Integer.parseInt(p[2]), minute=Integer.parseInt(p[3]);
      Calendar next=Calendar.getInstance(); next.set(Calendar.SECOND,0); next.set(Calendar.MILLISECOND,0); next.set(Calendar.HOUR_OF_DAY,hour); next.set(Calendar.MINUTE,minute);
      if(!next.after(Calendar.getInstance())) next.add(Calendar.DAY_OF_MONTH,1);
      if(!"daily".equals(repeat)) {
        String[] days=repeat.split(",");
        for(int n=0;n<8;n++) { int jsDay=(next.get(Calendar.DAY_OF_WEEK)+6)%7; boolean ok=false; for(String d:days) if(d.equals(String.valueOf(jsDay))) ok=true; if(ok)break; next.add(Calendar.DAY_OF_MONTH,1); }
      }
      schedule(c,id,title,next.getTimeInMillis(),repeat);
    }
  }
  static void restore(Context c) {
    for(Map.Entry<String,?> e:prefs(c).getAll().entrySet()) if(e.getKey().startsWith("r_") && e.getValue() instanceof String) {
      String id=e.getKey().substring(2); String[] p=((String)e.getValue()).split("\\|",4); if(p.length<4)continue;
      String repeat=p[1]; Calendar next=Calendar.getInstance(); next.set(Calendar.SECOND,0); next.set(Calendar.MILLISECOND,0); next.set(Calendar.HOUR_OF_DAY,Integer.parseInt(p[2])); next.set(Calendar.MINUTE,Integer.parseInt(p[3]));
      if(!next.after(Calendar.getInstance()))next.add(Calendar.DAY_OF_MONTH,1);
      if(!"daily".equals(repeat)&&!"once".equals(repeat)){String[] days=repeat.split(",");for(int n=0;n<8;n++){int jsDay=(next.get(Calendar.DAY_OF_WEEK)+6)%7;boolean ok=false;for(String d:days)if(d.equals(String.valueOf(jsDay)))ok=true;if(ok)break;next.add(Calendar.DAY_OF_MONTH,1);}}
      if("once".equals(repeat)){prefs(c).edit().remove(e.getKey()).apply();continue;}
      schedule(c,id,p[0],next.getTimeInMillis(),repeat);
    }
  }
}
