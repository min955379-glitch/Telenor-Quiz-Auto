package com.ibrahim.privatednstoggle;

import android.appwidget.AppWidgetManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

/** Refreshes Private DNS widgets and latency probe after MBs + DNS Collect updates.
 *  Standalone PrivateDNSToggle updater logic is intentionally omitted; updates are
 *  managed exclusively by com.ibrahim.telenorquizauto. */
public class PackageReplacedReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null
                || !Intent.ACTION_MY_PACKAGE_REPLACED.equals(intent.getAction())) {
            return;
        }
        try {
            DnsWidget.updateAll(context);
        } catch (Exception ignored) {}
        try {
            AppWidgetManager mgr = AppWidgetManager.getInstance(context);
            int[] ids = mgr.getAppWidgetIds(new ComponentName(context, SmallDnsWidget.class));
            if (ids != null && ids.length > 0) {
                new SmallDnsWidget().onUpdate(context, mgr, ids);
            }
        } catch (Exception ignored) {}
        try {
            LatencyStore.request(context, false);
        } catch (Exception ignored) {}
    }
}
