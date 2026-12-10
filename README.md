# ThinkARKit for Android

ThinkARKit for Android, the Android SDK for ThinkAR glasses. The libraries are served from
the Maven repository at `https://maven.thinkar.com`; each GitHub release here also has the
AARs attached.

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven {
            url = uri("https://maven.thinkar.com")
            content { includeGroup("com.thinkar") }
        }
    }
}

// app/build.gradle.kts
dependencies {
    implementation("com.thinkar:thinkarkit-android:X.Y.Z")
}
```

No account or token is needed. A published version is never changed.

`Examples/ThinkARSample` is a sample app with one screen per feature, built on this release.

`skills/thinkarkit-integration/` is a skill that teaches a coding agent to add ThinkARKit to an
app, or move an app to it. Copy the folder into your agent's skills folder (for Claude Code,
`.claude/skills/`), or point the agent at its `SKILL.md`.

## Checking the signatures

Each file is GPG-signed with the key in `thinkarkit-android-signing-key.asc`. Its
fingerprint is:

```
D405F70853DCD334BA10FC3DF6007797D5B1FA94
```

Gradle can check every ThinkARKit file against it on each build (dependency verification).
The key is not on a public key server, so give Gradle a copy: save
`thinkarkit-android-signing-key.asc` from this repository as
`gradle/verification-keyring.keys` and commit it. Then:

```xml
<!-- gradle/verification-metadata.xml -->
<verification-metadata>
  <configuration>
    <verify-signatures>true</verify-signatures>
    <keyring-format>armored</keyring-format>
    <trusted-keys>
      <trusted-key id="D405F70853DCD334BA10FC3DF6007797D5B1FA94" group="com.thinkar"/>
    </trusted-keys>
  </configuration>
</verification-metadata>
```

Run `./gradlew --write-verification-metadata pgp,sha256 --export-keys help` once to fill in
your other dependencies and add their keys to the keyring, then commit both files. A file not
signed by this key then fails the build.

The partner guide (permissions, the foreground service on Google Play, data safety) ships as
this repository's `GUIDE.md`, and the API reference as each version's javadoc jar. This
repository is written by ThinkAR's release workflow: changes made here by hand are lost.
