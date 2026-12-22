# Donut Hub

Donut Hub is a client-side Fabric mod for Minecraft 26.2. Press **H** in-game
to open its interface.

## Requirements

- Minecraft 26.2
- Java 25 or newer
- Fabric Loader 0.19.3 or newer
- Fabric API 0.161.0+26.2

## Install

Download `donuthub-1.0.0.jar` from the latest GitHub Release and put it in your
Minecraft `mods` folder. Install Fabric Loader and Fabric API for Minecraft
26.2 as well.

## Build from source

Use Java 25 and Gradle 9.7.1, then run:

```sh
cd donut-hub-26.2
gradle build
```

The distributable mod jar is `build/libs/donuthub-1.0.0.jar`.

## Releases

Pushing a version tag such as `v1.0.0` builds the mod and publishes the jar as
a GitHub Release asset. Pull requests and pushes to `main` run the build and
upload a downloadable `donuthub-jar` artifact.
