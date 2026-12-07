package com.acasia.calls;
import android.content.Context;
import android.content.pm.PackageManager;
final class PermissionManager {
    static boolean has(Context c, String permission) { return c.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED; }
}
