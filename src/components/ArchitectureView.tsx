export function ArchitectureView() {
  const permissions = [
    {
      name: 'SCHEDULE_EXACT_ALARM / USE_EXACT_ALARM',
      api: 'Android 12+ (API 31+)',
      purpose: 'Schedules AlarmManager.setAlarmClock() so alarms ring on the exact second even during Doze mode.',
      fallback: 'Falls back to setAndAllowWhileIdle() and surfaces an Allow action in Settings.',
    },
    {
      name: 'POST_NOTIFICATIONS',
      api: 'Android 13+ (API 33+)',
      purpose: 'Shows high-priority alarm alerts with Snooze/Dismiss controls, motivational quotes, and routine reminders.',
      fallback: 'Foreground audio service runs where allowed; Settings displays a live permission prompt.',
    },
    {
      name: 'USE_FULL_SCREEN_INTENT',
      api: 'Android 14+ (API 34+)',
      purpose: 'Launches AlarmActivity directly over the lock screen when an alarm triggers.',
      fallback: 'Notification remains visible with Snooze and Dismiss actions.',
    },
    {
      name: 'REQUEST_IGNORE_BATTERY_OPTIMIZATIONS',
      api: 'Optional (All APIs)',
      purpose: 'Reduces aggressive OEM background killing on Xiaomi, Oppo, Vivo, and Samsung devices.',
      fallback: 'AlarmClockInfo remains prioritized on stock Android; Settings links straight to Battery options.',
    },
    {
      name: 'RECEIVE_BOOT_COMPLETED',
      api: 'Install-time (Normal)',
      purpose: 'Restores all enabled alarms and routine reminders after device reboot or app update.',
      fallback: 'Granted automatically by Android.',
    },
    {
      name: 'FOREGROUND_SERVICE_MEDIA_PLAYBACK',
      api: 'Install-time (Normal)',
      purpose: 'Keeps alarm audio and vibration active while the app is closed or screen is off.',
      fallback: 'Granted automatically by Android.',
    },
  ];

  const tables = [
    { name: 'alarms', columns: 'id, hour, minute, label, repeatDaysBitmask, isEnabled, vibrate, snoozeMinutes, soundUri, soundName, motivationQuoteId, nextTriggerMillis, createdAt' },
    { name: 'motivation_quotes', columns: 'id, text, author, language (en/my/custom), isCustom, isFavorite, createdAt' },
    { name: 'routine_tasks', columns: 'id, title, reminderEnabled, reminderHour, reminderMinute, sortOrder, createdAt' },
    { name: 'routine_completions', columns: 'taskId, dateIso (YYYY-MM-DD), completedAt' },
    { name: 'sound_items', columns: 'uri (PK), title, subtitle, isBuiltIn, addedAt' },
  ];

  const engineSteps = [
    { step: '01', title: 'Schedule', detail: 'AlarmScheduleCalculator computes exact next epoch millis using ZoneId rules for repeating weekdays and DST transitions.' },
    { step: '02', title: 'Register', detail: 'AlarmScheduler registers PendingIntent via AlarmManager.setAlarmClock(), or setAndAllowWhileIdle() if exact permission is off.' },
    { step: '03', title: 'Wake & Ring', detail: 'AlarmReceiver acquires WakeLock, starts AlarmForegroundService (mediaPlayback), plays USAGE_ALARM audio, loops vibration, and posts full-screen intent.' },
    { step: '04', title: 'Survive Reboot & Timezone Changes', detail: 'BootReceiver and TimeChangeReceiver reschedule all enabled alarms from Room on BOOT_COMPLETED, TIMEZONE_CHANGED, TIME_SET, and permission changes.' },
  ];

  return (
    <div className="space-y-8 w-full">
      <section>
        <h2 className="font-display text-xl font-semibold text-[#F5F7FA] mb-1">
          Alarm Engine Lifecycle
        </h2>
        <p className="text-sm text-[#8A94A6] mb-4">
          How the native Android Kotlin code in com.riseup.smartalarm guarantees alarm scheduling across Doze, lock screens, reboots, and timezone shifts.
        </p>
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {engineSteps.map((item) => (
            <div
              key={item.step}
              className="p-5 bg-[#0D1016] border border-[#1C212C] rounded-xl"
            >
              <div className="text-xs font-mono text-[#0A84FF] tabular-nums mb-1">
                {item.step}
              </div>
              <div className="text-sm font-semibold text-[#F5F7FA] mb-1.5">
                {item.title}
              </div>
              <p className="text-sm text-[#98A2B3] leading-relaxed">
                {item.detail}
              </p>
            </div>
          ))}
        </div>
      </section>

      <section>
        <h2 className="font-display text-xl font-semibold text-[#F5F7FA] mb-1">
          Required Android Permissions
        </h2>
        <p className="text-sm text-[#8A94A6] mb-4">
          User-facing approvals required on modern Android releases and how RISEUP handles denial gracefully.
        </p>
        <div className="border border-[#1C212C] rounded-xl overflow-hidden bg-[#0D1016]">
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse text-sm">
              <thead>
                <tr className="border-b border-[#1C212C] text-xs text-[#8A94A6]">
                  <th className="py-3 px-4 font-medium">Permission</th>
                  <th className="py-3 px-4 font-medium whitespace-nowrap">Version</th>
                  <th className="py-3 px-4 font-medium">Purpose</th>
                  <th className="py-3 px-4 font-medium">If Denied</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#171C26]">
                {permissions.map((perm) => (
                  <tr key={perm.name} className="align-top">
                    <td className="py-3.5 px-4 font-mono text-xs text-[#F5F7FA]">
                      {perm.name}
                    </td>
                    <td className="py-3.5 px-4 text-xs text-[#98A2B3] whitespace-nowrap">
                      {perm.api}
                    </td>
                    <td className="py-3.5 px-4 text-[#CBD5E1]">{perm.purpose}</td>
                    <td className="py-3.5 px-4 text-[#98A2B3]">{perm.fallback}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </section>

      <section>
        <h2 className="font-display text-xl font-semibold text-[#F5F7FA] mb-1">
          Local Persistence Schema (Room + DataStore)
        </h2>
        <p className="text-sm text-[#8A94A6] mb-4">
          All user data stays locally on the device in riseup_smart_alarm.db and riseup_settings DataStore.
        </p>
        <div className="border border-[#1C212C] rounded-xl overflow-hidden bg-[#0D1016]">
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse text-sm">
              <thead>
                <tr className="border-b border-[#1C212C] text-xs text-[#8A94A6]">
                  <th className="py-3 px-4 font-medium">Table</th>
                  <th className="py-3 px-4 font-medium">Columns</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#171C26]">
                {tables.map((t) => (
                  <tr key={t.name}>
                    <td className="py-3 px-4 font-mono text-xs text-[#0A84FF] whitespace-nowrap">
                      {t.name}
                    </td>
                    <td className="py-3 px-4 font-mono text-xs text-[#CBD5E1]">
                      {t.columns}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </section>
    </div>
  );
}
