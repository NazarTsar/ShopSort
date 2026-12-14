package com.shopsort.app.data.remote

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface ShopSortApi {
    @POST("api/v1/classify")
    suspend fun classify(@Body request: ClassifyRequestDto): ClassifyResponseDto

    @GET("api/v1/categories")
    suspend fun categories(): List<CategoryDto>
}
