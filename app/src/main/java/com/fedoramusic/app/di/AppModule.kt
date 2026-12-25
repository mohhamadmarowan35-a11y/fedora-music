package com.fedoramusic.app.di

import android.content.Context
import androidx.room.Room
import com.fedoramusic.app.data.FedoraDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): FedoraDatabase =
        Room.databaseBuilder(context, FedoraDatabase::class.java, "fedora-music.db")
            .build()
}
