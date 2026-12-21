# النماذج المضمنة ومصادرها

- `selfie_segmenter.tflite`: Google MediaPipe Selfie Segmentation، فصل الشخص عن الخلفية. صفحة النموذج تذكر ترخيص Apache 2.0. المصدر الرسمي: https://storage.googleapis.com/mediapipe-models/image_segmenter/selfie_segmenter/float16/latest/selfie_segmenter.tflite
- `zerodce_512.tflite`: Zero-DCE Lite بصيغة TFLite لتحسين الإضاءة المنخفضة. مستودع النموذج يعلن Apache-2.0: https://huggingface.co/mlboydaisuke/zero-dce-litert

تقوم GitHub Actions بتنزيل النموذجين أثناء البناء والتحقق من SHA-256 قبل تضمينهما داخل APK. لا يقوم التطبيق بتنزيل أي نموذج عند التشغيل.
