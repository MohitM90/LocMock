# Spec Delta

## Purpose

Lets users save simulation scenarios and replay them repeatedly, from the app or through automation, without re-entering the route each time.

## ADDED Requirements

### Requirement: Saved simulation content
A saved simulation SHALL consist of a name, a source, an optional target, an ordered list of zero or more waypoints, a travel mode (driving or walking), a speed multiplier, and a repeat mode (none, loop, or back-and-forth). Waypoints SHALL only exist when a target is set. A simulation without a target is a static location.

#### Scenario: Saving a simulation
- **WHEN** the user saves a simulation in the editor
- **THEN** all of these values are stored and restored unchanged when the simulation is opened again

#### Scenario: Saving a static location
- **WHEN** the user saves a simulation with only a source set
- **THEN** it is stored as a static location and restored without a target

### Requirement: Only user input persisted
The system SHALL persist only user-entered simulation data and SHALL NOT persist any data returned by a Mapbox API, including route geometry, speeds, durations, and distances.

#### Scenario: Saving after a route was computed
- **WHEN** a simulation with a computed route is saved
- **THEN** only the user-defined values are stored and the route is computed again the next time it is needed

### Requirement: Unique simulation names
The system SHALL require a non-blank name for each saved simulation that is unique among saved simulations, ignoring letter case and leading or trailing whitespace.

#### Scenario: Duplicate name
- **WHEN** the user saves or renames a simulation with a name already used by another simulation
- **THEN** the system rejects the name and asks for a different one

#### Scenario: Blank name
- **WHEN** the user tries to save a simulation with a blank name
- **THEN** the system rejects the name

### Requirement: Simulations persist across restarts
The system SHALL keep saved simulations on the device across app restarts and updates.

#### Scenario: App restarted
- **WHEN** the app is restarted
- **THEN** all previously saved simulations are listed

### Requirement: Simulation list screen
After setup is complete, the system SHALL show a list of saved simulations ordered by most recently modified first, showing each simulation's name and travel mode, and SHALL mark the simulation that is currently running.

#### Scenario: No saved simulations
- **WHEN** the list screen is shown and no simulations are saved
- **THEN** the system shows an empty state that invites the user to create a simulation

#### Scenario: A simulation is running
- **WHEN** the list screen is shown while a saved simulation is running
- **THEN** that simulation is visibly marked as running

### Requirement: Create and open simulations
The list screen SHALL let the user create a new simulation, which opens an empty editor, and open an existing simulation, which opens the editor with its saved values.

#### Scenario: Creating a simulation
- **WHEN** the user chooses to create a new simulation
- **THEN** the system opens the map editor with no source, target, or waypoints set

#### Scenario: Opening a simulation
- **WHEN** the user taps a saved simulation
- **THEN** the system opens the map editor showing that simulation's values and its freshly computed route

### Requirement: Start from the list
The list screen SHALL let the user start a saved simulation directly without opening the editor.

#### Scenario: Starting from the list
- **WHEN** the user starts a saved simulation from the list
- **THEN** the system computes its route and starts the simulation with its saved speed multiplier and repeat mode

#### Scenario: Starting a static location from the list
- **WHEN** the user starts a saved static location from the list
- **THEN** the device location is mocked at its source without computing a route

#### Scenario: Route cannot be computed
- **WHEN** starting from the list fails because the route cannot be computed
- **THEN** the system shows the reason and no simulation is started

### Requirement: Rename, duplicate, and delete
The list screen SHALL let the user rename, duplicate, and delete saved simulations. Deleting SHALL require confirmation.

#### Scenario: Duplicating
- **WHEN** the user duplicates a simulation
- **THEN** the system saves a copy with the same values under a new unique name derived from the original name

#### Scenario: Deleting
- **WHEN** the user confirms deleting a simulation
- **THEN** the simulation is removed from the list and from storage

#### Scenario: Deleting the running simulation
- **WHEN** the user deletes the simulation that is currently running
- **THEN** the running simulation continues until it is stopped, and the deleted simulation is no longer listed
