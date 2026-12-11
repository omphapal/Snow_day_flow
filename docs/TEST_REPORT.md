# Test report, DAYFLOW 6.0, 10 December 2026
Machine: Windows 11 Pro build 26300, i7-8665U, 16 GB, Intel UHD 620, 1920x1080 at 150 %, Java 25.0.5.1. Isolated profile.

## Automated
`build-offline.cmd test`: SelfTest 31/31, DesktopTest 24/24.

## Live on the real desktop
| # | Test | Result |
|---|---|---|
| 1-6 | Start, Win+D, wolf behind icons, snow, icons and taskbar usable | Pass (attached under Progman, raised layout) |
| 7,8,12 | Clock, tasks, calendar, music, weather, notes, focus, dock visible | Pass |
| 9-11 | Add two tasks by typing in the widget, complete one, restart | Pass, all persisted |
| 14 | Start and pause focus; paused time survives restart | Pass |
| 15,16,18 | Media session: title, artist, album, art, progress, pause from widget | Pass with a purpose-built test player. **Spotify/browser not tested** |
| 17 | Sound reaction | WASAPI loopback ran and the visualizer drew, but too weakly. Auto-gain added afterwards is covered by unit test only. **Awaiting manual check** |
| 19 | Live Open-Meteo weather (Reykjavik) | Pass |
| 20 | City search | Lookup returns real results (Reykjavik); choosing one in the screen **awaits manual check** |
| 21 | Windows location permission and denial | **Awaiting manual check** |
| 13 | Create an event from the calendar | **Awaiting manual check** |
| 22,24,25 | Move a widget, restart, position kept | Pass |
| 23 | Resize a widget | **Awaiting manual check** (automated drag hit a Windows notification) |
| 26-29 | Maximised VS Code covers the widgets; they return with the desktop | Pass |
| 30 | Pause behind maximised window | Pass (0 fps). Fullscreen game not tested |
| 31 | Scaling / resolution change, Explorer restart, sleep | **Not tested**; recovery code exists |
| 32 | Safe mode | **Awaiting manual check** |
| 33,34 | Clean exit, desktop returns | Pass |
| 36 | Portable zip extracted to a path with spaces and parentheses, no JAVA_HOME | Pass: attached, helper found, clean stop, no orphan processes |
| - | All 14 Studio pages open | Pass, no errors logged. Individual controls mostly not clicked |
| 35 | Backup and restore | Pass (automated, isolated profile) |

## Bug found by live testing
Clicking a widget text field did not take keyboard focus, so typing went to the desktop. Fixed (`Win.activate`) and re-tested.
