// BEGIN ANDROID STUDIO CHANGE
// With the 251 merge there are updates to the shared file ../contrib-configuration/settings.gradle.kts, but this build
// file for protobuf was not updated in tandem. That means, unfortunately, that it's currently broken. This is tracked
// with https://youtrack.jetbrains.com/issue/IJPL-180006.
//
// In the meantime, including the "old" version of that file here allows the build to work like it used to.
repositories {
  mavenCentral()
  maven("https://cache-redirector.jetbrains.com/intellij-dependencies")
  maven("https://www.jetbrains.com/intellij-repository/snapshots")
  maven("https://packages.jetbrains.team/maven/p/grazi/grazie-platform-public")
  maven("https://download.jetbrains.com/teamcity-repository")
}

rootProject.extensions.add("gradle.version", "8.5")

rootProject.extensions.add("kotlin.jvmTarget", "17")
rootProject.extensions.add("kotlin.freeCompilerArgs", listOf("-Xjvm-default=all"))

rootProject.extensions.add("java.sourceCompatibility", "17")
rootProject.extensions.add("java.targetCompatibility", "17")
// END ANDROID STUDIO CHANGE

/**
 * Initialize this property in a specific Gradle task to determine the plugin runtime layout
 * that is different for various compatible IDEs
 */
//val defaultPluginRunMode = ProtobufPluginLayout.ProtobufInIdeaUltimateWithGoAndPython("2024.1", "241.14494.240")
val defaultPluginRunMode = ProtobufPluginLayout.ProtobufCoreTestsInIdeaCommunity("2024.3")

plugins {
  id("java")
  id("org.jetbrains.kotlin.jvm")
  id("org.jetbrains.intellij")
}

dependencies {
  implementation("com.google.protobuf:protobuf-java-util:3.24.4")
  implementation("com.google.truth:truth:0.42")
}

intellij {
  pluginName.set("protobuf")
  // BEGIN ANDROID STUDIO CHANGE
  // Set the IDE type to Studio and use a local instance coming from the build.
  type.set("AI")
  localPath.set("${project.findProperty("injectedMavenRepo")}") // TODO(b/443297487): switch back to compiling against Studio.
  // END ANDROID STUDIO CHANGE
  plugins.set(defaultPluginRunMode.pluginDependencies)
}

sourceSets {
  sourceSets {
    main {
      kotlin.srcDirs(defaultPluginRunMode.sourcesDirs)
      java.srcDirs(defaultPluginRunMode.sourcesDirs)
      resources.srcDirs(defaultPluginRunMode.resourcesDirs)
    }
    test {
      kotlin.srcDirs(defaultPluginRunMode.testSourcesDirs)
      java.srcDirs(defaultPluginRunMode.testSourcesDirs)
      resources.srcDirs(defaultPluginRunMode.testResourcesDirs)
    }
  }
}

tasks {
  val manipulatePluginXml by registering {
    dependsOn(named("processResources"))
    doLast {
      val fileToChange = file("build/resources/main/META-INF/plugin.xml")
      val newPluginXmlText =
        fileToChange.readText().replace(
          "(?s)<content\\b[^>]*>(.*?)</content>".toRegex(),
          """
                    <content>
                      ${defaultPluginRunMode.pluginXmlContents.joinToString(separator = "\n") { module -> "<module name=\"$module\"/>" }}
                    </content>
                    """.trimIndent()
        )
      fileToChange.writeText(newPluginXmlText)
    }
  }
  named("buildPlugin") {
    dependsOn(manipulatePluginXml)
  }
  named("runIde") {
    dependsOn(manipulatePluginXml)
  }
  named("test") {
    dependsOn(manipulatePluginXml)
  }
  test {
    systemProperty("ij.protoeditor.test.home.path", "${rootProject.rootDir}")
  }
  buildSearchableOptions {
    enabled = false
  }
  compileKotlin {
    kotlinOptions.jvmTarget = ext("kotlin.jvmTarget")
    @Suppress("UNCHECKED_CAST")
    kotlinOptions.freeCompilerArgs = rootProject.extensions["kotlin.freeCompilerArgs"] as List<String>
  }
  java {
    sourceCompatibility = JavaVersion.toVersion(ext("java.sourceCompatibility"))
    targetCompatibility = JavaVersion.toVersion(ext("java.targetCompatibility"))
  }
  wrapper {
    gradleVersion = "8.5"
  }
  runIde {
    autoReloadPlugins.set(false)
  }
  // BEGIN ANDROID STUDIO CHANGE
  // The :buildPlugin task does not drop its binary into a location accessible from Bazel,
  // so we need a task to do that manually.
  register<Copy>("buildPluginFromBazel") {
    dependsOn(":buildPlugin")
    from("build/libs/protobuf.jar")
    into(System.getenv("BUILD_DIR"))
  }
  // The following tasks are needed to either define tasks explicitly or set default values
  // so that the gradle build running from gradle works without fetching any external deps.
  prepareSandbox {}
  instrumentCode {
    // This version must be in sync with the `java-compiler-ant-tasks` dependency specified
    // in //tools/vendor/google/aswb/third_party/java/jetbrains/protobuf:maven_dependencies.
    compilerVersion = "243.22562.145"
  }
  runPluginVerifier {
    downloadDir = ""
  }
  // END ANDROID STUDIO CHANGE
}

fun ext(name: String): String {
  return rootProject.extensions[name] as? String ?: error("Property `$name` is not defined")
}

sealed class ProtobufPluginLayout(
  val baseIDE: String,
  val baseIDEVersion: String,
  val pluginDependencies: List<String>,
  val pluginXmlContents: List<String>,
  val sourcesDirs: Array<String>,
  val resourcesDirs: Array<String>,
  val testSourcesDirs: Array<String>,
  val testResourcesDirs: Array<String>
) {
  abstract class ProtobufCoreWithIjPlatform(
    baseIDE: String,
    baseIDEVersion: String,
    pluginDependencies: List<String>,
    pluginXmlContents: List<String>,
    sourcesDirs: Array<String>,
    resourcesDirs: Array<String>,
    testSourcesDirs: Array<String>,
    testResourcesDirs: Array<String>
  ) : ProtobufPluginLayout(
    baseIDE,
    baseIDEVersion,
    pluginDependencies,
    pluginXmlContents,
    sourcesDirs + arrayOf("protoeditor-core/src", "protoeditor-core/gen"),
    resourcesDirs + arrayOf("resources", "protoeditor-core/resources"),
    testSourcesDirs + arrayOf("protoeditor-core/test"),
    testResourcesDirs + arrayOf("protoeditor-core/testData")
  )

  class ProtobufInIdeaUltimateWithGoAndPython(majorIdeVersion: String, latestCompatiblePluginsVersion: String) :
    ProtobufCoreWithIjPlatform(
      "IU",
      majorIdeVersion,
      listOf(
        "com.intellij.java",
        "org.jetbrains.plugins.go:$latestCompatiblePluginsVersion",
        "Pythonid:$latestCompatiblePluginsVersion"
      ),
      listOf("intellij.protoeditor.go", "intellij.protoeditor.python", "intellij.protoeditor.jvm"),
      arrayOf("protoeditor-jvm/src"),
      arrayOf("protoeditor-jvm/resources"),
      arrayOf("protoeditor-jvm/test"),
      arrayOf("protoeditor-jvm/testData")
    )

  class ProtobufCoreTestsInIdeaCommunity(majorIdeVersion: String) :
    ProtobufCoreWithIjPlatform(
      "IC",
      majorIdeVersion,
      listOf(
        "com.intellij.java",
      ),
      listOf("intellij.protoeditor.jvm"),
      arrayOf("protoeditor-jvm/src"),
      arrayOf("protoeditor-jvm/resources"),
      arrayOf("protoeditor-jvm/test"),
      arrayOf("protoeditor-jvm/testData")
    )
}
