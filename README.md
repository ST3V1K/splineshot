# SplineShot

Smooth cinematic camera paths for Paper servers, powered by spline interpolation.

## Modules

| Module | Artifact | Description |
|--------|----------|-------------|
| `splineshot-lib` | `me.st3v1k.splineshot:splineshot-lib` | Pure Java — spline math, keyframes, path model |
| `splineshot-api` | `me.st3v1k.splineshot:splineshot-api` | Public API for other plugins to integrate |
| `splineshot-plugin` | `me.st3v1k.splineshot:splineshot-plugin` | Paper plugin — commands, camera engine, storage |

## Requirements

- Java 25
- Paper 1.21.1+

## Building

```bash
./gradlew shadowJar
```
