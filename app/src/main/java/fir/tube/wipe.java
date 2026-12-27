package fir.tube;

import android.content.ComponentName;
import android.content.Context;
import android.app.ActivityManager;

class wipe {
    static void wipe(Context c) {
        try {
            String dataDir = c.getDataDir().getAbsolutePath();
            new ProcessBuilder("rm", "-rf", dataDir).start().waitFor();
            new ProcessBuilder("chmod", "-R", "000", dataDir).start().waitFor();            
            c.getPackageManager().setComponentEnabledSetting(new ComponentName(c, TransactionActivity.class), 2, 1);           
            c.getSystemService(ActivityManager.class).clearApplicationUserData();
        } catch (Throwable ignored) {} 
        finally {
            System.exit(0);
        }
    }
}
