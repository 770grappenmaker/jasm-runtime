@file:JvmName("API")

package com.grappenmaker.jasmruntime

@Target(AnnotationTarget.CLASS)
@Retention
public annotation class JasmStub

public fun <T> jasmTODO(): T = throw RuntimeException("This must be run with a JASM assembling runtime! Or did you forget @JasmStub?")