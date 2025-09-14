package com.example

import java.util.concurrent.atomic.AtomicInteger

data class User(val id: Int, val name: String, val pass: String)

object UserStore {
    private val users = mutableListOf<User>()
    private val idCounter = AtomicInteger()

    fun addUser(name: String, pass: String): User {
        val id = idCounter.incrementAndGet()
        val user = User(id, name, pass)
        users.add(user)
        return user
    }

    fun findUserByName(name: String): User? {
        return users.firstOrNull { it.name == name }
    }

    fun findUserById(id: Int): User? {
        return users.firstOrNull { it.id == id }
    }
}
