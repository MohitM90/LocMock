package de.mohit.locmock.data.setup.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.data.setup.models.SetupRequirement

/**
 * Declares the multibound set of [SetupRequirement]s, so it resolves to an empty set in provider
 * apps that contribute no requirements.
 */
@ExcludeFromJacocoGeneratedReport
@Module
@InstallIn(SingletonComponent::class)
internal fun interface SetupRequirementModule {

    /** Declares the set into which provider apps bind their setup requirements. */
    @Multibinds
    fun setupRequirements(): Set<SetupRequirement>
}
