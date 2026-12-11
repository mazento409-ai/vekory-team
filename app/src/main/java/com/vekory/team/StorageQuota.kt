package com.vekory.team

object StorageQuota {
    private const val MB = 1024L * 1024
    const val TOTAL = 10L * 1024 * MB

    // الحد الإجمالي بيتطبق على الكل، والبرو بيفرق في حجم الملف الواحد بس
    fun canUpload(used: Long, size: Long, isPro: Boolean): Boolean {
        val perFile = if (isPro) 2048 * MB else 250 * MB
        return size in 0..perFile && size <= TOTAL - used
    }
}
