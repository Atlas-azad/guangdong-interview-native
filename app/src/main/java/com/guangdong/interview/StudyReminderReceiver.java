package com.guangdong.interview;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class StudyReminderReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (!StudyPlan.reminderEnabled(context)) return;
        StudyPlan.showReminderNotification(context);
        StudyPlan.scheduleNextReminder(context);
    }
}