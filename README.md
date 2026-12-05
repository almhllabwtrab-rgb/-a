# مكتب المحاماة – Law Firm & Case Management (Android)

Kotlin • Jetpack Compose • MVVM • Room (Offline-First) • Arabic RTL • Dark Mode  
الألوان: كحلي `#1A237E` – ذهبي `#C5A059` – خلفية `#F8F9FA` | الخطوط: Cairo (عناوين) / Tajawal (نص) / IBM Plex Sans Arabic (أرقام)

## التشغيل
1. افتح المجلد في Android Studio (Koala+ / JDK 17) ثم Sync ثم Run.
2. أو من الطرفية: `./gradlew :app:assembleDebug`

## المزايا
القضايا (إضافة/تعديل/بحث) • جدول الجلسات اليومية • سجل الجلسات (ما تم / المطلوب للقادمة) • حاسبة المواريث (فروض/تعصيب/حجب/عول/رد)
• أرشيف المستندات (كاميرا/PDF/صور + مشاركة) وتقرير PDF للقضية • الحسابات والأتعاب • حاسبة المدد القانونية
• نسخ احتياطي مشفّر AES-256 (تصدير/استيراد + مشاركة إلى Google Drive + واجهة `CloudBackupProvider`) • قفل بالبصمة (BiometricPrompt)

لا توجد شاشة منبّه أو نغمة أو اهتزاز.

## ملاحظات
- حاسبة المواريث والمدد للاسترشاد؛ راجع النصوص القانونية المعمول بها قبل الاعتماد.
- حزمة التطبيق: `com.lawfirm.manager` – minSdk 26.
- GitHub Actions: `.github/workflows/build.yml` يبني APK تلقائياً.
