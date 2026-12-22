package com.novaguard.domain.model

/** One app the parent could choose to limit or block, as reported by the paired child device. */
data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    /** Raw PNG bytes, decoded from the base64 the child app sent. Null if decoding failed. */
    val iconPng: ByteArray?
) {
    override fun equals(other: Any?): Boolean =
        other is InstalledAppInfo && packageName == other.packageName && label == other.label
    override fun hashCode(): Int = packageName.hashCode() * 31 + label.hashCode()
}
