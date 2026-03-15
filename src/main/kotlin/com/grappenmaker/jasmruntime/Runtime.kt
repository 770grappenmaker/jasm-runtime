@file:JvmName("RunJasm")

package com.grappenmaker.jasmruntime

import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import kotlin.system.exitProcess

public fun main(args: Array<String>) {
    if (args.isEmpty()) {
        System.err.println("Usage: <class name> [args...]")
        exitProcess(1)
    }

    val clazz = JasmClassLoader().findClassProxy(args.first())
    val type = MethodType.methodType(Void::class.javaPrimitiveType, args.javaClass)
    val handle = MethodHandles.lookup().findStatic(clazz, "main", type)
    handle.invokeExact(args.copyOfRange(1, args.size))
}