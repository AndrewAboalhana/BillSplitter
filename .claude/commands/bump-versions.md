---
description: Upgrade Kotlin/CMP/AGP/Gradle/libs safely
---
Check current stable versions (web search), update `gradle/libs.versions.toml` and `gradle/wrapper/gradle-wrapper.properties` one group at a time (Kotlin+CMP+compose compiler together; AGP+Gradle together; then libs), run `:shared:testAndroidHostTest`, `:androidApp:assembleDebug`, and push to let CI compile iOS. Never bump everything in one commit.
