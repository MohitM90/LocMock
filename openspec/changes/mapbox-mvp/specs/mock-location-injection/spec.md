# Spec Delta

## Purpose

Delivers simulated positions to other apps on the device as the system's current location, using platform mechanisms that work without Google Play Services.

## ADDED Requirements

### Requirement: Mock providers
While a simulation is active, the system SHALL publish each simulated position as a mock location on the GPS and network location providers, and on the fused location provider where the platform allows mocking it.

#### Scenario: Another app reads the location
- **WHEN** a simulation is running and another app requests the current location from the system
- **THEN** that app receives the simulated position

### Requirement: No Google Play Services dependency
In provider apps other than the Google Maps app, mock location injection SHALL work without Google Play Services installed and SHALL NOT depend on any Google Play Services library.

#### Scenario: Device without Google Play Services
- **WHEN** the Mapbox app runs a simulation on a device without Google Play Services
- **THEN** other apps using the platform location providers receive the simulated positions

### Requirement: Complete location data
Each published mock location SHALL include latitude, longitude, horizontal accuracy, speed, bearing, speed and bearing accuracy, wall-clock time, and elapsed real time since boot, so apps that validate location fields accept it.

#### Scenario: App validates location fields
- **WHEN** an app inspects a received mock location
- **THEN** the location has a time, elapsed real time, and accuracy set, and speed and bearing values that match the simulation

### Requirement: Continuous publishing while stationary
The system SHALL keep publishing the current position at least once per second while the simulation is paused, holding the destination, or holding a static location, so the mock location does not go stale.

#### Scenario: Holding the destination
- **WHEN** the simulation holds the destination
- **THEN** a fresh mock location at the destination is published at least once per second

#### Scenario: Static location
- **WHEN** a static location is active
- **THEN** a fresh mock location at the source is published at least once per second

### Requirement: Cleanup on stop
When a simulation is stopped, the system SHALL remove its mock providers so the device returns to real location data.

#### Scenario: Simulation stopped
- **WHEN** the simulation is stopped
- **THEN** apps on the device receive real location data again

### Requirement: Recovery from stale providers
Before publishing, the system SHALL remove mock providers left behind by a previous process that ended without cleanup.

#### Scenario: Start after the app was killed
- **WHEN** a simulation starts after the previous app process was killed during a simulation
- **THEN** the leftover mock providers are replaced and the new simulation's positions are published

### Requirement: Missing mock location permission
If LocMock is not the selected mock location app when publishing starts or while publishing, the system SHALL stop the simulation and report that the mock location app is not set.

#### Scenario: Mock location app changed during a simulation
- **WHEN** the user selects a different mock location app while a simulation is running
- **THEN** the simulation stops and the reported state names the missing mock location app setting
