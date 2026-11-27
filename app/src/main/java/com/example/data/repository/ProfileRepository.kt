package com.example.data.repository

import com.example.data.local.db.ProfileDao
import com.example.data.local.db.ProfileEntity
import com.example.data.local.prefs.SettingsDataStore
import com.example.data.security.CredentialCryptoManager
import com.example.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileRepository @Inject constructor(
    private val profileDao: ProfileDao,
    private val settingsDataStore: SettingsDataStore,
    private val crypto: CredentialCryptoManager
) {
    companion object {
        const val MAX_PROFILES = 10
    }

    val profilesFlow: Flow<List<UserProfile>> =
        profileDao.observeAll().map { list -> list.map { it.toDomain() } }

    val activeProfileFlow: Flow<UserProfile?> =
        combine(profileDao.observeAll(), settingsDataStore.settingsFlow) { profiles, settings ->
            val found = profiles.firstOrNull { it.id == settings.activeProfileId } ?: profiles.firstOrNull()
            found?.toDomain()
        }

    suspend fun ensureDefaultProfile(): UserProfile {
        val count = profileDao.count()
        if (count == 0) {
            val id = profileDao.insert(
                ProfileEntity(
                    name = "Principal",
                    avatarKey = "avatar_blue",
                    isKids = false,
                    maxAgeRating = 18
                )
            )
            settingsDataStore.setActiveProfileId(id)
            return profileDao.getById(id)!!.toDomain()
        }
        val active = profileDao.getById(1L)
        if (active == null) {
            // Ensure activeProfileId points to an existing profile
            return profilesFlow.let {
                val createdId = profileDao.insert(
                    ProfileEntity(name = "Principal", avatarKey = "avatar_blue")
                )
                settingsDataStore.setActiveProfileId(createdId)
                profileDao.getById(createdId)!!.toDomain()
            }
        }
        return active.toDomain()
    }

    suspend fun createProfile(
        name: String,
        avatarKey: String,
        isKids: Boolean,
        pin4Digits: String?
    ): Result<UserProfile> = runCatching {
        require(profileDao.count() < MAX_PROFILES) {
            "Limite máximo de $MAX_PROFILES perfis locais atingido."
        }
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Informe um nome para o perfil." }
        if (isKids) {
            require(pin4Digits != null && pin4Digits.length == 4 && pin4Digits.all { it.isDigit() }) {
                "O perfil infantil exige um PIN numérico de 4 dígitos."
            }
        }
        val pinHash = pin4Digits?.takeIf { it.length == 4 }?.let { crypto.hashPin(it) }
        val id = profileDao.insert(
            ProfileEntity(
                name = cleanName,
                avatarKey = avatarKey,
                isKids = isKids,
                maxAgeRating = if (isKids) 12 else 18,
                pinHash = pinHash
            )
        )
        profileDao.getById(id)!!.toDomain()
    }

    suspend fun switchProfile(profileId: Long) {
        settingsDataStore.setActiveProfileId(profileId)
    }

    suspend fun verifyProfilePin(profileId: Long, pin: String): Boolean {
        val entity = profileDao.getById(profileId) ?: return false
        val hash = entity.pinHash ?: return true
        return crypto.verifyPin(pin, hash)
    }

    suspend fun updatePin(profileId: Long, pin4Digits: String): Result<Unit> = runCatching {
        require(pin4Digits.length == 4 && pin4Digits.all { it.isDigit() }) {
            "O PIN deve conter exatamente 4 dígitos."
        }
        val entity = profileDao.getById(profileId) ?: error("Perfil não encontrado")
        profileDao.update(entity.copy(pinHash = crypto.hashPin(pin4Digits)))
    }

    suspend fun deleteProfile(profileId: Long): Result<Unit> = runCatching {
        require(profileDao.count() > 1) { "É necessário manter pelo menos um perfil ativo." }
        profileDao.deleteById(profileId)
    }

    private fun ProfileEntity.toDomain() = UserProfile(
        id = id,
        name = name,
        avatarKey = avatarKey,
        isKids = isKids,
        maxAgeRating = maxAgeRating,
        hasPin = !pinHash.isNullOrBlank(),
        createdAt = createdAt
    )
}
