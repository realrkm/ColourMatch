package com.colourmatch.app.di

import android.content.Context
import androidx.room.Room
import com.colourmatch.app.data.local.ColourMatchDatabase
import com.colourmatch.app.data.local.MoodBoardDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt dependency injection module for local database persistence.
 */
@Module
@InstallIn(SingletonComponent::class)
object DataModule {

    @Provides
    @Singleton
    fun provideColourMatchDatabase(
        @ApplicationContext context: Context
    ): ColourMatchDatabase = Room.databaseBuilder(
        context,
        ColourMatchDatabase::class.java,
        "colourmatch.db"
    ).build()

    @Provides
    @Singleton
    fun provideMoodBoardDao(database: ColourMatchDatabase): MoodBoardDao =
        database.moodBoardDao()
}
