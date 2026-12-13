package com.example.data.network

import com.example.data.model.VersionDetailsResponse
import com.example.data.model.VersionManifestResponse
import retrofit2.http.GET
import retrofit2.http.Url

interface MojangApiService {
    @GET("mc/game/version_manifest_v2.json")
    suspend fun getVersionManifest(): VersionManifestResponse

    @GET
    suspend fun getVersionDetails(@Url versionJsonUrl: String): VersionDetailsResponse
}
