package com.novaguard.data.local

import com.novaguard.domain.model.NotificationItem
import com.novaguard.domain.model.NotificationType
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

object NotificationsJsonCodec {

    fun encode(items: List<NotificationItem>): String {
        val array = JSONArray()
        items.forEach { item ->
            val o = JSONObject()
            o.put("id", item.id)
            o.put("type", item.type.name)
            o.put("title", item.title)
            o.put("message", item.message)
            o.put("timestamp", item.timestampMillis)
            o.put("read", item.isRead)
            array.put(o)
        }
        return array.toString()
    }

    fun decode(json: String): List<NotificationItem> {
        return try {
            val array = JSONArray(json)
            val result = mutableListOf<NotificationItem>()
            for (i in 0 until array.length()) {
                val o = array.optJSONObject(i) ?: continue
                val id = o.optString("id")
                if (id.isBlank()) continue
                val type = try {
                    NotificationType.valueOf(o.optString("type"))
                } catch (e: IllegalArgumentException) {
                    continue
                }
                result += NotificationItem(
                    id = id,
                    type = type,
                    title = o.optString("title"),
                    message = o.optString("message"),
                    timestampMillis = o.optLong("timestamp"),
                    isRead = o.optBoolean("read", false)
                )
            }
            result
        } catch (e: JSONException) {
            emptyList()
        }
    }
}
