import java.util.Properties

// Google Play builds pass -Pondalune.playStore=true: Play delivers updates, so no GitHub update
// check or APK installer, and none of the permissions Play only grants to other kinds of apps.
val playStore: Boolean = providers.gradleProperty("ondalune.playStore").orNull?.toBoolean() ?: false

// F-Droid builds pass -Pondalune.selfUpdate=false: no GitHub update check and no APK installer.
val selfUpdate: Boolean = !playStore &&
  (providers.gradleProperty("ondalune.selfUpdate").orNull?.toBoolean() ?: true)

// Google Cast needs Google's own Cast SDK and Play Services, neither of which a reproducible
// F-Droid build can carry. Cast rides with the GitHub build, which is the same build that carries
// the updater, so -Pondalune.selfUpdate=false turns both off together. -Pondalune.cast= overrides
// that either way. Everything behind it is guarded by BuildConfig.CAST and lives in src/cast or
// src/noCast, so the app is whole with or without it.
val cast: Boolean = providers.gradleProperty("ondalune.cast").orNull?.toBoolean() ?: selfUpdate
// YouTube Music as a source (unofficial API) rides with the GitHub build, like Cast: the F-Droid
// and Play builds never carry it. -Pondalune.ytm= overrides that either way, and settings.gradle.kts
// repeats this default for the JitPack repository. The code lives in src/ytm, with a stub of the
// same names in src/noYtm.
val ytm: Boolean = providers.gradleProperty("ondalune.ytm").orNull?.toBoolean() ?: selfUpdate

/**
 * Release signing, never committed. Locally it comes from `keystore.properties` in the project
 * root (git-ignored); in CI from the ONDALUNE_KEYSTORE_* environment variables. Without either,
 * release builds are left unsigned (F-Droid and other rebuilders sign them themselves).
 */
val releaseSigning: Map<String, String>? = run {
  val file = rootProject.file("keystore.properties")
  when {
    file.exists() -> Properties().apply { file.inputStream().use(::load) }
      .let { p -> p.stringPropertyNames().associateWith { p.getProperty(it) } }
    System.getenv("ONDALUNE_KEYSTORE_FILE") != null -> mapOf(
      "storeFile" to System.getenv("ONDALUNE_KEYSTORE_FILE"),
      "storePassword" to System.getenv("ONDALUNE_KEYSTORE_PASSWORD").orEmpty(),
      "keyAlias" to System.getenv("ONDALUNE_KEY_ALIAS").orEmpty(),
      "keyPassword" to System.getenv("ONDALUNE_KEY_PASSWORD").orEmpty()
    )
    else -> null
  }
}

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
}

// Resolve Robolectric's runtime SDK jars through Gradle in CI, before any test worker starts.
// Jars are deliberately not on the test classpath: Robolectric loads each in its own sandbox.
// Keep these coordinates in sync with DefaultSdkProvider in Robolectric and our @Config SDKs.
if (providers.gradleProperty("ondalune.ciRobolectric").orNull == "true") {
  check(libs.versions.robolectric.get() == "4.16.1") {
    "Update the CI Robolectric SDK coordinates when upgrading Robolectric."
  }
  val sdkVersions = listOf(
    "9-robolectric-4913185-2-i7",   // API 28
    "11-robolectric-6757853-i7",   // API 30
    "12-robolectric-7732740-i7",   // API 31
    "16-robolectric-13921718-i7"   // API 36 (also used for resources)
  )
  val sdkJars = sdkVersions.map { version ->
    // Separate configurations prevent Gradle from selecting just the newest of these versions.
    configurations.detachedConfiguration(
      dependencies.create("org.robolectric:android-all-instrumented:$version")
    ).apply { isTransitive = false }
  }
  val sdkDir = layout.buildDirectory.dir("robolectric-sdks")
  val prepareSdk = tasks.register<Sync>("prepareRobolectricSdk") {
    group = "verification"
    description = "Resolve the Android SDK jars used by Robolectric tests."
    sdkJars.forEach { from(it) }
    into(sdkDir)
  }
  tasks.withType<Test>().configureEach {
    dependsOn(prepareSdk)
    inputs.dir(sdkDir)
    systemProperty("robolectric.dependency.dir", sdkDir.get().asFile.absolutePath)
  }
}

// CI runs these stages in order; an ordinary local test run still includes every test.
tasks.withType<Test>().configureEach {
  val integrationTests = listOf(
    "*LyricsIndexTest", "*LyricsSearchFlowTest", "*LyricSearchScreenTest",
    "*ServerLyricsIndexIntegrationTest", "*LyricsSearchIntroScreenTest",
    "*EngineEqTest", "*SourceFilterTest", "*ServerSaveTest", "*YouTubeMusicSourceIntegrationTest", "*InnerTubeSecurityTest",
    "*DatabaseMigrationTest", "*RecipeFixturesTest", "*LookFixturesTest", "*ThemeBackupIntegrationTest", "*ThemeImportIntegrationTest", "*SoundProfileControllerTest", "*BackupTest",
    "*RecipeStorageIntegrationTest", "*OpenSubsonicRecipeTest", "*EffectChainTest", "*LiveRecipeTest",
    "*EngineLoopTest", "*EngineStreamRecoveryTest", "*RecentlyAddedIntegrationTest", "*RememberedLoopTest", "*LoopControllerTest", "*LoopShortcutIntegrationTest", "*SoundShortcutsTest",
    "*ThemeEngineIntegrationTest", "*HeroLayoutIntegrationTest", "*LaunchRevealIntegrationTest", "*NavigationPlacementIntegrationTest",
    "*RemixIntegrationTest", "*PageControlsIntegrationTest", "*PageRowsIntegrationTest",
    "*NavigationBallIntegrationTest", "*WholeAppIntegrationTest", "*TabletDeskIntegrationTest"
  )
  filter {
    when (providers.gradleProperty("testStage").orNull) {
      "unit" -> {
        integrationTests.forEach { excludeTestsMatching(it) }
        excludeTestsMatching("*PerformanceTest")
      }
      "integration" -> integrationTests.forEach { includeTestsMatching(it) }
      "perf" -> includeTestsMatching("*PerformanceTest")
    }
  }
}

android {
  namespace = "io.github.roggzuay.ondalune"
  compileSdk = 37

  defaultConfig {
    applicationId = "io.github.roggzuay.ondalune"
    minSdk = 24
    targetSdk = 36
    // Bump for every delivered update, including previews. F-Droid reads these literal values.
    versionCode = 490301
    versionName = "2.5.3.1-preview"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    buildConfigField("boolean", "SELF_UPDATE", selfUpdate.toString())
    buildConfigField("boolean", "PLAY_STORE", playStore.toString())
    buildConfigField("boolean", "CAST", cast.toString())
  }

  signingConfigs {
    if (releaseSigning != null) {
      create("release") {
        storeFile = file(releaseSigning.getValue("storeFile"))
        storePassword = releaseSigning.getValue("storePassword")
        keyAlias = releaseSigning.getValue("keyAlias")
        keyPassword = releaseSigning.getValue("keyPassword")
      }
    }
  }

  buildTypes {
    release {
      // R8-optimized and non-debuggable: debug builds run Compose several times slower.
      isMinifyEnabled = true
      isShrinkResources = true
      isCrunchPngs = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      if (ytm) proguardFiles("proguard-ytm.pro")
      signingConfig = signingConfigs.findByName("release")
    }
    // Test builds that install next to the release instead of updating it: own package and
    // launcher name ("Ondalune Preview", src/preview/res), release-optimized, debug-signed.
    create("preview") {
      initWith(getByName("release"))
      applicationIdSuffix = ".preview"
      versionNameSuffix = "-preview"
      signingConfig = signingConfigs.getByName("debug")
      matchingFallbacks += "release"
    }
  }
  compileOptions {
    // NewPipe contains Java records. AGP's debug dexer enables their global synthetics
    // consumer only for Java language levels >= 14; Java 17 keeps those records desugarable.
    sourceCompatibility = if (ytm) JavaVersion.VERSION_17 else JavaVersion.VERSION_11
    targetCompatibility = if (ytm) JavaVersion.VERSION_17 else JavaVersion.VERSION_11
    // NewPipe Extractor uses java.time and java.nio APIs that minSdk 24 lacks.
    isCoreLibraryDesugaringEnabled = ytm
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  // Exported Room schemas, so migration tests (Robolectric reads the debug assets) can build each old
  // version of the database. Debug builds only; release builds never carry them.
  sourceSets {
    getByName("debug").assets.srcDir("$projectDir/schemas")
    // One of these two is always compiled in, and they define the same names, so the rest of the
    // app never asks whether this build can cast.
    getByName("main").kotlin.srcDir(if (cast) "src/cast/java" else "src/noCast/java")
    // Their tests split the same way, so each build tests the code it actually ships.
    getByName("test").kotlin.srcDir(if (cast) "src/castTest/java" else "src/noCastTest/java")
    getByName("main").kotlin.srcDir(if (ytm) "src/ytm/java" else "src/noYtm/java")
    if (ytm) {
      getByName("test").kotlin.srcDir("src/ytmTest/java")
      getByName("test").resources.srcDir("src/ytmTest/resources")
    }
    when {
      playStore -> getByName("release").manifest.srcFile("src/playStore/AndroidManifest.xml")
      !selfUpdate -> getByName("release").manifest.srcFile("src/noSelfUpdate/AndroidManifest.xml")
    }
  }
  // No Google-encrypted dependency blob in the APK (F-Droid and IzzyOnDroid require this).
  dependenciesInfo {
    includeInApk = false
    includeInBundle = false
  }
}

ksp {
  arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
  if (cast) {
    implementation(libs.play.services.cast.framework)
    implementation(libs.androidx.mediarouter)
    // mediarouter already brings this in; naming it puts its theme on the compile path too, so
    // the route dialogs can be given an AppCompat context. Not in the build without Cast.
    implementation(libs.androidx.appcompat)
  }
  if (ytm) {
    implementation("com.github.TeamNewPipe:NewPipeExtractor:v0.27.1")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.1.5")
  }
  implementation(libs.androidx.work.runtime.ktx)
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.materialkolor)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.room.ktx)
  // Installs the bundled baseline profiles (Compose + app) on sideloaded installs.
  implementation("androidx.profileinstaller:profileinstaller:1.4.1")
  implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  // The lyric-search intro plays short recordings of the feature; Coil needs a GIF decoder.
  implementation(libs.coil.gif)
  implementation("dev.chrisbanes.haze:haze:1.7.3")
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.okhttp)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation(libs.androidx.room.testing)
  // Test only: a local HTTP server, so the ListenBrainz tests never touch the network.
  testImplementation(libs.okhttp.mockwebserver)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.espresso.intents)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  androidTestImplementation(libs.okhttp.mockwebserver)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
}
