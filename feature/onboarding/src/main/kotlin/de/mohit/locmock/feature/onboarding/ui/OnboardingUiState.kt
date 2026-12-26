package de.mohit.locmock.feature.onboarding.ui

import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.data.setup.models.CommonPrerequisite

/**
 * UI state of the common onboarding.
 *
 * @property step The step to show, which is the first common prerequisite that is not met, or
 * `null` while the setup is being checked for the first time or once the common setup is complete.
 * @property developerOptionsEnabled Whether the developer options are enabled; the mock location
 * app step explains how to enable them while they are not.
 * @property isPermissionPermanentlyDenied Whether the permission of the current step can no longer
 * be requested through the system dialog, so the user has to grant it in the app's system settings.
 * @property isComplete `true` once every common prerequisite is met and the onboarding can be left.
 */
@ExcludeFromJacocoGeneratedReport
data class OnboardingUiState(
    val step: CommonPrerequisite? = null,
    val developerOptionsEnabled: Boolean = false,
    val isPermissionPermanentlyDenied: Boolean = false,
    val isComplete: Boolean = false,
)
