plugins {
    kotlin("jvm") version "2.1.21"
    application
}

group = "tablekeeper"
version = "0.1.0"

repositories {
    mavenCentral()
}

val ktorVersion = "3.1.3"
val jacksonVersion = "2.18.2"

dependencies {
    // Web
    implementation("io.ktor:ktor-server-core-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-netty-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-status-pages-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-call-logging-jvm:$ktorVersion")
    implementation("io.ktor:ktor-server-csrf-jvm:$ktorVersion")   // Origin check on every POST

    // Login: Argon2id password hashes (pure Java)
    implementation("org.bouncycastle:bcprov-jdk18on:1.86")

    // Templates (screen + print share one engine)
    implementation("io.pebbletemplates:pebble:3.2.2")

    // Database
    implementation("org.postgresql:postgresql:42.7.4")
    implementation("com.zaxxer:HikariCP:6.2.1")
    implementation("org.jooq:jooq:3.19.15")
    implementation("org.flywaydb:flyway-core:10.20.1")
    implementation("org.flywaydb:flyway-database-postgresql:10.20.1")

    // JSON + game-module schemas
    implementation("com.fasterxml.jackson.core:jackson-databind:$jacksonVersion")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin:$jacksonVersion")
    implementation("com.networknt:json-schema-validator:1.5.1")

    // Print: HTML -> PDF in headless Chromium (downloaded on first use; the Docker image has it installed)
    implementation("com.microsoft.playwright:playwright:1.63.0")
    implementation("org.apache.pdfbox:pdfbox:2.0.24")  // multi-column imposition

    implementation("ch.qos.logback:logback-classic:1.5.12")

    testImplementation(kotlin("test"))
}

kotlin {
    jvmToolchain(21)
}

application {
    mainClass.set("tablekeeper.AppKt")
}

// Chromium for PDFs (Chromium.kt), headless shell only; quick when it's already there. `run` and the smoke tests need it.
val installChromium by tasks.registering(JavaExec::class) {
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("com.microsoft.playwright.CLI")
    args("install", "--only-shell", "chromium")
    // On CI also its system libraries (apt, via the runner's sudo); a developer's machine is left alone
    if (System.getenv("CI") != null) args("--with-deps")
}
tasks.named("run") { dependsOn(installChromium) }

// The design system (the designsystem/ submodule, https://github.com/ilkkahanninen/designsystem): the three folders an
// app serves, under /static/ds with their layout kept. Never edited here: a change is made in the design system.
// -PdesignSystem=../designsystem builds against a working copy instead, to try a change there before it's committed.
val designSystemDir = (findProperty("designSystem") as String?)?.let { file(it) } ?: file("designsystem")
tasks.processResources {
    doFirst {
        require(designSystemDir.resolve("dist/tokens.css").exists()) { "No design system in $designSystemDir: run `git submodule update --init`" }
    }
    from(designSystemDir) {
        include("dist/**", "fonts/**", "components/*.js")
        into("static/ds")
    }
}

// Smoke tests (src/smokeTest): the whole app, routes and SQL, against Postgres in Docker (Testcontainers)
testing {
    suites {
        register<JvmTestSuite>("smokeTest") {
            useJUnitJupiter()
            dependencies {
                implementation(project())
                implementation("io.ktor:ktor-server-test-host-jvm:$ktorVersion")
                implementation("org.testcontainers:testcontainers-postgresql:2.0.5")
                implementation("org.jetbrains.kotlin:kotlin-test-junit5")
            }
            targets.all {
                testTask.configure {
                    systemProperty("modulesDir", rootProject.file("modules").absolutePath)
                    systemProperty("exportsDir", rootProject.file("src/test/resources/exports").absolutePath)
                    // The visual tests (VisualTest.kt): the design system's audit script, and where the screenshots go
                    systemProperty("designSystemDir", designSystemDir.absolutePath)
                    // -PvisualOnly=node-mention runs the screens whose name holds that text, to work on one
                    (findProperty("visualOnly") as String?)?.let { systemProperty("visualOnly", it) }
                    systemProperty("visualReportDir", layout.buildDirectory.dir("reports/visual").get().asFile.absolutePath)
                    inputs.dir(designSystemDir.resolve("audit"))
                    outputs.dir(layout.buildDirectory.dir("reports/visual"))
                    shouldRunAfter(tasks.test)
                    dependsOn(installChromium)
                }
            }
        }
    }
}
// The suite uses the app's own libraries (jOOQ, Jackson, Ktor) directly
configurations["smokeTestImplementation"].extendsFrom(configurations.implementation.get())
tasks.check { dependsOn(testing.suites.named("smokeTest")) }

tasks.test {
    useJUnitPlatform()
    // AppCssTest reads the design system's stylesheet and its reserved class names (dist/classes.json)
    systemProperty("designSystemDir", designSystemDir.absolutePath)
    inputs.file(designSystemDir.resolve("dist/classes.json"))
    inputs.file(designSystemDir.resolve("dist/components.css"))
    // Tests read the real module definitions from ./modules
    systemProperty("modulesDir", rootProject.file("modules").absolutePath)
    // Saved exports of every file version, read back by ExportCompatibilityTest
    systemProperty("exportsDir", rootProject.file("src/test/resources/exports").absolutePath)
}
