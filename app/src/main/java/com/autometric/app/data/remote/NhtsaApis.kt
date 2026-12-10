package com.autometric.app.data.remote

import com.autometric.app.data.remote.dto.MakeListResponseDto
import com.autometric.app.data.remote.dto.ModelListResponseDto
import com.autometric.app.data.remote.dto.RecallResponseDto
import com.autometric.app.data.remote.dto.VinDecodeResponseDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit-клиент публичного NHTSA vPIC API (справочник марок/моделей и декодер VIN).
 * Не требует API-ключа.
 */
interface NhtsaVpicApi {

    @GET("vehicles/GetMakesForVehicleType/car?format=json")
    suspend fun getCarMakes(): MakeListResponseDto

    @GET("vehicles/GetModelsForMake/{make}?format=json")
    suspend fun getModelsForMake(@Path("make") make: String): ModelListResponseDto

    @GET("vehicles/DecodeVinValues/{vin}?format=json")
    suspend fun decodeVin(@Path("vin") vin: String): VinDecodeResponseDto
}

/**
 * Retrofit-клиент публичного NHTSA Recalls API (официальные отзывные кампании безопасности).
 */
interface NhtsaRecallsApi {

    @GET("recalls/recallsByVehicle")
    suspend fun getRecallsByVehicle(
        @Query("make") make: String,
        @Query("model") model: String,
        @Query("modelYear") modelYear: Int
    ): Response<RecallResponseDto>
}
