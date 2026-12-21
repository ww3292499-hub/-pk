#!/usr/bin/env bash
set -euo pipefail
mkdir -p app/src/main/assets
curl --fail --location --retry 3 \
  'https://storage.googleapis.com/mediapipe-models/image_segmenter/selfie_segmenter/float16/latest/selfie_segmenter.tflite' \
  --output app/src/main/assets/selfie_segmenter.tflite
echo '191ac9529ae506ee0beefa6b2c945a172dab9d07d1e802a290a4e4038226658b  app/src/main/assets/selfie_segmenter.tflite' | sha256sum --check

curl --fail --location --retry 3 \
  'https://huggingface.co/mlboydaisuke/zero-dce-litert/resolve/607e5d707ecb7d78c406b85721faeab9ba2123ac/zerodce_512.tflite' \
  --output app/src/main/assets/zerodce_512.tflite
echo '5df29ea762d9a287c80d83365d55f32b6435738f04de1fef2e17510990ae63d1  app/src/main/assets/zerodce_512.tflite' | sha256sum --check
