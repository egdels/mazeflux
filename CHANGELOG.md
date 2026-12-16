# Changelog

All notable changes to this project are documented in this file. The
format is based on
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [1.0.0]

The first release, on F-Droid (Android) and for Windows, macOS and
Linux.

### Added

* Ten generated neon mazes; after the tenth the game goes on in loops
  of ten, with the mazes flipped and the chasers smarter
* Flux, the player, and four chasers with their own way of hunting:
  Klotz charges straight at you, Pfeil cuts you off ahead, Zwick
  closes in from the other side, Funkel roams and charges on sight
* Flow: eating dots without a gap raises a multiplier up to ×5
* Energy orbs make the chasers edible for a few seconds; every further
  chaser eaten in a row is worth more
* Bonus gems appear twice per maze a few steps ahead of you
* Endgame: when few dots are left, they are drawn in and swept up so
  the last ones are quick to get
* An extra life every 20,000 points
* Android: swipe controls that react while the finger is still moving
  and take corners by themselves; haptics where the device supports
  them
* Desktop: cursor keys or WASD, keyboard choice of the buttons on the
  pause and game-over cards, landscape window
* Illustrated guide, level selection of the mazes reached, local best
  list, settings for sound, haptics and screen shake
* New app icon with a monochrome layer for themed icons
* Packages: F-Droid; `.msi` and portable `.zip` for Windows; `.dmg` for
  macOS (Apple silicon and Intel); `.deb` and portable `.tar.gz` for
  Linux (x86_64 and arm64); a `.jar` package for any Java 17 or newer
* Fully offline: no permissions, no network, no ads, no telemetry; all
  graphics are painted in code, all sounds synthesised by a script in
  this repository
