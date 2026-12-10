# v0.2.0 validation record

Executed locally:
- Kotlin CLI 1.9.0 compiled dependency-free `Core.kt` and `tools/CoreChecks.kt`: 11/11 checks passed (authentication, URL validation, playback time, salt, endpoint selection, network quality, failover/HTTPS rule, decade range, retry backoff and account scope).
- Kotlin PSI grammar parsing of all `.kt` and `.kts` files: passed. Grammar validation is not dependency resolution or Android type checking.
- Manifest/resource XML parsing, workflow YAML parsing, ZIP integrity and original-source file preservation checked.

Not executed: full Gradle Android build, JUnit and MockWebServer suite, live Navidrome integration, emulator or physical-device playback. No Android SDK or Gradle installation is available here. CI runs the complete JVM test suite and debug APK build. MockWebServer tests are simulated API integration tests, not live server tests. Test device behavior before treating this version as stable.
