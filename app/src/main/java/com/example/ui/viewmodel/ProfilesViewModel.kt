package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.ProfileRepository
import com.example.domain.model.UserProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfilesViewModel @Inject constructor(
    private val profileRepository: ProfileRepository
) : ViewModel() {

    val profiles: StateFlow<List<UserProfile>> = profileRepository.profilesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeProfile: StateFlow<UserProfile?> = profileRepository.activeProfileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun clearMessage() {
        _message.value = null
    }

    fun createProfile(name: String, avatarKey: String, isKids: Boolean, pin: String?) {
        viewModelScope.launch {
            profileRepository.createProfile(name, avatarKey, isKids, pin)
                .onSuccess { created ->
                    profileRepository.switchProfile(created.id)
                    _message.value = "Perfil ${created.name} criado."
                }
                .onFailure {
                    _message.value = it.message ?: "Erro ao criar perfil."
                }
        }
    }

    fun switchProfile(profileId: Long) {
        viewModelScope.launch {
            profileRepository.switchProfile(profileId)
        }
    }

    fun verifyAndExitKidsMode(kidsProfileId: Long, pin: String, targetProfileId: Long, onVerified: () -> Unit) {
        viewModelScope.launch {
            if (profileRepository.verifyProfilePin(kidsProfileId, pin)) {
                profileRepository.switchProfile(targetProfileId)
                onVerified()
            } else {
                _message.value = "PIN incorreto."
            }
        }
    }

    fun verifyPinForSettings(kidsProfileId: Long, pin: String, onVerified: () -> Unit) {
        viewModelScope.launch {
            if (profileRepository.verifyProfilePin(kidsProfileId, pin)) {
                onVerified()
            } else {
                _message.value = "PIN incorreto."
            }
        }
    }

    fun deleteProfile(profileId: Long) {
        viewModelScope.launch {
            profileRepository.deleteProfile(profileId)
                .onFailure { _message.value = it.message }
        }
    }
}
