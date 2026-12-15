// Ranks: Owner, Admin, Moderator and the rest, shown in chat, above heads and in the Tab list.
plugins {
    id("mcserver.paper-plugin")
}

dependencies {
    compileOnly(project(":core-api"))
    testImplementation(project(":core-api"))
}
