---
name: windows-media
description: Implement and verify Windows media, WASAPI and Java audio analysis.
---
Use GSMTC current sessions, report unsupported actions, and ensure the native process exits on stdin EOF or app shutdown. Require explicit playback-capture consent; use default playback endpoint only, never microphone. Bound PCM frames, test FFT with sine/silence, smooth effects and decay to zero. No audio files or network. Build with dotnet publish and verify actual Spotify/browser/player behavior on Windows; do not represent fixtures as live data.
