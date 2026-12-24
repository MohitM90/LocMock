# Spec Delta

## Purpose

Lets users define where a simulation goes by placing its source, target, and waypoints on a map, and shows the route the flavor's routing provider computes for them.

## ADDED Requirements

### Requirement: Map editor
The system SHALL provide a map editor that displays the flavor's map and shows the simulation's source, target, and waypoints as distinguishable markers.

#### Scenario: Opening an existing simulation
- **WHEN** the editor opens a saved simulation
- **THEN** the map shows its source, target, and waypoints and is zoomed to fit them

### Requirement: Map attribution visible
The map SHALL always show the attribution and logo required by the map provider's terms, and the attribution SHALL NOT be covered by other controls.

#### Scenario: Map displayed
- **WHEN** any screen displays the map
- **THEN** the provider's logo and attribution are visible

### Requirement: Placing points by long-press
The editor SHALL let the user long-press a map location and choose whether to set it as the source, set it as the target, or add it as a waypoint.

#### Scenario: Setting the source
- **WHEN** the user long-presses a location and chooses to set it as the source
- **THEN** the source marker moves to that location, replacing any previous source

#### Scenario: Adding a waypoint
- **WHEN** the user long-presses a location and chooses to add it as a waypoint
- **THEN** a waypoint is appended to the end of the waypoint list

#### Scenario: Waypoint limit reached
- **WHEN** adding a waypoint would exceed the maximum number of points the routing provider accepts in one route
- **THEN** the system rejects the waypoint and states the limit

### Requirement: Removing waypoints
The editor SHALL let the user remove an individual waypoint.

#### Scenario: Removing a waypoint
- **WHEN** the user selects a waypoint marker and chooses to remove it
- **THEN** the waypoint is removed and the route is recomputed

### Requirement: Current device location
The editor SHALL offer a control that centers the map on the device's current location and lets the user use it as the source.

#### Scenario: Using the current location as the source
- **WHEN** the user chooses to use the current location as the source
- **THEN** the source is set to the device's current location as reported by the system

### Requirement: Travel mode selection
The editor SHALL let the user choose between driving and walking, and routes SHALL be computed for the selected mode.

#### Scenario: Switching to walking
- **WHEN** the user switches the travel mode from driving to walking
- **THEN** the route is recomputed for walking

### Requirement: Route computation and preview
Whenever a source and a target are set, the system SHALL compute a route through the waypoints in order using the flavor's routing provider and display it on the map together with its total distance and estimated duration at 1x speed. Any change to the points or the travel mode SHALL trigger recomputation.

#### Scenario: Source and target set
- **WHEN** both source and target are set
- **THEN** the route is drawn on the map and its distance and estimated duration are shown

#### Scenario: Only the source set
- **WHEN** only the source is set
- **THEN** no route is computed and the editor indicates that a target is required

### Requirement: Routing tied to the flavor
Routes SHALL be computed by the routing provider that belongs to the installed flavor's map provider, so the route matches the displayed map. The Mapbox flavor SHALL use Mapbox routing.

#### Scenario: Mapbox flavor computes a route
- **WHEN** a route is computed in the Mapbox flavor
- **THEN** it is computed by Mapbox

### Requirement: Routing errors
The system SHALL show a specific message when a route cannot be computed, distinguishing between no route found, no network connection, an invalid or rejected token, and other provider errors.

#### Scenario: No route between points
- **WHEN** the routing provider finds no route between the points
- **THEN** the editor shows that no route exists and keeps the points unchanged

#### Scenario: Token rejected
- **WHEN** the routing provider rejects the access token
- **THEN** the editor shows that the token is invalid and offers to open the token settings

### Requirement: Playback settings in the editor
The editor SHALL let the user set the simulation's speed multiplier and repeat mode (none, loop, or back-and-forth).

#### Scenario: Changing the repeat mode
- **WHEN** the user selects back-and-forth
- **THEN** the simulation uses back-and-forth when it is started from this editor or after saving

### Requirement: Saving and unsaved changes
The editor SHALL let the user save the simulation under a name, and SHALL ask whether to save or discard unsaved changes when the user leaves the editor.

#### Scenario: Leaving with unsaved changes
- **WHEN** the user leaves the editor with unsaved changes
- **THEN** the system asks whether to save or discard them

### Requirement: Start and control from the editor
The editor SHALL let the user start a simulation from its current state, saved or not, and SHALL show the simulated position and the simulation controls while it is running.

#### Scenario: Starting an unsaved simulation
- **WHEN** the user starts a simulation that has not been saved yet
- **THEN** the simulation starts using the editor's current values

#### Scenario: Watching a running simulation
- **WHEN** the editor shows the simulation that is currently running
- **THEN** the map shows the current simulated position moving along the route
