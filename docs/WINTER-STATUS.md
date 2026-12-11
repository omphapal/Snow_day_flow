# Status matrix (6.0)
IV = implemented and verified live or by test. IU = implemented, unverified. P = partial. N = not implemented. Evidence: TEST_REPORT.md.

| Area | Status | Where / gap |
|---|---|---|
| Native wallpaper behind icons | IV | Win.attach, App |
| Recovery: Explorer, display, sleep | IU | App.guard |
| Multi-monitor, video wallpaper | N | |
| Widgets: visible, clickable, move, persist, hide | IV | Widget, Widgets |
| Widget resize, transparency, snapping, dark theme | IU | Widget, Studio |
| Clock, Tasks, Focus, Music, Weather, Dock | IV | Widgets |
| Calendar, Notes, Progress, System monitor | IU | visible; editing not exercised live |
| Winter scene, aurora, fog, meteors, nebula, snow | IV | Scene, tools/make-winter-art.py |
| Media metadata, art, pause | IV (test player) | DayflowMedia, MediaBridge |
| Sound-reactive scene, 8 visualizers | IU | Scene.visualizer |
| Weather; city search; Windows location | IV; IU; IU | WeatherService, Studio |
| Scene studio: sliders, presets, undo, import/export | IU | Studio.wallpaper |
| Habits, goals, insights, reminders | IU | Studio |
| Notes | P | plain text/Markdown, no rich text or versions |
| Prompts (variables), snippets, projects, JSON, regex, encode | P | Studio.create |
| Learning, library | P | simple records |
| Email, online calendars, GitHub, MCP, canvas, stories | N | ROADMAP |
| SQLite | IU | offline file is the default |
| Portable package | IV | package-windows.cmd |
| Setup EXE, signing | Blocked | needs WiX / certificate |
