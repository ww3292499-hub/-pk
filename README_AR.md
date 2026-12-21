# NOVA CAM AI — النسخة 0.3.0

مشروع Android أصلي بـ Kotlin وCameraX، موجه لـ HONOR Magic 5 Lite / Android 13.

## ما تم تنفيذه
- كاميرا خلفية حقيقية عبر CameraX.
- التقاط JPEG وحفظ النسخة المحسنة في المعرض.
- أنماط ألوان محلية تقليدية: طبيعي، سينمائي، حيوي (ليست نماذج AI).
- **Portrait AI فعلي** عبر نموذج Google MediaPipe Selfie Segmenter؛ يستنتج قناع الشخص محلياً ثم يطبق عزل خلفية خفيفاً.
- **Night AI فعلي** عبر نموذج Zero-DCE Lite بصيغة TFLite؛ يحسن الإضاءة المنخفضة محلياً.
- لا توجد صلاحية INTERNET في AndroidManifest؛ لا يحتاج التطبيق اتصالاً أثناء الاستخدام.
- تقليل دقة المعالجة تلقائياً إلى حد أقصى 2048px على الضلع الطويل لتقليل خطر نفاد الذاكرة.

## ما لم يُنفذ بعد
- إزالة ضوضاء عصبية متقدمة.
- HDR متعدد الإطارات حقيقي.
- نموذج تحسين ألوان/بشرة مدرّب.
- RAW/DNG وLive Photo.
هذه الميزات ليست موجودة في 0.3.0 ولا ينبغي اعتبار الأنماط اللونية الحالية ذكاءً اصطناعياً.

## بناء APK دون Android Studio
يوجد GitHub Actions workflow في `.github/workflows/android-apk.yml`.
1. ارفع محتويات هذا المشروع إلى مستودع GitHub باسم `NOVA-CAM-AI`.
2. افتح تبويب Actions وشغّل `Build NOVA CAM AI APK` عبر Run workflow.
3. بعد انتهاء البناء افتح نتيجة التشغيل ونزّل Artifact باسم `NOVA-CAM-AI-v0.3.0-debug-apk`.
4. فك ضغط الملف وثبّت `app-debug.apk` على الهاتف.

خلال البناء السحابي يتم تنزيل نموذج Portrait والتحقق من SHA-256 ثم تضمين النموذجين داخل APK. بعد تثبيت التطبيق، يعمل Portrait AI دون إنترنت.

## التقنيات
- Android Gradle Plugin 8.7.3 / Kotlin 2.0.21 / Java 17
- CameraX 1.4.1
- MediaPipe Tasks Vision 0.10.21
- TensorFlow Lite 2.17.0
- Zero-DCE Lite (Apache 2.0 model repository)
- Google MediaPipe Selfie Segmenter (Apache 2.0 model card)
