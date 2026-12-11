# التشغيل
1. في Android Studio: New Project ثم Empty Activity، والـ package هو com.vekory.team
2. انسخ ملفات kt مكان MainActivity الأصلي.
3. في app/build.gradle.kts جوه android:
       buildFeatures { buildConfig = true }
       defaultConfig { buildConfigField("String", "SIGNATURE_SHA256", "\"PUT_HASH\"") }
4. قبل نسخة النشر: شغل `./gradlew signingReport` وحط SHA-256 لمفتاح النشر بدل PUT_HASH، بحروف كبيرة ومن غير نقطتين.
   لو هتنشر على Google Play استخدم بصمة App signing key من Play Console.
5. ملفات server_ مكانها السيرفر (مجلد functions) ومش بتتحط في التطبيق. سيب adminSecrets مقفولة في Firestore Rules.
