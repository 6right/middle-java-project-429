plugins {
    java
    id("com.gradleup.shadow") version "9.3.2"
    id("com.diffplug.spotless") version "8.2.1"
    id("io.sentry.jvm.gradle") version "6.28.0"
}

repositories {
    mavenCentral()
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

spotless {
    java {
        googleJavaFormat()
    }
}

dependencies {
    implementation("io.javalin:javalin:7.2.4")
    runtimeOnly("org.postgresql:postgresql:42.7.14")
    testImplementation("org.junit.jupiter:junit-jupiter:5.13.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    implementation("com.google.code.gson:gson:2.13.2")
    implementation("org.slf4j:slf4j-simple:2.0.20")
    testImplementation("net.javacrumbs.json-unit:json-unit-assertj:6.4.1")
    implementation("org.flywaydb:flyway-core:12.11.0")
    runtimeOnly("org.flywaydb:flyway-database-postgresql:12.11.0")
    implementation("com.zaxxer:HikariCP:7.1.0")
    implementation("io.github.cdimascio:dotenv-java:3.2.0")
}

tasks.shadowJar {
    archiveFileName.set("app.jar")
    manifest {
        attributes["Main-Class"] = "hexlet.code.App"
        duplicatesStrategy = DuplicatesStrategy.INCLUDE
        mergeServiceFiles()
    }
}

tasks.processResources {
    from("node_modules/@hexlet/java-flight-booking-frontend/dist") {
        into("static")
    }
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

sentry {
    // Generates a JVM (Java, Kotlin, etc.) source bundle and uploads your source code to Sentry.
    // This enables source context, allowing you to see your source
    // code as part of your stack traces in Sentry.
    includeSourceContext = true

    org = "dmitrii-iakovlev"
    projectName = "middle-java-project-429"
    authToken = System.getenv("SENTRY_AUTH_TOKEN")
}
