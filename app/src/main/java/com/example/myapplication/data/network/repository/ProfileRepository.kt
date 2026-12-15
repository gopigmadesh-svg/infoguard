package com.example.myapplication.data.network.repository

import com.example.myapplication.data.network.client.DirectApiClient
import com.example.myapplication.data.network.client.RetrofitClient
import com.example.myapplication.data.network.model.UpdateProfileRequest
import com.example.myapplication.data.network.model.UserProfileDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Repository for managing user profile information with resilient fallback.
 */
class ProfileRepository {

    suspend fun getProfile(userId: Int): Result<UserProfileDto> = withContext(Dispatchers.IO) {
        try {
            val response = RetrofitClient.executeApiCall { it.getProfile(userId) }

            if (response.success && response.data != null) {
                Result.success(response.data)
            } else {
                Result.failure(Exception(response.message))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        userId: Int,
        name: String? = null,
        email: String? = null,
        bio: String? = null,
        avatarUrl: String? = null,
        profilePicture: String? = null,
        interests: List<String>? = null,
        language: String? = null,
        notificationsEnabled: Boolean? = null
    ): Result<UserProfileDto> = withContext(Dispatchers.IO) {
        try {
            val request = UpdateProfileRequest(
                userId = userId,
                name = name,
                email = email,
                bio = bio,
                avatarUrl = avatarUrl ?: profilePicture,
                profilePicture = profilePicture ?: avatarUrl,
                interests = interests,
                language = language,
                notificationsEnabled = notificationsEnabled
            )
            val response = RetrofitClient.executeApiCall { it.updateProfile(request) }

            if (response.success && response.data != null) {
                Result.success(response.data)
            } else {
                Result.failure(Exception(response.message))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
