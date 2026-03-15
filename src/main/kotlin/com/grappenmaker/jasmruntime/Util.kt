package com.grappenmaker.jasmruntime

internal fun detectMajorVersion(): Int {
    ClassLoader.getSystemResourceAsStream("java/lang/Object.class")?.use { inp ->
        val header = ByteArray(8)
        if (inp.read(header) < header.size) throw RuntimeException("Why is java.lang.Object broken?!")

        return ((header[6].toInt() and 0xff) shl 8) or (header[7].toInt() and 0xff)
    }

    System.getProperty("java.class.version")?.let { cfv ->
        return cfv.substringBefore(".").toIntOrNull() ?: throw RuntimeException("Why is java.class.version broken?!")
    }

    System.getProperty("java.specification.version")?.let { specv ->
        return (specv.toIntOrNull() ?: throw RuntimeException("Why is java.specification.version broken?!")) + 44
    }

    throw RuntimeException("Your JVM is stupid")
}