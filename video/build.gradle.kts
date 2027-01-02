plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

// محرك سَيْل: yt-dlp وNewPipe وصفحة تيك توك، وطابوره ومعالجة الوسائط. يدخل نسخة GitHub فقط
android {
    namespace = "com.tadaffuq.video"
    compileSdk = 36
    defaultConfig {
        minSdk = 28
        consumerProguardFiles("consumer-rules.pro")
    }
    compileOptions {
        // NewPipe Extractor يحتاج java.nio تحت أندرويد 13
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    coreLibraryDesugaring(libs.desugar.nio)
    api(libs.coroutines.core)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.documentfile)
    implementation(libs.work.runtime)
    implementation(libs.ytdl.library)
    implementation(libs.ytdl.ffmpeg)
    implementation(libs.ytdl.aria2c)
    implementation(libs.newpipe.extractor)
    implementation(libs.media3.transformer)
    implementation(libs.media3.effect)
    implementation(libs.media3.common)
    testImplementation(libs.junit)
    // org.json الحقيقية: نسخة أندرويد في اختبارات JVM هياكل فارغة
    testImplementation(libs.org.json)
}
