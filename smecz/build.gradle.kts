// "Smecz!": arcade volleyball, 1v1 to 3v3 or against a bot.
plugins {
    id("mcserver.paper-plugin")
}

dependencies {
    compileOnly(project(":core-api"))
    testImplementation(project(":core-api"))
}

tasks.runServer {
    // The game runs on the hub server for now, so start the whole set together.
    pluginJars.from(project(":core").tasks.named("jar"))
    pluginJars.from(project(":hub").tasks.named("jar"))
}

tasks.test {
    // GloveModelsTest reads the gloves of the pack, so a change in them has to run the tests again.
    inputs
        .dir(rootProject.layout.projectDirectory.dir("resourcepack/pack/assets/mchosting"))
        .withPropertyName("resourcePack")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
