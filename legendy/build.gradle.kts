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
