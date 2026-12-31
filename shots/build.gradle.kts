plugins { kotlin("jvm") version "2.4.21"; id("org.jetbrains.compose") version "1.12.2"; id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" }
dependencies { implementation(compose.desktop.currentOs); implementation("org.jetbrains.compose.material3:material3:1.12.0-alpha03"); implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0") }
compose.desktop { application { mainClass = "stub.MainKt" } }
