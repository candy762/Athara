package soc.athara.app.modules.partner.data

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import soc.athara.app.core.network.Core

internal data class BookingDto(val id: String, val title: String, val startsAt: Long, val guests: Int, val status: String)
internal data class BookingsDto(val bookings: List<BookingDto> = emptyList())

internal interface BookingApi {
    @GET("v1/partner/bookings/upcoming") suspend fun upcoming(): Response<BookingsDto>
    @POST("v1/partner/bookings/{id}/{decision}") suspend fun decide(@Path("id") id: String, @Path("decision") decision: String): Response<Unit>
}

internal object BookingRepository {
    private val api: BookingApi by lazy { Core.create(BookingApi::class.java) }

    /** Requests waiting for an answer, or null when the server can't be reached. */
    suspend fun pending(): List<BookingDto>? = runCatching {
        api.upcoming().takeIf { it.isSuccessful }?.body()?.bookings?.filter { it.status == "PENDING" }
    }.getOrNull()

    suspend fun decide(id: String, approve: Boolean): Boolean =
        runCatching { api.decide(id, if (approve) "approve" else "decline").isSuccessful }.getOrDefault(false)
}
