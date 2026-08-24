package id.amr.poncaabsensi.data.dto

import com.google.gson.annotations.SerializedName

data class CourierAssignmentResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null,
    @SerializedName("data") val data: CourierAssignmentData? = null
)

data class CourierAssignmentData(
    @SerializedName("id") val id: Int,
    @SerializedName("user_id") val userId: Int,
    @SerializedName("route_id") val routeId: Int,
    @SerializedName("assignment_date") val assignmentDate: String?,
    @SerializedName("status") val status: String?, // 'assigned', 'in_progress', 'completed', 'canceled'
    @SerializedName("started_at") val startedAt: String?,
    @SerializedName("completed_at") val completedAt: String?,
    @SerializedName("route") val route: RouteDto?,
    @SerializedName("visits") val visits: List<StoreVisitDto>? = emptyList()
)

data class RouteDto(
    @SerializedName("id") val id: Int,
    @SerializedName("route_code") val routeCode: String,
    @SerializedName("route_name") val routeName: String,
    @SerializedName("area_name") val areaName: String?,
    @SerializedName("path_polyline") val pathPolyline: String?,
    @SerializedName("is_active") val isActive: Boolean = true,
    @SerializedName("stops") val stops: List<RouteStopDto>? = emptyList()
)

data class RouteStopDto(
    @SerializedName("id") val id: Int,
    @SerializedName("route_id") val routeId: Int,
    @SerializedName("store_name") val storeName: String,
    @SerializedName("address") val address: String?,
    @SerializedName("latitude") val latitude: Double,
    @SerializedName("longitude") val longitude: Double,
    @SerializedName("sequence_order") val sequenceOrder: Int,
    @SerializedName("radius_tolerance_meters") val radiusToleranceMeters: Int = 50
)

data class StoreVisitDto(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("assignment_id") val assignmentId: Int,
    @SerializedName("route_stop_id") val routeStopId: Int,
    @SerializedName("checkin_time") val checkinTime: String?,
    @SerializedName("checkout_time") val checkoutTime: String? = null,
    @SerializedName("proof_image_url") val proofImageUrl: String? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("stop") val stop: RouteStopDto? = null
)

data class LocationBatchItem(
    @SerializedName("latitude") val latitude: Double,
    @SerializedName("longitude") val longitude: Double,
    @SerializedName("speed") val speed: Float? = null,
    @SerializedName("recorded_at") val recordedAt: String
)

data class LocationBatchRequest(
    @SerializedName("assignment_id") val assignmentId: Int?,
    @SerializedName("locations") val locations: List<LocationBatchItem>
)

data class DeviationBatchItem(
    @SerializedName("latitude") val latitude: Double,
    @SerializedName("longitude") val longitude: Double,
    @SerializedName("distance_deviation_meters") val distanceDeviationMeters: Double,
    @SerializedName("recorded_at") val recordedAt: String
)

data class DeviationBatchRequest(
    @SerializedName("assignment_id") val assignmentId: Int?,
    @SerializedName("deviations") val deviations: List<DeviationBatchItem>
)

data class CheckInStopRequest(
    @SerializedName("assignment_id") val assignmentId: Int,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("proof_image_url") val proofImageUrl: String? = null,
    @SerializedName("checkin_time") val checkinTime: String? = null
)

data class CheckOutStopRequest(
    @SerializedName("assignment_id") val assignmentId: Int,
    @SerializedName("notes") val notes: String? = null
)

data class GenericCourierResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null
)
