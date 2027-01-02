pluginManagement {
    repositories {
        google()
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // مرآة Google لـ Maven Central أولاً (Maven Central يقيّد الطلبات أحياناً بـ 429)
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        // NewPipe Extractor يُنشر على JitPack فقط
        maven("https://jitpack.io") { content { includeGroup("com.github.TeamNewPipe"); includeGroup("com.github.TeamNewPipe.NewPipeExtractor") } }
    }
}
rootProject.name = "Tadaffuq"
include(":engine", ":torrent", ":data", ":video", ":app")
