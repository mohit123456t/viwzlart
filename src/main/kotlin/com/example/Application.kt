package com.example

import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.routing.*
import io.ktor.server.freemarker.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import freemarker.cache.*
import io.ktor.server.sessions.*
import io.ktor.server.auth.*
import io.ktor.util.*

data class UserSession(val userId: Int) : Principal

fun main() {
    embeddedServer(Netty, port = 8080, host = "0.0.0.0", module = Application::module)
        .start(wait = true)
}

fun Application.module() {
    install(FreeMarker) {
        templateLoader = ClassTemplateLoader(this::class.java.classLoader, "templates")
    }

    install(Sessions) {
        cookie<UserSession>("user_session") {
            cookie.path = "/"
            transform(SessionTransportTransformerEncrypt(hex("00112233445566778899aabbccddeeff"), hex("681970238a8c64c2")))
        }
    }

    install(Authentication) {
        form("auth-form") {
            userParamName = "username"
            passwordParamName = "password"
            validate { credentials ->
                val user = UserStore.findUserByName(credentials.name)
                if (user != null && user.pass == credentials.password) {
                    UserIdPrincipal(credentials.name)
                } else {
                    null
                }
            }
            challenge {
                call.respond(FreeMarkerContent("login.ftl", mapOf("error" to "Invalid username or password")))
            }
        }

        session<UserSession>("auth-session") {
            validate { session ->
                if (UserStore.findUserById(session.userId) != null) {
                    session
                } else {
                    null
                }
            }
            challenge {
                call.respondRedirect("/login")
            }
        }
    }

    routing {
        authenticate("auth-session") {
            get("/profile") {
                val userSession = call.principal<UserSession>()
                if (userSession != null) {
                    val user = UserStore.findUserById(userSession.userId)
                    call.respond(FreeMarkerContent("profile.ftl", mapOf("user" to user)))
                } else {
                    call.respondRedirect("/login")
                }
            }
        }

        get("/") {
            call.respondRedirect("/login")
        }

        get("/login") {
            call.respond(FreeMarkerContent("login.ftl", null))
        }

        authenticate("auth-form") {
            post("/login") {
                val userName = call.principal<UserIdPrincipal>()?.name.toString()
                val user = UserStore.findUserByName(userName)
                if(user != null) {
                    call.sessions.set(UserSession(user.id))
                    call.respondRedirect("/profile")
                } else {
                    call.respondRedirect("/login")
                }

            }
        }

        get("/logout") {
            call.sessions.clear<UserSession>()
            call.respondRedirect("/login")
        }

        get("/register") {
            call.respond(FreeMarkerContent("register.ftl", null))
        }

        post("/register") {
            val params = call.receiveParameters()
            val username = params["username"]
            val password = params["password"]

            if (username == null || password == null) {
                call.respond(FreeMarkerContent("register.ftl", mapOf("error" to "Username and password are required")))
                return@post
            }

            if (UserStore.findUserByName(username) != null) {
                call.respond(FreeMarkerContent("register.ftl", mapOf("error" to "Username is already taken")))
                return@post
            }

            UserStore.addUser(username, password)
            call.respondRedirect("/login")
        }
    }
}
