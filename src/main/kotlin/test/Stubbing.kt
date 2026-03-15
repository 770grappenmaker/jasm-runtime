package test

import com.grappenmaker.jasmruntime.JasmStub
import com.grappenmaker.jasmruntime.jasmTODO

public fun main() {
    println(Stubbing.boolToInt(true))
    println(Stubbing.boolToInt(false))
    println(Stubbing.intToBool(0))
    println(Stubbing.intToBool(1))
    println(Stubbing.intToBool(2))
    println(Stubbing.intToBool(-1))
    println(Stubbing.intToBool(-2))
}

@JasmStub
public object Stubbing {
    @JvmStatic
    public fun boolToInt(b: Boolean): Int = jasmTODO()

    @JvmStatic
    public fun intToBool(i: Int): Boolean = jasmTODO()
}