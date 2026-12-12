package com.nctb.learn.core.di

import com.nctb.learn.core.data.Repo
import com.nctb.learn.core.network.supabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.jan.supabase.SupabaseClient
import javax.inject.Singleton

/**
 * One place that decides how the data layer is built.
 *
 * The Supabase client is created once for the process (core/network/Supabase.kt)
 * and handed to ViewModels, so nothing re-creates a network stack per screen.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideSupabase(): SupabaseClient = supabase

    @Provides
    @Singleton
    fun provideRepo(): Repo = Repo
}
