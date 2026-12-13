package com.example.data.network

import com.example.data.model.ModrinthSearchResponse
import com.example.data.model.ModrinthVersion
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface ModrinthApiService {
    @GET("search")
    suspend fun searchProjects(
        @Query("query") query: String,
        @Query("facets") facets: String? = null,
        @Query("index") index: String = "downloads",
        @Query("limit") limit: Int = 25,
        @Query("offset") offset: Int = 0
    ): ModrinthSearchResponse

    @GET("project/{id}/version")
    suspend fun getProjectVersions(
        @Path("id") projectId: String,
        @Query("loaders") loaders: String? = null,
        @Query("game_versions") gameVersions: String? = null
    ): List<ModrinthVersion>
}
