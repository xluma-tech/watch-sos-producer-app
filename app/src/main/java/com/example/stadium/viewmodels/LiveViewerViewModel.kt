package com.example.stadium.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.stadium.models.LiveCallState
import com.example.stadium.models.LiveViewerModel
import com.example.stadium.models.LiveViewerState
import com.example.stadium.services.SocketService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LiveViewerViewModel(private val socketService: SocketService) : ViewModel() {
    private val _state = MutableStateFlow(
        LiveViewerState(
            viewers = emptyList(),
            liveCallState = LiveCallState(),
            selectedLiveViewerId = null,
            isLoading = false,
            error = null
        )
    )
    val state: StateFlow<LiveViewerState> = _state.asStateFlow()

    init {
        setupSocketListeners()
    }

    private fun setupSocketListeners() {
        // Listen for viewer list updates
        socketService.on("viewer-list-updated") { data ->
            handleViewerListUpdate(data as? Map<String, Any> ?: emptyMap())
        }

        // Listen for live call state changes
        socketService.on("live-call-state") { data ->
            handleLiveCallState(data as? Map<String, Any> ?: emptyMap())
        }

        // Listen for viewer requests
        socketService.on("viewer-requested-live") { data ->
            handleViewerRequest(data as? Map<String, Any> ?: emptyMap())
        }

        // Listen for invite sent
        socketService.on("invite-sent") { data ->
            handleInviteSent(data as? Map<String, Any> ?: emptyMap())
        }

        // Listen for live call started
        socketService.on("live-call-started") { data ->
            handleLiveCallStarted(data as? Map<String, Any> ?: emptyMap())
        }

        // Listen for live viewer removed
        socketService.on("live-viewer-removed") { data ->
            handleLiveViewerRemoved()
        }

        // Listen for errors
        socketService.on("live-invite-error") { data ->
            val errorMsg = (data as? Map<String, Any>)?.get("message") as? String
                ?: "Error inviting viewer"
            updateState { it.copy(error = errorMsg, isLoading = false) }
        }
    }

    private fun handleViewerListUpdate(data: Map<String, Any>) {
        val viewersList = (data["viewers"] as? List<Map<String, Any>>)?.map {
            LiveViewerModel.fromJson(it)
        } ?: emptyList()

        val pendingList = (data["pending"] as? List<Map<String, Any>>)?.map {
            LiveViewerModel.fromJson(it)
        } ?: emptyList()

        val invitedList = (data["invited"] as? List<Map<String, Any>>)?.map {
            LiveViewerModel.fromJson(it)
        } ?: emptyList()

        updateState {
            it.copy(
                viewers = viewersList,
                pendingRequests = pendingList,
                invitedViewers = invitedList,
                isLoading = false
            )
        }
    }

    private fun handleLiveCallState(data: Map<String, Any>) {
        val liveCallState = LiveCallState.fromJson(data)
        updateState { it.copy(liveCallState = liveCallState) }
    }

    private fun handleViewerRequest(data: Map<String, Any>) {
        val viewerId = data["viewerId"] as? String ?: return
        val viewerName = data["viewerName"] as? String ?: "Unknown"

        val newRequest = LiveViewerModel(
            viewerId = viewerId,
            viewerName = viewerName,
            status = "requested",
            requestedAt = java.util.Date()
        )

        updateState {
            it.copy(pendingRequests = it.pendingRequests + newRequest)
        }
    }

    private fun handleInviteSent(data: Map<String, Any>) {
        val viewerId = data["viewerId"] as? String ?: return
        val viewerName = data["viewerName"] as? String ?: "Unknown"

        val newInvite = LiveViewerModel(
            viewerId = viewerId,
            viewerName = viewerName,
            status = "invited",
            invitedAt = java.util.Date()
        )

        updateState {
            it.copy(invitedViewers = it.invitedViewers + newInvite)
        }
    }

    private fun handleLiveCallStarted(data: Map<String, Any>) {
        val liveViewerId = data["liveViewerId"] as? String ?: return
        updateState { it.copy(selectedLiveViewerId = liveViewerId) }
    }

    private fun handleLiveViewerRemoved() {
        updateState {
            it.copy(
                selectedLiveViewerId = null,
                liveCallState = LiveCallState()
            )
        }
    }

    private fun updateState(block: (LiveViewerState) -> LiveViewerState) {
        viewModelScope.launch {
            _state.value = block(_state.value)
        }
    }

    // Public methods for UI interactions

    fun inviteViewerToLive(viewerId: String) {
        updateState { it.copy(isLoading = true, error = null) }
        socketService.emit("producer-invite-viewer", mapOf("viewerId" to viewerId))
    }

    fun acceptLiveRequest(viewerId: String) {
        updateState { it.copy(isLoading = true, error = null) }
        socketService.emit("accept-live-request", mapOf("viewerId" to viewerId))
    }

    fun rejectLiveRequest(viewerId: String) {
        socketService.emit("reject-live-request", mapOf("viewerId" to viewerId))
        updateState {
            it.copy(
                pendingRequests = it.pendingRequests.filter { v -> v.viewerId != viewerId }
            )
        }
    }

    fun removeLiveViewer() {
        socketService.emit("remove-live-viewer", emptyMap<String, Any>())
        updateState {
            it.copy(
                selectedLiveViewerId = null,
                liveCallState = LiveCallState()
            )
        }
    }

    fun requestToJoinLive(producerId: String) {
        updateState { it.copy(isLoading = true, error = null) }
        socketService.emit("request-to-join-live", mapOf("producerId" to producerId))
    }

    fun acceptInvite(producerId: String) {
        updateState { it.copy(isLoading = true, error = null) }
        socketService.emit("accept-invite", mapOf("producerId" to producerId))
    }

    fun declineInvite(producerId: String) {
        socketService.emit("decline-invite", mapOf("producerId" to producerId))
    }

    fun leaveLiveCall(producerId: String) {
        socketService.emit("viewer-leave-live", mapOf("producerId" to producerId))
        updateState { it.copy(selectedLiveViewerId = null) }
    }

    fun clearError() {
        updateState { it.copy(error = null) }
    }

    override fun onCleared() {
        super.onCleared()
        socketService.removeAllListeners()
    }
}
