package id.amr.poncaabsensi.ui.components

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.amr.poncaabsensi.data.api.ApiClient
import id.amr.poncaabsensi.data.dto.NotificationDto
import id.amr.poncaabsensi.data.local.SecurityManager
import id.amr.poncaabsensi.utils.NotificationHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NotificationViewModel(
    private val securityManager: SecurityManager,
    context: Context
) : ViewModel() {

    // Simpan applicationContext untuk menghindari memory leak
    private val appContext: Context = context.applicationContext

    private val _notifications = MutableStateFlow<List<NotificationDto>>(emptyList())
    val notifications: StateFlow<List<NotificationDto>> = _notifications.asStateFlow()

    private val _unreadCount = MutableStateFlow(0)
    val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val shownSystemNotificationIds = mutableSetOf<Int>()

    init {
        startNotificationPolling()
    }

    private fun startNotificationPolling() {
        viewModelScope.launch {
            while (true) {
                fetchNotifications(silent = true)
                delay(15000L) // Poll every 15 seconds
            }
        }
    }

    fun fetchNotifications(silent: Boolean = false) {
        val token = securityManager.getToken() ?: return
        if (token.isEmpty()) return

        if (!silent) _isLoading.value = true

        viewModelScope.launch {
            try {
                val api = ApiClient.getClient(appContext)
                val response = api.getNotifications("Bearer $token")
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val list = body.data
                    _notifications.value = list
                    _unreadCount.value = body.unreadCount

                    // Trigger heads-up system notification on phone for new unread items
                    list.filter { !it.isRead && !shownSystemNotificationIds.contains(it.id) }.forEach { item ->
                        shownSystemNotificationIds.add(item.id)
                        NotificationHelper.showSystemNotification(
                            context = appContext,
                            title = item.title,
                            message = item.message,
                            notificationId = item.id
                        )
                    }
                }
            } catch (e: Exception) {
                // Ignore network failure
            } finally {
                if (!silent) _isLoading.value = false
            }
        }
    }

    fun markAsRead(notification: NotificationDto) {
        val token = securityManager.getToken() ?: return
        viewModelScope.launch {
            try {
                val api = ApiClient.getClient(appContext)
                api.markNotificationAsRead("Bearer $token", notification.id)
                fetchNotifications(silent = true)
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    fun markAllAsRead() {
        val token = securityManager.getToken() ?: return
        viewModelScope.launch {
            try {
                val api = ApiClient.getClient(appContext)
                api.markAllNotificationsAsRead("Bearer $token")
                fetchNotifications(silent = true)
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    class Factory(
        private val securityManager: SecurityManager,
        private val context: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NotificationViewModel(securityManager, context.applicationContext) as T
        }
    }
}
