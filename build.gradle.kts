plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kensa.gradle)
}

val kensaVersion = providers.gradleProperty("kensaVersion").orElse(libs.versions.kensa).get()

kensa {
    kensaCoreVersion = kensaVersion
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    testImplementation("dev.kensa:kensa-framework-junit6:$kensaVersion")
    testImplementation("dev.kensa:kensa-assertions-kotest:$kensaVersion")
    testImplementation(platform(libs.kotest.bom))
    testImplementation(libs.kotest.assertions)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.api)
    testRuntimeOnly(libs.junit.engine)
    testRuntimeOnly(libs.junit.launcher)
}

fun Test.kensaOutputTo(name: String) {
    systemProperty("kensa.output.root", layout.buildDirectory.dir("kensa/$name").get().asFile.absolutePath)
}

tasks.test {
    useJUnitPlatform()
    maxParallelForks = 4
    kensaOutputTo("test")
}

tasks.register<Test>("singleJvmTest") {
    group = "verification"
    useJUnitPlatform()
    kensaOutputTo("singleJvmTest")
}

tasks.register<Test>("forkEveryTest") {
    group = "verification"
    useJUnitPlatform()
    forkEvery = 1
    kensaOutputTo("forkEveryTest")
}

tasks.register<Test>("forkedParallelTest") {
    group = "verification"
    useJUnitPlatform()
    maxParallelForks = 4
    systemProperty("junit.jupiter.execution.parallel.enabled", "true")
    systemProperty("junit.jupiter.execution.parallel.mode.classes.default", "concurrent")
    kensaOutputTo("forkedParallelTest")
}

tasks.withType<Test>().configureEach {
    systemProperty("java.awt.headless", "true")
    if (name != "test") {
        testClassesDirs = sourceSets.test.get().output.classesDirs
        classpath = sourceSets.test.get().runtimeClasspath
    }
}

listOf("test", "singleJvmTest", "forkEveryTest", "forkedParallelTest").forEach { testTask ->
    val verifyName = "verify${testTask.replaceFirstChar { it.uppercase() }}Bundle"
    tasks.register<VerifyKensaBundle>(verifyName) {
        group = "verification"
        mustRunAfter(testTask)
        description = "Checks the Kensa bundle written by $testTask against its JUnit XML results"
        junitResults.set(layout.buildDirectory.dir("test-results/$testTask"))
        bundle.set(layout.buildDirectory.dir("kensa/$testTask/kensa-output"))
    }
}
