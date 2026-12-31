import java.nio.file.Files
import java.nio.file.Path

plugins {
    application
    id("org.graalvm.buildtools.native") version "1.1.21"
}

dependencies {
    implementation(project(":flowik-swing"))
    implementation("com.formdev:flatlaf:3.7.1")
    implementation("com.formdev:flatlaf-intellij-themes:3.7.1")
    implementation("org.kordamp.ikonli:ikonli-swing:12.4.0")
    implementation("org.kordamp.ikonli:ikonli-coreui-pack:12.4.0")
}

application {
    mainClass.set("demo.swing.TodoAppKt")
}

tasks.register<JavaExec>("runObsidian") {
    group = "application"
    description = "Runs the Obsidian-like notes demo"
    mainClass.set("demo.swing.ObsidianAppKt")
    classpath = sourceSets["main"].runtimeClasspath
}

tasks.register<JavaExec>("runCoffeeTracker") {
    group = "application"
    description = "Runs the Coffee Tracker demo"
    mainClass.set("demo.swing.CoffeeTrackerAppKt")
    classpath = sourceSets["main"].runtimeClasspath
}

// GraalVM 25 with native-image. Gradle downloads GraalVM CE if none is installed.
// The vendor matters: the resolver ignores nativeImageCapable and would fetch Temurin.
val graalLauncher = javaToolchains.launcherFor {
    languageVersion.set(JavaLanguageVersion.of(25))
    vendor.set(JvmVendorSpec.GRAAL_VM)
    nativeImageCapable.set(true)
}

graalvmNative {
    binaries.named("main") {
        imageName.set("obsidian-demo")
        mainClass.set("demo.swing.ObsidianAppKt")
        javaLauncher.set(graalLauncher)
    }
}

tasks.register("runObsidianNative") {
    group = "application"
    description = "Builds and runs the Obsidian-like notes demo as a native executable"
    dependsOn(tasks.nativeRun)
}

tasks.nativeCompile {
    val graalHome = graalLauncher.map { it.metadata.installationPath }
    doFirst {
        // Gradle's toolchain provisioning unpacks symlinks as empty files, which
        // leaves bin/native-image unusable; restore the link in that case.
        val link = graalHome.get().file("bin/native-image").asFile
        val target = graalHome.get().file("lib/svm/bin/native-image").asFile
        if (link.exists() && link.length() == 0L && target.length() > 0L) {
            link.delete()
            Files.createSymbolicLink(link.toPath(), Path.of("../lib/svm/bin/native-image"))
        }
    }
}
