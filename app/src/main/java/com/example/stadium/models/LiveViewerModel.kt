package com.example.stadium.models

import java.util.Date

data class LiveViewerModel(
    val viewerId: String,
    val viewerName: String,
    val status: String = "idle", // 'idle', 'requested', 'invited', 'live'
    val requestedAt: Date? = null,
    val invitedAt: Date? = null
) {
    companion object {
        fun fromJson(json: Map<String, Any?>): LiveViewerModel {
            return LiveViewerModel(
                viewerId = json["id"] as? String ?: "",
                viewerName = json["name"] as? String ?: "Unknown",
                status = json["status"] as? String ?: "idle",
                requestedAt = (json["requestedAt"] as? String)?.let { parseDate(it) },
                invitedAt = (json["invitedAt"] as? String)?.let { parseDate(it) }
            )
        }

        private fun parseDate(dateString: String): Date? {
            return try {
                java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).parse(dateString)
            } catch (e: Exception) {
                null
            }
        }
    }

    fun toJson(): Map<String, Any?> = mapOf(
        "id" to viewerId,
        "name" to viewerName,
        "status" to status,
        "requestedAt" to requestedAt?.time,
        "invitedAt" to invitedAt?.time
    )

    fun copyWith(
        viewerId: String = this.viewerId,
        viewerName: String = this.viewerName,
        status: String = this.status,
        requestedAt: Date? = this.requestedAt,
        invitedAt: Date? = this.invitedAt
    ): LiveViewerModel {
        return LiveViewerModel(
            viewerId = viewerId,
            viewerName = viewerName,
            status = status,
            requestedAt = requestedAt,
            invitedAt = invitedAt
        )
    }
}

data class LiveCallState(
    val isActive: Boolean = false,
    val liveViewerId: String? = null,
    val liveViewerName: String? = null,
    val initiatedBy: String? = null // 'viewer' or 'producer'
) {
    companion object {
        fun fromJson(json: Map<String, Any?>): LiveCallState {
            return LiveCallState(
                isActive = json["active"] as? Boolean ?: false,
                liveViewerId = json["liveViewerId"] as? String,
                liveViewerName = json["liveViewerName"] as? String,
                initiatedBy = json["initiatedBy"] as? String
            )
        }
    }

    fun copyWith(
        isActive: Boolean = this.isActive,
        liveViewerId: String? = this.liveViewerId,
        liveViewerName: String? = this.liveViewerName,
        initiatedBy: String? = this.initiatedBy
    ): LiveCallState {
        return LiveCallState(
            isActive = isActive,
            liveViewerId = liveViewerId,
            liveViewerName = liveViewerName,
            initiatedBy = initiatedBy
        )
    }
}

data class LiveViewerState(
    val viewers: List<LiveViewerModel> = emptyList(),
    val pendingRequests: List<LiveViewerModel> = emptyList(),
    val invitedViewers: List<LiveViewerModel> = emptyList(),
    val liveCallState: LiveCallState = LiveCallState(),
    val selectedLiveViewerId: String? = null,
    val isLoading: Boolean = false,
    val error: String? = null
) {
    fun copyWith(
        viewers: List<LiveViewerModel> = this.viewers,
        pendingRequests: List<LiveViewerModel> = this.pendingRequests,
        invitedViewers: List<LiveViewerModel> = this.invitedViewers,
        liveCallState: LiveCallState = this.liveCallState,
        selectedLiveViewerId: String? = this.selectedLiveViewerId,
        isLoading: Boolean = this.isLoading,
        error: String? = this.error
    ): LiveViewerState {
        return LiveViewerState(
            viewers = viewers,
            pendingRequests = pendingRequests,
            invitedViewers = invitedViewers,
            liveCallState = liveCallState,
            selectedLiveViewerId = selectedLiveViewerId,
            isLoading = isLoading,
            error = error
        )
    }
}
