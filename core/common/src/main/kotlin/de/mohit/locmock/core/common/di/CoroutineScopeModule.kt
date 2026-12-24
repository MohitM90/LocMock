package de.mohit.locmock.core.common.di

import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Qualifier

@Retention(AnnotationRetention.BINARY)
@Qualifier
annotation class ViewModelCoroutineScope

/**
 * Hilt module providing [CoroutineScope]s.
 */
@ExcludeFromJacocoGeneratedReport
@Module
@InstallIn(SingletonComponent::class)
object CoroutineScopeModule {

    /**
     * Provides a new scope with the Main immediate coroutine dispatcher for use as a ViewModel's `viewModelScope`.
     *
     * Intentionally unscoped: every ViewModel must receive its own instance, because the ViewModel
     * cancels the scope when it is cleared.
     *
     * @return a fresh [CoroutineScope] backed by a [SupervisorJob].
     */
    @Provides
    @ViewModelCoroutineScope
    fun provideViewModelCoroutineScope(): CoroutineScope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
}
