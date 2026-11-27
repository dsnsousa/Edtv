package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.DownloadRepository
import com.example.domain.model.DownloadItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DownloadsViewModel @Inject constructor(
    private val downloadRepository: DownloadRepository
) : ViewModel() {

    private val _usedBytes = MutableStateFlow(0L)
    val usedBytes: StateFlow<Long> = _usedBytes.asStateFlow()

    val downloads: StateFlow<List<DownloadItem>> = downloadRepository.observeDownloads()
        .onEach { _usedBytes.value = downloadRepository.calculateUsedBytes() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            _usedBytes.value = downloadRepository.calculateUsedBytes()
        }
    }

    fun pause(id: Long) {
        viewModelScope.launch { downloadRepository.pauseDownload(id) }
    }

    fun resume(id: Long) {
        viewModelScope.launch { downloadRepository.resumeDownload(id) }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            downloadRepository.deleteDownload(id)
            _usedBytes.value = downloadRepository.calculateUsedBytes()
        }
    }
}
