package de.mohit.locmock.data.setup.repositories

import de.mohit.locmock.core.common.di.IoDispatcher
import de.mohit.locmock.core.common.logging.Logger
import de.mohit.locmock.data.setup.datasources.DeveloperOptionsSettingsDataSource
import de.mohit.locmock.data.setup.datasources.MockLocationAppOpsDataSource
import de.mohit.locmock.data.setup.datasources.PermissionSystemDataSource
import de.mohit.locmock.data.setup.models.CommonPrerequisite
import de.mohit.locmock.data.setup.models.SetupRequirement
import de.mohit.locmock.data.setup.models.SetupState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * The single source of truth for whether LocMock is set up. It combines the common device checks
 * (precise location, notifications, mock location app, developer options) with the setup
 * requirements contributed by the installed provider app.
 *
 * The state is usable without the UI, so background components can refuse to operate while the
 * setup is incomplete.
 */
class SetupRepository @Inject internal constructor(
    private val permissionDataSource: PermissionSystemDataSource,
    private val mockLocationAppOpsDataSource: MockLocationAppOpsDataSource,
    private val developerOptionsDataSource: DeveloperOptionsSettingsDataSource,
    private val requirements: Set<@JvmSuppressWildcards SetupRequirement>,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {

    /**
     * Observes the combined setup state.
     *
     * The device checks run when collection starts and again whenever a provider requirement
     * changes. The system does not notify about changed permissions or developer settings, so
     * callers that need to notice them (for example when the app returns from the system
     * settings) call [getSetupState] or collect again.
     *
     * @return A flow of the setup state.
     */
    fun observeSetupState(): Flow<SetupState> =
        observeMissingProviderRequirements()
            .map { missingProviderRequirements ->
                SetupState(
                    missingCommonPrerequisites = checkCommonPrerequisites(),
                    missingProviderRequirements = missingProviderRequirements,
                    developerOptionsEnabled = check("developer options") {
                        developerOptionsDataSource.isDeveloperOptionsEnabled()
                    },
                )
            }
            .flowOn(ioDispatcher)

    /**
     * Checks the current setup state once, with fresh device checks.
     *
     * @return The current setup state.
     */
    suspend fun getSetupState(): SetupState = observeSetupState().first()

    private fun checkCommonPrerequisites(): List<CommonPrerequisite> = CommonPrerequisite.entries.filterNot {
        when (it) {
            CommonPrerequisite.PRECISE_LOCATION -> check("precise location") {
                permissionDataSource.isPreciseLocationGranted()
            }
            CommonPrerequisite.NOTIFICATIONS -> check("notifications") {
                permissionDataSource.isNotificationPermissionGranted()
            }
            CommonPrerequisite.MOCK_LOCATION_APP -> check("mock location app") {
                mockLocationAppOpsDataSource.isMockLocationAppSelected()
            }
        }
    }

    private fun observeMissingProviderRequirements(): Flow<List<String>> {
        if (requirements.isEmpty()) return flowOf(emptyList())
        val ordered = requirements.toList()
        val satisfiedFlows = ordered.map { requirement ->
            requirement.observeSatisfied().catch { e ->
                Logger.e(e) { "Checking the setup requirement ${requirement.id} failed" }
                emit(false)
            }
        }
        return combine(satisfiedFlows) { satisfied ->
            ordered.filterIndexed { index, _ -> !satisfied[index] }.map { it.id }
        }.distinctUntilChanged()
    }

    /** Runs a device [block], treating a failing check as not met so the setup errs on incomplete. */
    private inline fun check(name: String, block: () -> Boolean): Boolean =
        try {
            block()
        } catch (e: RuntimeException) {
            Logger.e(e) { "Checking the $name prerequisite failed" }
            false
        }
}
