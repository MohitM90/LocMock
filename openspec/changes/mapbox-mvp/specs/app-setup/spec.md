# Spec Delta

## Purpose

Ensures LocMock is fully set up before use by guiding the user through the device-level prerequisites shared by every provider app, followed by any setup steps that only the installed provider app requires.

## ADDED Requirements

### Requirement: Common onboarding steps
The system SHALL provide a common onboarding flow, identical in every provider app, consisting of these steps in order: grant precise location permission, grant notification permission, and select LocMock as the mock location app in the developer options.

#### Scenario: First launch on a fresh install
- **WHEN** the user launches the app for the first time
- **THEN** the system shows the common onboarding flow starting with the first incomplete step

#### Scenario: Notification step on older Android versions
- **WHEN** the device runs an Android version that does not require a runtime notification permission
- **THEN** the system treats the notification step as complete and does not show it

### Requirement: Location permission step
The system SHALL request precise location permission and SHALL treat the step as incomplete while only approximate location or no location permission is granted.

#### Scenario: User grants precise location
- **WHEN** the user grants precise location permission
- **THEN** the system marks the step complete and advances to the next incomplete step

#### Scenario: User denies permanently
- **WHEN** the permission can no longer be requested through the system dialog
- **THEN** the system explains why the permission is needed and offers to open the app's system settings

### Requirement: Mock location app step
The system SHALL guide the user to enable the developer options if they are disabled and to select LocMock as the mock location app, and SHALL detect whether LocMock currently holds the mock location role.

#### Scenario: Developer options disabled
- **WHEN** the developer options are disabled on the device
- **THEN** the system explains how to enable them before asking the user to select the mock location app

#### Scenario: Opening the developer options
- **WHEN** the user chooses to open the developer options from this step
- **THEN** the system opens the device's developer options screen

#### Scenario: Returning after selecting LocMock
- **WHEN** the user returns to the app after selecting LocMock as the mock location app
- **THEN** the system detects the selection and marks the step complete

#### Scenario: Setting the mock location app via ADB
- **WHEN** the mock location permission has been granted to LocMock through ADB instead of the developer options
- **THEN** the system treats the step as complete

### Requirement: Provider-specific setup steps
The system SHALL let each provider app contribute its own setup steps, which are shown after the common onboarding is complete. A provider app without its own setup steps SHALL skip the provider-specific onboarding entirely.

#### Scenario: Provider app with setup steps
- **WHEN** the common onboarding is complete and the installed provider app reports its setup as incomplete
- **THEN** the system shows the provider-specific onboarding

#### Scenario: Provider app without setup steps
- **WHEN** the common onboarding is complete and the installed provider app has no setup steps
- **THEN** the system proceeds directly to the simulation list

### Requirement: Setup check on app start
The system SHALL check the common and the provider-specific setup every time the app is launched, and SHALL route the user to the first incomplete onboarding step before allowing access to any other screen.

#### Scenario: Setup complete
- **WHEN** the app is launched and the common and provider-specific setup are both complete
- **THEN** the system shows the simulation list without showing any onboarding screen

#### Scenario: Setup revoked since last use
- **WHEN** the app is launched after the user revoked a permission or selected a different mock location app
- **THEN** the system shows the onboarding step for the revoked prerequisite

### Requirement: Setup check reusable outside the UI
The system SHALL expose the combined setup state, including which prerequisites are missing, so that components running without the UI can refuse to operate while setup is incomplete.

#### Scenario: Background component checks setup
- **WHEN** a component running without the UI queries the setup state while the mock location app is not selected
- **THEN** the setup state reports as incomplete and names the missing mock location app prerequisite
