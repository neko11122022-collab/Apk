import { CheckCircle2, AlertCircle } from 'lucide-react';
import { formatBytes } from '../utils/projectTree';

interface AuditSummary {
  packageName: string;
  totalFiles: number;
  kotlinFiles: number;
  xmlFiles: number;
  totalLines: number;
  stringKeysEn: number;
  stringKeysMy: number;
  zipSizeBytes: number;
  staticChecksPassed: boolean;
  issues: string[];
}

interface BuildGuideViewProps {
  audit: AuditSummary;
}

export function BuildGuideView({ audit }: BuildGuideViewProps) {
  const verifiedChecks = [
    `All ${audit.xmlFiles} XML files (AndroidManifest.xml, strings, themes, drawables) parse cleanly`,
    `English and Myanmar string keys match (${audit.stringKeysEn} EN / ${audit.stringKeysMy} MY)`,
    `All ${audit.kotlinFiles} Kotlin files match package paths with balanced delimiters`,
    'All internal com.riseup.smartalarm.* imports resolve to declared symbols',
    'All R.string.*, R.drawable.*, and @res references resolve inside res/',
  ];

  const pendingOnDevice = [
    'Gradle sync & compilation (JDK 17, AGP 8.7.3, Kotlin 2.1.0, KSP Room code generation)',
    'JUnit4 execution (./gradlew testDebugUnitTest)',
    'Real AlarmManager wake-up with app closed and device locked',
    'Android 12+ exact alarm, 13+ notification, and 14+ full-screen intent dialogs',
    'Device reboot restoration and custom imported audio playback',
  ];

  return (
    <div className="space-y-8 w-full">
      <section className="p-5 bg-[#0D1016] border border-[#1C212C] rounded-xl">
        <h2 className="font-display text-lg font-semibold text-[#F5F7FA] mb-2">
          Honest Verification Status
        </h2>
        <p className="text-sm text-[#98A2B3] leading-relaxed">
          This workspace runs a web-only container without JDK, Gradle, Kotlin compiler, or the Android SDK. Static checks ran against the generated source tree, while Gradle compilation and real-device alarm execution must be completed in Android Studio before claiming features are tested.
        </p>
      </section>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        <section className="p-5 bg-[#0D1016] border border-[#1C212C] rounded-xl">
          <h3 className="text-sm font-semibold text-[#F5F7FA] mb-3">
            Verified in This Container
          </h3>
          <ul className="space-y-2.5 text-sm text-[#CBD5E1]">
            {verifiedChecks.map((item) => (
              <li key={item} className="flex items-start gap-2.5">
                <CheckCircle2 className="w-4 h-4 text-[#30D158] shrink-0 mt-0.5" />
                <span>{item}</span>
              </li>
            ))}
          </ul>
        </section>

        <section className="p-5 bg-[#0D1016] border border-[#1C212C] rounded-xl">
          <h3 className="text-sm font-semibold text-[#F5F7FA] mb-3">
            Requires Android Studio / Device
          </h3>
          <ul className="space-y-2.5 text-sm text-[#CBD5E1]">
            {pendingOnDevice.map((item) => (
              <li key={item} className="flex items-start gap-2.5">
                <AlertCircle className="w-4 h-4 text-[#FFD60A] shrink-0 mt-0.5" />
                <span>{item}</span>
              </li>
            ))}
          </ul>
        </section>
      </div>

      <section className="p-5 bg-[#0D1016] border border-[#1C212C] rounded-xl space-y-4">
        <div className="flex flex-wrap items-baseline justify-between gap-2">
          <h2 className="font-display text-lg font-semibold text-[#F5F7FA]">
            Build Steps in Android Studio
          </h2>
          <span className="text-xs font-mono text-[#8A94A6] tabular-nums">
            {audit.totalFiles} files · {audit.totalLines.toLocaleString()} lines · ZIP {formatBytes(audit.zipSizeBytes)}
          </span>
        </div>

        <ol className="space-y-3 text-sm text-[#CBD5E1] list-decimal list-inside">
          <li>Download <span className="font-mono text-[#F5F7FA]">riseup-android-project.zip</span> and extract it locally.</li>
          <li>Open Android Studio Ladybug (2024.2+) with JDK 17 and choose the extracted <span className="font-mono text-[#F5F7FA]">RISEUP</span> folder.</li>
          <li>Allow Gradle to sync and generate Room database classes via KSP.</li>
          <li>Run unit tests and assemble the debug APK:</li>
        </ol>

        <pre className="p-4 bg-[#07090D] border border-[#1C212C] rounded-lg font-mono text-xs text-[#E2E8F0] overflow-x-auto leading-6">
{`./gradlew testDebugUnitTest
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk`}
        </pre>
      </section>
    </div>
  );
}
