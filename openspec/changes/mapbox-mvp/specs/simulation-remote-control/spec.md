# Spec Delta

## Purpose

Keeps a simulation running independently of the UI and lets developers control it while another app is in the foreground, through notification actions or ADB commands for automation.

## ADDED Requirements

### Requirement: Foreground service hosts the simulation
An active simulation SHALL run in a foreground service with an ongoing notification, so it keeps running while other apps are in the foreground or the LocMock UI is closed.

#### Scenario: Leaving the app during a simulation
- **WHEN** the user switches to another app while a simulation runs
- **THEN** the simulation keeps running and its notification stays visible

### Requirement: Simulation notification
The notification SHALL show the simulation's name (if saved), state, and current multiplier, and SHALL offer actions for pause or resume, slower, faster, and stop. Tapping it SHALL open LocMock.

#### Scenario: Faster from the notification
- **WHEN** the user taps the faster action in the notification while a simulation runs at 1x
- **THEN** the multiplier becomes 2x and the notification shows 2x

#### Scenario: Pausing from the notification
- **WHEN** the user taps pause in the notification
- **THEN** the simulation pauses and the action changes to resume

### Requirement: Service lifecycle when started from the app
When the service was started by the app, it SHALL stop itself and remove its notification once the simulation is stopped.

#### Scenario: Stop from the notification
- **WHEN** the user taps stop on a simulation started from the app
- **THEN** the simulation stops and the notification disappears

### Requirement: Service startable via ADB
The service SHALL be startable from ADB without opening the UI. When started this way, it SHALL run idle with a notification showing that it is ready for commands, SHALL remain running after a simulation stops, and SHALL end only on a shutdown command or the notification's close action.

#### Scenario: Starting the service for automation
- **WHEN** the service is started from ADB while the app is not running
- **THEN** the service runs idle with a ready notification and accepts commands

#### Scenario: Stop in automation mode
- **WHEN** a simulation in a service started from ADB is stopped
- **THEN** the service returns to idle and keeps running

### Requirement: Setup checked by the service
When started from ADB, the service SHALL check the common and flavor-specific setup and, if incomplete, SHALL show the missing prerequisites in its notification and reject start commands.

#### Scenario: Started before onboarding was completed
- **WHEN** the service is started from ADB while no Mapbox token is stored
- **THEN** the notification shows that the token is missing and start commands are rejected with that reason

### Requirement: ADB command interface
The system SHALL accept control commands as explicit broadcasts sent through ADB: start, stop, pause, resume, faster, slower, status, and shutdown. Flavors MAY add their own commands. Every command SHALL return a result code indicating success or failure and a human-readable result text.

#### Scenario: Status command
- **WHEN** the status command is sent
- **THEN** the result text reports whether the service is running, the simulation state, the multiplier, the repeat mode, and the simulated position

#### Scenario: Unknown command
- **WHEN** a broadcast with an unrecognized command is sent
- **THEN** the result reports failure and names the unknown command

### Requirement: Commands require a running service
Commands other than status and flavor-specific setup commands SHALL succeed only while the service is running. They SHALL NOT start the service themselves.

#### Scenario: Start command without a running service
- **WHEN** the start command is sent while the service is not running
- **THEN** the result reports failure because the service is not running, and no simulation starts

### Requirement: Start command parameters
The start command SHALL accept either a saved simulation, identified by its ID or by its name ignoring case, or ad-hoc source and target coordinates with a travel mode. Optional parameters SHALL override the speed multiplier and repeat mode.

#### Scenario: Start a saved simulation by name
- **WHEN** the start command names an existing saved simulation
- **THEN** the result reports that the start was accepted and the simulation starts with its saved values

#### Scenario: Start with coordinates
- **WHEN** the start command provides source and target coordinates and a travel mode
- **THEN** the result reports that the start was accepted and an unsaved simulation starts with them

#### Scenario: Unknown simulation
- **WHEN** the start command names a simulation that does not exist
- **THEN** the result reports failure because the simulation was not found

#### Scenario: Invalid parameters
- **WHEN** the start command has missing or out-of-range coordinates or an unknown travel mode
- **THEN** the result reports failure and names the invalid parameter

### Requirement: Asynchronous start
The start command SHALL return once the request is accepted or rejected, without waiting for the route. The outcome of route computation SHALL be visible in the notification, in the status command, and in the log.

#### Scenario: Route computation fails after an accepted start
- **WHEN** an accepted start fails because the route cannot be computed
- **THEN** the status command and the notification report the failure and its reason

### Requirement: ADB interface toggle
The settings SHALL contain an option to disable the ADB command interface, enabled by default. While disabled, every ADB command SHALL be rejected with a result stating that the interface is disabled, and a service start from outside the app SHALL be ignored.

#### Scenario: Interface disabled
- **WHEN** the interface is disabled and any ADB command is sent
- **THEN** the command has no effect and the result reports that the interface is disabled

#### Scenario: External service start while disabled
- **WHEN** the interface is disabled and the service is started from ADB
- **THEN** the service stops immediately without showing a ready notification

### Requirement: Documented commands
The project documentation SHALL describe how to start the service via ADB and every command with its parameters and possible results.

#### Scenario: Developer looks up a command
- **WHEN** a developer reads the documentation of the ADB interface
- **THEN** it contains an example invocation for every command
