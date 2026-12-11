# DAYFLOW 6
A live winter wolf wallpaper behind your Windows icons, with real interactive glass widgets on the desktop.

| Do this | To |
|---|---|
| `setup.cmd` | build and test everything once (needs JDK 25; .NET SDK for the music helper) |
| `start-dayflow.cmd` | start DAYFLOW, then press **Win + D** |
| `stop-dayflow.cmd` | stop it and return to your normal wallpaper |
| `diagnose.cmd` | see what is attached, running and logged |
| `safe-mode.cmd` | start without animation, music or network |
| `package-windows.cmd` | build the portable zip (no Java needed to run it) |

Right-click any widget for **Edit layout**: drag to move, drag the corner to resize, right-click again to finish. The wolf in the system tray has everything else.
Your data stays in `%LOCALAPPDATA%\DAYFLOW\offline`. Music, sound reaction, weather and location are off until you turn them on.
The glass is simulated from DAYFLOW's own blurred wallpaper; it is not an Apple or Windows system material.
