# تدفّق — ملاحظات للمطورين ونماذج الذكاء الاصطناعي

- مستودع مستقل (وحدات: `engine` Kotlin/JVM خالص، `data` Room+DataStore، `torrent`، `video` محرك سَيْل، `app` Compose+Hilt).
- الواجهة عربية أولاً (RTL) والإنجليزية اختيارية: `res/values` عربي، `res/values-en` إنجليزي. لكل إعداد سطر شرح.
- الأرقام لاتينية ومعزولة اتجاهياً: استعمل `sr(R.string.x, args)` بدل `stringResource(id, args)`، و`Fmt.iso()` للمسارات والروابط داخل نص عربي.
- النص يلتف ولا يُقص (لا `maxLines=1`/Ellipsis للمحتوى).
- لا قراءات مختلقة: الرسوم من `DownloadManager.live`/`speedHistory` فقط، وتتوقف الحركة عند توقف البيانات. «طبيب التحميل» قواعد ثابتة، لا يُسمّى ذكاءً اصطناعياً.
- Room مصدر الحقيقة؛ لا `fallbackToDestructiveMigration`. أي تغيير في الجداول = رفع `version` + Migration + اختبار.
- لا كتابة فوق ملف دون موافقة: `FileNames.uniqueIn` عند الاكتمال.
- الاستئناف لا يتم إلا إذا تطابق الحجم وETag/Last-Modified (`Prober.sameContent`) وتغطي الأجزاء الملف (`SegmentPlanner.isConsistent`)، وكل طلب جزء يحمل If-Range.
- قسم الفيديو: المحرك في `:video` (`com.tadaffuq.video`، منقول من سَيْل) والواجهة تكلّمه عبر `Video.kt` فقط. يدخل نسخة `github` وحدها (`githubImplementation`)؛ شاشاته في `app/src/github`، وبديل فارغ بالواجهة نفسها في `app/src/play` (سياسة Google Play). `JobStore` و`TaskStore` مصدر الحقيقة لطابوره، لا Room. أوامر yt-dlp تُبنى في `Formats.kt` ويفحصها `ArgGuard`، وأوامر FFmpeg في `MediaArgs.kt`.
- قسم الفيديو مستقل: إعداداته في شاشته (`videoSettings`) ولا تختلط بإعدادات الملفات. سَيْل يبقى تطبيقاً مستقلاً ولا يُعدَّل من هنا. الباقي منه: المكتبة، وبقية الأدوات، وحالات واتساب.
- الواجهة (`ui/components/Cards.kt` و`FlowRing.kt`): أرضية `ground()`، بطاقات `glass`، `SectionCard` للقسمين الكبيرين (`Flow.VIDEO`/`Flow.FILES`)، `ToolTile` للأدوات، وشريط `FloatingBar` عائم (التبويبات في `ui/Tabs.kt`). الحلقة لا تعرض إلا قراءات فعلية. النصوص من `tools/strings.py` فقط.
- نسخة التجربة `assembleGithubBeta`: معرّف `com.tadaffuq.app.beta` واسم مستقل، موقّعة بمفتاح debug، لا تُنشر. لقطات الشاشة يرفعها CI باسم `shots-<sha>`.
- الرخصة GPL-3.0-or-later: لا تُضاف مكتبة برخصة غير متوافقة (مثل UnRAR)؛ لهذا لا فك لـ RAR.
- مفتاح التوقيع لا يُرفع: `keystore.properties` أو `TADAFFUQ_KEYSTORE`/`TADAFFUQ_KEYSTORE_PASSWORD`/`TADAFFUQ_KEY_ALIAS`.
- نسختان (flavors): `github` (فيها التحديث من داخل التطبيق وإذن REQUEST_INSTALL_PACKAGES في `src/github`) و`play` (بدونهما، سياسة Google Play). لا تضف التحديث الذاتي أو الإذن إلى `main`.
- قبل الرفع: `./gradlew :engine:test :torrent:test :video:testDebugUnitTest :app:testGithubDebugUnitTest :app:assembleGithubRelease :app:bundlePlayRelease`. لقطات الشاشة: `TADAFFUQ_SHOTS=$PWD/build/shots ./gradlew :app:testGithubDebugUnitTest --tests '*ScreenshotTest*'` وراجعها بعينك.
- Maven Central يرد أحياناً بـ 429؛ مرآة Google مضافة أولاً في `settings.gradle.kts`.

## Working preferences
- اكتب كل الأسئلة والردود للمستخدم بالعربية فقط.
