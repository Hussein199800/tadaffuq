package com.tadaffuq.app.ui.video

/** ما يجري في قسم الفيديو الآن، لتعرضه الرئيسية بجانب تنزيل الملفات. [progress] = null إن لم يُعرف الحجم. */
data class VideoActivity(val running: Int = 0, val waiting: Int = 0, val speed: Long = 0, val done: Long = 0, val total: Long = 0)
