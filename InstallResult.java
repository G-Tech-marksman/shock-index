package dev.gtech.shockindex;

import android.app.PendingIntent;
import android.content.*;
import android.content.pm.PackageInstaller;
import android.os.Build;
import android.widget.Toast;
import java.io.*;

public class InstallResult extends BroadcastReceiver {
  static void commit(Context context) throws IOException {
    PackageInstaller manager = context.getPackageManager().getPackageInstaller();
    PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(
        PackageInstaller.SessionParams.MODE_FULL_INSTALL);
    params.setAppPackageName(context.getPackageName());
    if (Build.VERSION.SDK_INT >= 31)
      params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
    int id = manager.createSession(params);
    boolean committed = false;
    try (PackageInstaller.Session session = manager.openSession(id)) {
      File file = UpdateProvider.verified(context);
      try (InputStream in = new FileInputStream(file);
          OutputStream out = session.openWrite("base.apk", 0, file.length())) {
        Updater.copy(in, out);
        session.fsync(out);
      }
      int flags = PendingIntent.FLAG_UPDATE_CURRENT;
      if (Build.VERSION.SDK_INT >= 31) flags |= PendingIntent.FLAG_MUTABLE;
      PendingIntent callback = PendingIntent.getBroadcast(context,id,
          new Intent(context, InstallResult.class),flags);
      session.commit(callback.getIntentSender());
      committed = true;
    } finally {
      if (!committed) manager.abandonSession(id);
    }
  }

  public void onReceive(Context context, Intent event) {
    int status = event.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
    if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
      Intent prompt = event.getParcelableExtra(Intent.EXTRA_INTENT);
      if (prompt != null) {
        try {
          context.startActivity(prompt.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
          return;
        } catch (RuntimeException ignored) {}
      }
    }
    if (status == PackageInstaller.STATUS_SUCCESS) {
      UpdateProvider.verified(context).delete();
      return;
    }
    Toast.makeText(context,"Update did not finish. Retry from Updates.",Toast.LENGTH_LONG).show();
  }
}
