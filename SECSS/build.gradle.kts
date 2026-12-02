plugins {
    id("com.android.application") version "8.6.1" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
}

val buildRoot = File(gradle.gradleUserHomeDir, "secss-builds/${rootProject.name}")

allprojects {
    val projectBuildPath = if (path == ":") "root" else path.drop(1).replace(':', File.separatorChar)
    layout.buildDirectory.set(File(buildRoot, projectBuildPath))
}
