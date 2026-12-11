# 0.2 verification
Environment: Linux x86_64, OpenJDK 21.0.12.1, Xvfb. Java 25, Maven/JavaFX, SQLite runtime, Windows native APIs and .NET helper not verified here. Tests are assertions against isolated temp profiles. FFT tests use generated sine samples, not Windows capture.

- `./build-offline.sh test`: 31 checks passed: previous 20 + FFT bass/treble/silence, resource loading, particle cap, winter rendering, corrupt image rejection, persisted density/city, coordinate rounding and weather parser fixture.
- Linux GUI startup and graceful `--smoke` shutdown tested with Xvfb. Actual screenshot captured using PIL ImageGrab. ImageMagick import failed (no X11 delegate); alternate screenshot capture succeeded.
- No Windows audio, live location, actual Open-Meteo request or Windows packaging tests performed.
- No reliable sustained CPU/GPU/RAM benchmark; early startup RSS observation around 121 MiB with default heap cap, not representative of target laptop.
Normal and safe-mode final smoke commands exited successfully.
