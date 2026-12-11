# Research notes

Consulted public sources (2026-12-10):
- OpenJFX docs https://openjfx.io/openjfx-docs/ and release notes https://github.com/openjdk/jfx/blob/master/doc-files/release-notes-25.md — JavaFX 25 requires JDK 23+, use JDK 25. Optional SwingNode host avoids untested full migration here.
- SQLite JDBC https://github.com/xerial/sqlite-jdbc — cross-platform native driver distribution, Apache 2.0; prefer JDBC local single connection.
- JNA https://github.com/java-native-access/jna — dual LGPL/Apache 2.0, Win32 mappings, future isolated adapter.
- Lively https://github.com/lively-community/lively — existing Windows live-wallpaper reference, GPLv3; architecture inspiration only, no code or assets copied.
- Maven Wrapper https://maven.apache.org/tools/wrapper/ — official wrapper design. Custom fallback here because distribution unreachable. Verified pin text at https://archive.apache.org/dist/maven/maven-3/3.9.11/binaries/apache-maven-3.9.11-bin.zip.sha512.

Dependency versions are pinned for reproducibility, not guaranteed latest or vulnerability-free. Full resolved transitive audit, SPDX SBOM, maintenance and commercial licence review remain release gates.
