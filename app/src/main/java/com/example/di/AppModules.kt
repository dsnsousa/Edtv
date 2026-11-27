package com.example.di

import android.content.Context
import androidx.room.Room
import androidx.work.WorkManager
import com.example.data.local.db.DownloadDao
import com.example.data.local.db.EpgDao
import com.example.data.local.db.FavoriteDao
import com.example.data.local.db.HistoryDao
import com.example.data.local.db.MediaDao
import com.example.data.local.db.PlaylistDao
import com.example.data.local.db.ProfileDao
import com.example.data.local.db.SaimoDatabase
import com.example.data.remote.XtreamApiService
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModules {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SaimoDatabase =
        Room.databaseBuilder(context, SaimoDatabase::class.java, "saimoplay_db")
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides fun providePlaylistDao(db: SaimoDatabase): PlaylistDao = db.playlistDao()
    @Provides fun provideMediaDao(db: SaimoDatabase): MediaDao = db.mediaDao()
    @Provides fun provideProfileDao(db: SaimoDatabase): ProfileDao = db.profileDao()
    @Provides fun provideFavoriteDao(db: SaimoDatabase): FavoriteDao = db.favoriteDao()
    @Provides fun provideHistoryDao(db: SaimoDatabase): HistoryDao = db.historyDao()
    @Provides fun provideEpgDao(db: SaimoDatabase): EpgDao = db.epgDao()
    @Provides fun provideDownloadDao(db: SaimoDatabase): DownloadDao = db.downloadDao()

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .build() // Never attach HTTP body/URL logging interceptor to protect user credentials

    @Provides
    @Singleton
    fun provideMoshi(): Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    @Provides
    @Singleton
    fun provideXtreamApiService(okHttpClient: OkHttpClient, moshi: Moshi): XtreamApiService =
        Retrofit.Builder()
            .baseUrl("https://localhost/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(XtreamApiService::class.java)

    @Provides
    @Singleton
    fun provideWorkManager(@ApplicationContext context: Context): WorkManager =
        WorkManager.getInstance(context)
}
