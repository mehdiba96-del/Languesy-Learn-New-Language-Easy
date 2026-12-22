# Languesy v3.0 (Wave 2 Upgrade) — Learn New Language Easy

نسخه **v3.0 (Wave 2)** اپلیکیشن آفلاین و ماژولار **Languesy** با حفظ کامل تمام ویژگی‌های v1 و v2 و افزودن ۳ قابلیت آفلاین جدید:

1. **ورود محتوا و هایلایت چانک (`ContentImportScreen`)**:
   - چسباندن متن یا ورود فایل `.txt` از طریق Storage Access Framework (کاملاً آفلاین).
   - هایلایت خودکار عبارات هم‌خوان با بسته زبانی فعال + هایلایت دلخواه کاربر.
   - تبدیل یک‌لمسی هر چانک هایلایت‌شده به کارت جدید در صف **FSRS 6.0**.
2. **تایمر دوتکه/تبادلی و اصلاح خط‌به‌خط رونوشت (`TranscriptCorrectionScreen`)**:
   - تایمر چندمرحله‌ای `Prepare → Speak / Output → Review / Correct` با پریست‌های `1m / 3m / 2m` و `30s / 2m / 1m`.
   - ویرایشگر خط‌به‌خط با نمایش رنگی تفاوت نسخه اصلی و اصلاح‌شده، برچسب خطا (`Grammar`, `Word Choice`, `Chunk`, `Pronunciation`, `Rhythm`) و یادداشت کوتاه.
   - ثبت مستقیم خطا در جدول **`MistakeLogEntity`** برای فازهای بعدی.
3. **تحلیلگر محلی مکث و روانی کلام (`AudioPauseAnalyzer`)**:
   - تحلیل کاملاً آفلاین فایل‌های صوتی ضبط‌شده با `MediaExtractor` + `MediaCodec` (بدون هوش مصنوعی و بدون اینترنت) روی `Dispatchers.IO`.
   - محاسبه درصد مکث، تعداد مکث‌های `≥0.8s` و `≥1.5s`، میانگین بازه صحبت پیوسته، و نمودار خط‌زمانی گفتار/مکث با `Canvas`، با کش دائمی در `VoiceAnalysisEntity`.
4. **مهاجرت ایمن دیتابیس Room نسخه ۲ به ۳ (`MIGRATION_2_3`)** و بومی‌سازی کامل انگلیسی و فارسی (RTL/LTR).

## ساخت APK روی GitHub Actions
محتویات پوشه `Languesy_v3` را در مخزن GitHub آپلود کنید تا پایپ‌لاین `.github/workflows/build-apk.yml` خروجی `languesy-debug-apk` را بسازد.
