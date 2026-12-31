set -e
mkdir -p androidApp/src/test/kotlin/x; cp shots/widgettest/WidgetShots.kt androidApp/src/test/kotlin/x/
sed -i 's/^internal fun parseHomeCatalog/fun parseHomeCatalog/' shared/src/commonMain/kotlin/com/billsplitter/app/feature/household/data/HomeCatalogParser.kt
cat >> androidApp/build.gradle.kts <<'EOF'
android { testOptions { unitTests { isIncludeAndroidResources = true; all { it.testLogging { exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL } } } } }
dependencies { testImplementation("junit:junit:4.13.2"); testImplementation("org.robolectric:robolectric:4.16") }
EOF
