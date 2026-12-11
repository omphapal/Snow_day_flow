# Decisions

1. Keep Java primary; Java 25 in Maven, Java 21-compatible offline source to allow actual tests here. No Electron or web server.
2. Use Swing/Java2D fallback rather than deliver a broken JavaFX-only build. Experimental FX SwingNode host optional, not fully native FX UI.
3. SQLite preferred for Maven profile; offline snapshots explicitly separate, not silent fallback on JDBC failure.
4. Do not implement undocumented WorkerW calls without Windows verification; companion and export instead. JNA dependency declared only for future adapter.
5. Use original procedural art and system font, no scraped assets. Small feature slices with real actions instead of fake panels.
6. Custom source Maven bootstrap pinned with official SHA-512 because official wrapper files unavailable locally. Replace with upstream official wrapper after verified access if desired.
