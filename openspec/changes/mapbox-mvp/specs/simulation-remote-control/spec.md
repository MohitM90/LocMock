# Spec Delta

## Purpose

Keeps a simulation running independently of the UI and lets developers start and control it while another app is in the foreground, through notification actions or ADB for automation.

## ADDED Requirements

### Requirement: Foreground service hosts the simulation
An active simulation SHALL run in a foreground service with an ongoing notification, so it keeps running while other apps are in the foreground or the LocMock UI is closed. The service SHALL run only while a simulation is active.

#### Scenario: Leaving the app during a simulation
- **WHEN** the user switches to another app while a simulation runs
- **THEN** the simulation keeps running and its notification stays visible

#### Scenario: Simulation stopped
- **WHEN** the simulation is stopped by any means
- **THEN** the service stops and its notification disappears

### Requirement: Simulation notification
The notification SHALL show the simulation's name (if saved), state, and current multiplier, and SHALL offer actions for pause or resume, slower, faster, and stop. For a static location it SHALL offer only stop. Tapping it SHALL open LocMock.

#### Scenario: Faster from the notification
- **WHEN** the user taps the faster action in the notification while a simulation runs at 1x
- **THEN** the multiplier becomes 2x and the notification shows 2x

#### Scenario: Pausing from the notification
- **WHEN** the user taps pause in the notification
- **THEN** the simulation pauses and the action changes to resume

#### Scenario: Static location notification
- **WHEN** a static location is active
- **THEN** the notification offers only the stop action

### Requirement: Service start with a simulation
Starting the service SHALL start a simulation. The start request SHALL identify either a saved simulation, by its ID or by its name ignoring case, or ad-hoc coordinates: a source, and optionally a target with a travel mode. Optional parameters SHALL override the speed multiplier and repeat mode.

#### Scenario: Start a saved simulation by name via ADB
- **WHEN** the service is started from ADB with the name of an existing saved simulation while the app is not running
- **THEN** the simulation starts with its saved values and its notification is shown

#### Scenario: Start with source and target via ADB
- **WHEN** the service is started from ADB with source and target coordinates and a travel mode
- **THEN** an unsaved route simulation starts with them

#### Scenario: Start with a single coordinate via ADB
- **WHEN** the service is started from ADB with only source coordinates
- **THEN** an unsaved static location starts at those coordinates

### Requirement: Starting while a simulation runs
A start request while the service is already running SHALL replace the active simulation with the requested one.

#### Scenario: Replacing the simulation
- **WHEN** the service is started with a different simulation while one is running
- **THEN** the running simulation stops and the requested one starts in the same service

### Requirement: Start failures
If a start request cannot be fulfilled, the service SHALL log the reason, post a dismissible notification stating the reason, and stop. Reasons SHALL distinguish incomplete setup, an unknown simulation, invalid parameters, and a failed route computation.

#### Scenario: Unknown simulation
- **WHEN** the service is started with the name of a simulation that does not exist
- **THEN** a notification states that the simulation was not found and the service stops

#### Scenario: Invalid parameters
- **WHEN** the service is started with missing or out-of-range coordinates or an unknown travel mode
- **THEN** a notification names the invalid parameter and the service stops

#### Scenario: Setup incomplete
- **WHEN** the service is started from ADB while no Mapbox token is stored
- **THEN** a notification states that the token is missing and the service stops

#### Scenario: Route computation fails
- **WHEN** the route of a started simulation cannot be computed
- **THEN** a notification states the routing failure and the service stops

### Requirement: ADB command interface
The system SHALL accept control commands as explicit broadcasts sent through ADB: stop, pause, resume, faster, slower, and status. Provider apps MAY add their own commands. Every command SHALL return a result code indicating success or failure and a human-readable result text.

#### Scenario: Pause command
- **WHEN** the pause command is sent while a route simulation is running
- **THEN** the simulation pauses and the result reports success

#### Scenario: Unknown command
- **WHEN** a broadcast with an unrecognized command is sent
- **THEN** the result reports failure and names the unknown command

### Requirement: Commands require an active simulation
Stop, pause, resume, faster, and slower SHALL succeed only while a simulation is active, and pause, resume, faster, and slower only for a route simulation.

#### Scenario: Command without an active simulation
- **WHEN** a control command is sent while no simulation is active
- **THEN** the result reports failure because no simulation is running

#### Scenario: Speed command on a static location
- **WHEN** faster is sent while a static location is active
- **THEN** the result reports failure because the command does not apply to a static location

### Requirement: Status command
The status command SHALL work at any time and report whether a simulation is active, its state, multiplier, repeat mode, and simulated position, and the reason of the last start failure while the app process is still alive.

#### Scenario: Status after a failed start
- **WHEN** the status command is sent after a start failed because the simulation was not found
- **THEN** the result reports that no simulation is active and names the not-found failure

### Requirement: ADB interface toggle
The settings SHALL contain an option to disable the ADB interface, enabled by default. While disabled, every ADB command SHALL be rejected with a result stating that the interface is disabled, and a service start from outside the app SHALL be ignored.

#### Scenario: Interface disabled
- **WHEN** the interface is disabled and any ADB command is sent
- **THEN** the command has no effect and the result reports that the interface is disabled

#### Scenario: External service start while disabled
- **WHEN** the interface is disabled and the service is started from ADB
- **THEN** no simulation starts and the service stops immediately

### Requirement: Documented commands
The project documentation SHALL describe how to start a simulation through the service via ADB with every parameter, and every broadcast command with its parameters and possible results.

#### Scenario: Developer looks up a command
- **WHEN** a developer reads the documentation of the ADB interface
- **THEN** it contains an example invocation for every way to start a simulation and for every command
