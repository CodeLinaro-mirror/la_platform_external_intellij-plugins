// Copyright 2000-2024 JetBrains s.r.o. Use of this source code is governed by the Apache 2.0 license that can be found in the LICENSE file.

buildscript {
  // BEGIN ANDROID STUDIO CHANGE
  // With the 251 merge there are updates to the shared file ../contrib-configuration/common.gradle.kts, but this build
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
    maven("https://oss.sonatype.org/content/repositories/snapshots/")
    gradlePluginPortal()
  }

  pluginManagement {
    plugins {
      id("java")
      id("org.jetbrains.kotlin.jvm") version "2.1.0"
      id("org.jetbrains.intellij") version "1.16.0"
    }
  }
  // END ANDROID STUDIO CHANGE
}
