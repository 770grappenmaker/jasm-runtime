package com.grappenmaker.jasmruntime

import java.lang.invoke.MethodHandle
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

internal class Pool<T>(private val size: Int, private val ctor: MethodHandle) {
    private val lock = ReentrantLock()
    private val wait = lock.newCondition()
    private val backing: Array<T?> = arrayOfNulls(size)
    private var ptr = 0
    private var total = 0

    fun get(): T = lock.withLock {
        while (total >= size && ptr <= 0) wait.await()
        if (ptr > 0) {
            val res = backing[--ptr]!!
            backing[ptr] = null
            return@withLock res
        }

        total++
        @Suppress("UNCHECKED_CAST")
        ctor.invoke() as T
    }

    fun handin(v: T) = lock.withLock {
        backing[ptr++] = v
        wait.signal()
    }

    inline fun <V> use(block: (T) -> V): V {
        val v = get()
        val res = block(v)
        handin(v)
        return res
    }
}