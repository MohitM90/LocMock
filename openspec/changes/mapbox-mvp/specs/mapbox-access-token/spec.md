# Spec Delta

## Purpose

Lets users of the Mapbox flavor supply their own Mapbox public access token, so the app can be distributed without a bundled token and every user's API usage counts against their own account.

## ADDED Requirements

### Requirement: No bundled token
The Mapbox flavor SHALL NOT contain a Mapbox access token in its source code, build configuration, or distributed APK.

#### Scenario: Fresh install
- **WHEN** the Mapbox flavor is installed and launched for the first time
- **THEN** no access token is available until the user provides one

### Requirement: Token entry during flavor onboarding
The Mapbox flavor SHALL contribute a flavor-specific setup step that asks the user for a Mapbox public access token and SHALL report its setup as incomplete while no valid token is stored.

#### Scenario: No token stored
- **WHEN** the common onboarding is complete and no token is stored
- **THEN** the system shows the token entry screen with a link to the Mapbox account page where tokens are created

#### Scenario: Token stored
- **WHEN** a validated token is stored
- **THEN** the Mapbox flavor reports its setup as complete

### Requirement: Only public tokens accepted
The system SHALL accept only tokens with the public token prefix `pk.` and SHALL reject secret tokens (`sk.`) and any other input before contacting Mapbox.

#### Scenario: Secret token entered
- **WHEN** the user enters a token starting with `sk.`
- **THEN** the system rejects it and explains that secret tokens must never be put into an app and a public token is required

#### Scenario: Malformed input
- **WHEN** the user enters text that does not start with `pk.`
- **THEN** the system rejects it as not being a Mapbox public token

### Requirement: Token validated before saving
The system SHALL validate a token against the Mapbox API before storing it and SHALL store only tokens that Mapbox confirms as valid.

#### Scenario: Valid token
- **WHEN** Mapbox confirms the entered token as valid
- **THEN** the system stores the token and completes the flavor setup

#### Scenario: Invalid or revoked token
- **WHEN** Mapbox reports the entered token as invalid
- **THEN** the system does not store it and shows that the token is invalid

#### Scenario: No network
- **WHEN** the validation request fails because of a network error
- **THEN** the system does not store the token and lets the user retry

### Requirement: Token persists across restarts
The system SHALL persist the stored token on the device so it survives app restarts and updates, and SHALL exclude it from cloud backups.

#### Scenario: App restarted
- **WHEN** the app is restarted after a token was stored
- **THEN** the token is still available and the token entry screen is not shown

### Requirement: Token changeable in settings
The system SHALL provide a Mapbox section in the settings where the user can see a masked form of the stored token, replace it with a new validated token, or remove it.

#### Scenario: Replacing the token
- **WHEN** the user enters a new token in the settings and Mapbox confirms it as valid
- **THEN** the system replaces the stored token and uses the new token for subsequent map and routing requests

#### Scenario: Removing the token
- **WHEN** the user removes the stored token
- **THEN** the flavor setup becomes incomplete and the token entry screen is shown before the map can be used again

### Requirement: Token settable via ADB
The Mapbox flavor SHALL provide an ADB command that sets the token, applying the same prefix check and validation as manual entry, and SHALL report the outcome as the command result.

#### Scenario: Valid token via ADB
- **WHEN** a valid public token is sent through the ADB set-token command
- **THEN** the system stores the token and the command result reports success

#### Scenario: Invalid token via ADB
- **WHEN** a secret, malformed, or invalid token is sent through the ADB set-token command
- **THEN** the system does not store it and the command result states the reason

### Requirement: Token never logged
The system SHALL NOT write the token in plain text to logs, including logs of network requests.

#### Scenario: Network request logging
- **WHEN** a request to a Mapbox API is logged
- **THEN** the access token in the logged request is redacted
