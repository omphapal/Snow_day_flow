---
name: native-desktop
description: Change or debug DAYFLOW's wallpaper attachment, desktop widget windows, z-order, Win+D behaviour or packaging on Windows.
---
Start with `diagnose.cmd`; it prints the attachment, frame rate, every widget window and the log. Code: `Win.java` (Win32 via FFM), `App.guard` (z-order, pausing, recovery), `Widget.java` (windows, focus, editing).
On Windows 11 24H2+ Progman has WS_EX_NOREDIRECTIONBITMAP: the wallpaper must be a layered child of Progman between SHELLDLL_DefView and WorkerW. Older layouts use the empty WorkerW sibling.
Render in device pixels (reset the Graphics transform); widgets lay out in logical pixels. Keep `-Dsun.java2d.d3d=false`.
Verify with Win+D, a maximised app, a restart and `stop-dayflow.cmd`, using a temporary `--data=` profile. Confirm the foreground window is DAYFLOW before sending keystrokes.
