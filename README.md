# MailSphere (ميل سفير)

تطبيق Android لإدارة البريد الإلكتروني: صندوق موحّد، ترتيب تلقائي (جهة ← سنة ← شهر)، خزانة مرفقات، بحث، حذف آمن (نقل إلى المهملات)، وإشعارات.

- Package: `com.mailsphere.app`
- التقنية: Kotlin + Jetpack Compose (Material 3)، minSdk 24، targetSdk 36
- اللغات: العربية (RTL) والإنجليزية

## بناء APK وAAB عبر GitHub Actions
1. ارفع محتويات هذا المشروع إلى جذر المستودع (الفرع `main`).
2. تبويب **Actions ← Build APK** (يعمل تلقائيًا عند كل push).
3. نزّل **MailSphere-APK** من Artifacts: فيه `app-release.apk` و`app-release.aab` و`PROJECT_INFO.txt`.

## التوقيع (لتحديث التطبيق فوق النسخة المثبتة)
أضف في GitHub ← Settings ← Secrets and variables ← Actions الأسرار الأربعة: `KEYSTORE_BASE64` و`KEYSTORE_PASSWORD` و`KEY_ALIAS` و`KEY_PASSWORD`. بدونها يُوقَّع الـAPK بمفتاح debug ولا يتحدث فوق نسخة موقّعة بمفتاحك. لا ترفع ملف `.jks` إلى المستودع.

## تسجيل الدخول بحساب Google / Microsoft
راجع `OAUTH_SETUP.md`. معرّفات العميل في `app/src/main/res/values/oauth.xml` (ليست أسرارًا).

## الإعلانات (Start.io)
المعرّف في `res/values/ads.xml`. المفاتيح في `ads/AdFrequencyLimiter.kt` ← `AdsConfig`:
`ADS_ENABLED`، و`TEST_MODE` (**اجعله false في نسخة النشر النهائية**)، و`MAX_IMPRESSIONS_PER_DAY` (3)، و`MIN_INTERVAL_MS`.
لا تضغط على إعلاناتك الحقيقية أثناء الاختبار.
