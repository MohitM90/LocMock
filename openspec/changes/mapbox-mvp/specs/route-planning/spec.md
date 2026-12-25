# Spec Delta

## Purpose

Lets users define where a simulation goes by placing its source, target, and waypoints on a map, and shows the route the routing provider of the installed app computes for them.

## ADDED Requirements

### Requirement: Map editor
The system SHALL provide a map editor that displays the installed app's map and shows the simulation's source, target, and waypoints as distinguishable markers.

#### Scenario: Opening an existing simulation
- **WHEN** the editor opens a saved simulation
- **THEN** the map shows its source, target, and waypoints and is zoomed to fit them

### Requirement: Map attribution visible
The map SHALL always show the attribution and logo required by the map provider's terms, and the attribution SHALL NOT be covered by other controls.

#### Scenario: Map displayed
- **WHEN** any screen displays the map
- **THEN** the provider's logo and attribution are visible

### Requirement: Placing points by long-press
Each long-press on the map SHALL add a point in sequence: the first sets the source, the second sets the target, and each further long-press makes the pressed location the new target while the previous target becomes the last waypoint.

#### Scenario: First long-press
- **WHEN** the user long-presses the map while no source is set
- **THEN** the pressed location becomes the source

#### Scenario: Second long-press
- **WHEN** the user long-presses the map while only the source is set
- **THEN** the pressed location becomes the target

#### Scenario: Extending the route
- **WHEN** the user long-presses the map while a source and a target are set
- **THEN** the previous target is appended as the last waypoint and the pressed location becomes the new target

#### Scenario: Point limit reached
- **WHEN** a long-press would exceed the maximum number of points the routing provider accepts in one route
- **THEN** the system ignores the long-press and states the limit

### Requirement: Removing points
The editor SHALL let the user remove any point by selecting its marker. Removing a waypoint SHALL close the gap between its neighbors. Removing the target SHALL make the last waypoint the new target. Removing the source SHALL make the next point the new source.

#### Scenario: Removing a waypoint
- **WHEN** the user removes a waypoint
- **THEN** the route connects the waypoint's neighbors directly and is recomputed

#### Scenario: Removing the target with waypoints
- **WHEN** the user removes the target while waypoints exist
- **THEN** the last waypoint becomes the target and the route is recomputed

#### Scenario: Removing the only target
- **WHEN** the user removes the target while no waypoints exist
- **THEN** only the source remains and the simulation becomes a static location

#### Scenario: Removing the source
- **WHEN** the user removes the source
- **THEN** the first waypoint, or the target if there are no waypoints, becomes the source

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
Whenever a source and a target are set, the system SHALL compute a route through the waypoints in order using the routing provider of the installed app and display it on the map together with its total distance and estimated duration at 1x speed. Any change to the points or the travel mode SHALL trigger recomputation.

#### Scenario: Source and target set
- **WHEN** both source and target are set
- **THEN** the route is drawn on the map and its distance and estimated duration are shown

#### Scenario: Only the source set
- **WHEN** only the source is set
- **THEN** no route is computed and the editor indicates that the simulation is a static location

### Requirement: Routing tied to the map provider
Routes SHALL be computed by the routing provider that belongs to the installed app's map provider, so the route matches the displayed map. The Mapbox app SHALL use Mapbox routing.

#### Scenario: Mapbox app computes a route
- **WHEN** a route is computed in the Mapbox app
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
The editor SHALL let the user set the simulation's speed multiplier and repeat mode (none, loop, or back-and-forth). For a static location, these settings and the travel mode SHALL be hidden.

#### Scenario: Changing the repeat mode
- **WHEN** the user selects back-and-forth
- **THEN** the simulation uses back-and-forth when it is started from this editor or after saving

#### Scenario: Static location
- **WHEN** only the source is set
- **THEN** the travel mode, speed multiplier, and repeat mode controls are hidden

### Requirement: Saving and unsaved changes
The editor SHALL let the user save the simulation under a name, and SHALL ask whether to save or discard unsaved changes when the user leaves the editor.

#### Scenario: Leaving with unsaved changes
- **WHEN** the user leaves the editor with unsaved changes
- **THEN** the system asks whether to save or discard them

### Requirement: Start and control from the editor
The editor SHALL let the user start a simulation from its current state, saved or not, as soon as a source is set, and SHALL show the simulated position and the simulation controls while it is running.

#### Scenario: Starting a static location
- **WHEN** the user starts a simulation with only a source set
- **THEN** the device location is mocked at the source

#### Scenario: Starting an unsaved simulation
- **WHEN** the user starts a simulation that has not been saved yet
- **THEN** the simulation starts using the editor's current values

#### Scenario: Watching a running simulation
- **WHEN** the editor shows the simulation that is currently running
- **THEN** the map shows the current simulated position moving along the route
