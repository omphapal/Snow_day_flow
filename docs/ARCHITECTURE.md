# Architecture (6.0)
One Java 25 process owns everything; one `Engine` holds the only copy of state, and every saved change calls `Engine.onChange`, so wallpaper, widgets and Studio cannot disagree.

| Layer | Code | How |
|---|---|---|
| Wallpaper | `App`, `Scene`, `Win` | An undecorated AWT window is re-parented behind the icons (raised-desktop Progman layout or classic WorkerW) using Win32 through the Java FFM API. `dayflow-render` draws CPU frames. |
| Widgets | `Widget`, `Widgets`, `Glass` | One translucent tool window per widget. Non-focusable unless a text field is clicked. |
| Studio | `Studio`, `Forms` | Swing window, pages built when opened. |
| Windows media | `native/DayflowMedia` | Child process, tab-separated lines over stdio. Metadata, artwork, transport, optional WASAPI loopback, one-shot location. |

`App.guard()` runs every 200 ms: if Win+D has placed the desktop above the widgets they are made topmost; when a normal app takes the foreground they return to the bottom. It also pauses rendering behind maximised/fullscreen windows and the lock screen, and rebuilds the wallpaper after Explorer, resolution or z-order changes.
Scripts talk to the running app through `command.txt` / `status.txt` / `dayflow.pid` in the profile folder.
