// Cosmetics for mcoins: auras, wings, crowns and helmets, pets. Shared by the hub and every mode.
plugins {
    id("mcserver.paper-plugin")
}

dependencies {
    compileOnly(project(":core-api"))
    testImplementation(project(":core-api"))
}

tasks.runServer {
    pluginJars.from(project(":core").tasks.named("jar"))
    pluginJars.from(project(":hub").tasks.named("jar"))
}
