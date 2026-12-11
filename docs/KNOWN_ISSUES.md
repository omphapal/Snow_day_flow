# Known issues
- Primary monitor only. Video wallpapers are not implemented.
- The desktop attachment relies on undocumented Explorer behaviour; a Windows update can break it. DAYFLOW then retries and leaves the normal wallpaper.
- Widgets cover desktop icons underneath them; move either one.
- Explorer restart, sleep/resume, DPI and resolution changes have recovery code but were not exercised.
- Windows notifications show "Java" as the sender when run from source.
- Unsigned: SmartScreen may warn. No Setup EXE: jpackage needs the WiX Toolset, which is not installed.
- Storage is the offline file; SQLite mode exists but is unverified here. Backups are not encrypted.
- Not built: Gmail/Outlook, online calendars, GitHub, MCP server, rich text editor, infinite canvas, knowledge graph, flashcards, book discovery, verified stories, SQL/API tools, prompt and note version history.
