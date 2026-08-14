package id.amr.poncaabsensi.data.dto

import com.google.gson.annotations.SerializedName

data class NotificationDto(
    val id: Int,
    @SerializedName("user_id", alternate = ["userId"]) val userId: Int? = null,
    val title: String = "",
    val message: String = "",
    val type: String? = "GENERAL",
    @SerializedName("is_read", alternate = ["isRead"]) val isRead: Boolean = false,
    @SerializedName("created_at", alternate = ["createdAt"]) val createdAt: String? = null
)

data class NotificationListResponse(
    @SerializedName("unread_count", alternate = ["unreadCount"]) val unreadCount: Int = 0,
    val data: List<NotificationDto> = emptyList()
)
