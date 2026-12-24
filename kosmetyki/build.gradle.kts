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

tasks.test {
    // The tests read the pictures of the shop, so a change in them has to run the tests again.
    inputs
        .files(
            rootProject.layout.projectDirectory.dir("resourcepack/pack"),
            rootProject.layout.projectDirectory.file("resourcepack/shop3-layout.txt"),
        )
        .withPropertyName("resourcePack")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
