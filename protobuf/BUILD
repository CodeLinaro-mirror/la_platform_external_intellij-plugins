filegroup(
    name = "build_gradle_kts",
    srcs = ["build.gradle.kts"],
    visibility = ["//visibility:public"],
)

filegroup(
    name = "gradle_build_files",
    srcs = [
        "build.gradle.kts",
        "gradlew",
        "gradlew.bat",
        "intellij.protoeditor.iml",
        "plugin-content.yaml",
        "settings.gradle.kts",
    ] + glob(["resources/META-INF/*"]),
    visibility = ["//visibility:public"],
)
