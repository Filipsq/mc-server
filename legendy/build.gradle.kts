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
    pluginJars.from(project(":znajomi").tasks.named("jar"))
    pluginJars.from(project(":hub").tasks.named("jar"))
}

tasks.test {
    // The tests read the resource pack too, so a change in it has to run them again.
    inputs
        .dir(rootProject.layout.projectDirectory.dir("resourcepack/pack"))
        .withPropertyName("resourcePack")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
