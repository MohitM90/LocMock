# Spec Delta

## Purpose

Moves a simulated position along a computed route over time at realistic speeds, under the user's control, so location-aware apps can be tested with continuous, plausible movement.

## ADDED Requirements

### Requirement: Single active simulation
At most one simulation SHALL be active at a time. Starting a simulation while another is active SHALL stop the active one first.

#### Scenario: Starting a second simulation
- **WHEN** a simulation is started while another simulation is active
- **THEN** the active simulation is stopped and the new one starts

### Requirement: Route computed at start
Starting a simulation that has a target SHALL compute its route before movement begins. If the route cannot be computed, the simulation SHALL NOT start and the failure reason SHALL be reported.

#### Scenario: Route computation fails at start
- **WHEN** a simulation with a target is started without network access
- **THEN** the simulation does not start and the reported state names the network failure

### Requirement: Static location
A simulation without a target SHALL hold its source without computing a route, producing a position at least once per second with a speed of zero. Pause, resume, faster, and slower SHALL NOT apply to it.

#### Scenario: Starting a static location
- **WHEN** a simulation with only a source is started, even without network access
- **THEN** positions at the source are produced with a speed of zero and the state is stationary

#### Scenario: Speed control on a static location
- **WHEN** faster, slower, pause, or resume is requested for a static location
- **THEN** the request is rejected as not applicable and the simulation is unchanged

### Requirement: Position updates
While a simulation is active, the system SHALL produce a new simulated position at least once per second, including the coordinates, the direction of travel, and the current speed.

#### Scenario: Moving along the route
- **WHEN** a simulation is running
- **THEN** each new position lies on the route, further along than the previous one, with the direction of travel matching the route

### Requirement: Driving speed
In driving mode, the simulated speed at 1x SHALL follow the speed the routing provider reports for the current part of the route. Where no speed is reported for a part, it SHALL use the route's average speed.

#### Scenario: Different speeds per road
- **WHEN** a driving route passes a road with a lower reported speed than the previous road
- **THEN** the simulated speed decreases when the position enters that road

### Requirement: Walking speed
In walking mode, the simulated speed at 1x SHALL be a constant 5 km/h.

#### Scenario: Walking at 1x
- **WHEN** a walking simulation runs at 1x
- **THEN** the reported speed is 5 km/h

### Requirement: Speed multiplier
The simulated speed SHALL be multiplied by the speed multiplier, which SHALL be one of 0.25x, 0.5x, 1x, 2x, 4x, 8x, or 16x, with 1x as the default. Faster and slower SHALL move to the next higher or lower step, staying at the highest or lowest step at the bounds.

#### Scenario: Faster
- **WHEN** faster is requested while running at 2x
- **THEN** the multiplier becomes 4x and the simulated speed doubles

#### Scenario: Upper bound
- **WHEN** faster is requested at 16x
- **THEN** the multiplier stays at 16x

#### Scenario: Changing the multiplier while running
- **WHEN** the multiplier changes during a simulation
- **THEN** the position continues from where it is, without jumping, at the new speed

### Requirement: Pause and resume
The system SHALL let a running simulation be paused and resumed. While paused, the simulated position SHALL stay unchanged with a speed of zero.

#### Scenario: Pausing
- **WHEN** the simulation is paused
- **THEN** positions continue to be produced at the paused location with a speed of zero

#### Scenario: Resuming
- **WHEN** a paused simulation is resumed
- **THEN** movement continues from the paused location at the current multiplier

### Requirement: End of route without repeat
With repeat mode none, when the simulated position reaches the end of the route, the simulation SHALL hold the destination with a speed of zero and keep producing positions until it is stopped. It SHALL NOT stop on its own.

#### Scenario: Destination reached
- **WHEN** a simulation with repeat mode none reaches the end of the route
- **THEN** positions continue to be produced at the destination with a speed of zero and the state shows that the destination was reached

### Requirement: Loop mode
With repeat mode loop, when the simulated position reaches the end of the route, the simulation SHALL continue from the start of the route.

#### Scenario: Loop restart
- **WHEN** a looping simulation reaches the end of the route
- **THEN** the next position is at the start of the route and movement continues

### Requirement: Back-and-forth mode
With repeat mode back-and-forth, when the simulated position reaches either end of the route, the simulation SHALL continue along the same route in the opposite direction.

#### Scenario: Turning around at the destination
- **WHEN** a back-and-forth simulation reaches the end of the route
- **THEN** it continues back toward the start along the same route, with the direction of travel reversed

### Requirement: Stopping
The simulation SHALL end only when it is stopped explicitly or the app process ends.

#### Scenario: Stop requested
- **WHEN** stop is requested
- **THEN** the simulation ends and no further positions are produced

### Requirement: Observable simulation state
The system SHALL expose the simulation state (idle, preparing, running, paused, stationary, destination reached, or failed with a reason) together with the current multiplier, repeat mode, simulated position, and the name of the running simulation if it is saved.

#### Scenario: Observing state
- **WHEN** a running simulation is paused
- **THEN** observers see the state change from running to paused
