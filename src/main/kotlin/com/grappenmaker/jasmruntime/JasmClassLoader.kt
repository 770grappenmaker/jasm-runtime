package com.grappenmaker.jasmruntime

import com.roscopeco.jasm.JasmAssemblingVisitor
import com.roscopeco.jasm.antlr.JasmLexer
import com.roscopeco.jasm.antlr.JasmParser
import com.roscopeco.jasm.errors.CollectingErrorListener
import com.roscopeco.jasm.errors.StandardErrorCollector
import org.antlr.v4.runtime.CharStreams
import org.antlr.v4.runtime.CommonTokenStream
import org.objectweb.asm.AnnotationVisitor
import org.objectweb.asm.ClassReader
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.ClassWriter
import org.objectweb.asm.FieldVisitor
import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes
import org.objectweb.asm.RecordComponentVisitor
import java.io.InputStream
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import kotlin.io.path.Path
import kotlin.io.path.absolute
import kotlin.io.path.exists
import kotlin.io.path.inputStream
import kotlin.io.path.name

private object Dummy

public class JasmClassLoader(
    parent: ClassLoader? = null,
    name: String = "JasmRuntime",
    private val classFileMajorVersion: Int = detectMajorVersion(),
    private val classWriterOpts: Int = if (classFileMajorVersion >= Opcodes.V1_6) ClassWriter.COMPUTE_FRAMES else ClassWriter.COMPUTE_MAXS,
    private val resourceLoader: ClassLoader = Dummy.javaClass.classLoader
) : ClassLoader(name, parent) {
    internal fun findClassProxy(name: String): Class<*>? = findClass(name)

    override fun findClass(name: String?): Class<*>? {
        if (name == null) throw NullPointerException("name is null")
        if (name.startsWith("com.grappenmaker.jasmruntime")) return resourceLoader.loadClass(name)

        val fqNameParts = name.split(".")
        val resourceNameJVM = fqNameParts.joinToString("/", postfix = ".class")
        val resourceJVM = resourceLoader.getResourceAsStream(resourceNameJVM)
        var hasStub = false

        if (resourceJVM != null) resourceJVM.use { inp ->
            val bytes = inp.readBytes()
            if (!classIsJASMStub(bytes)) return defineClass(name, bytes, 0, bytes.size) else hasStub = true
        }

        val path = fqNameParts.fold(Path("").absolute()) { acc, curr -> acc.resolve(curr) }
            .let { res -> res.resolveSibling("${res.name}.jasm") }

        if (path.exists()) return path.inputStream().loadJasm(path.toUri().toASCIIString(), name)

        val resourceName = fqNameParts.joinToString("/", postfix = ".jasm")
        val resource = resourceLoader.getResourceAsStream(resourceName)
        if (resource != null) return resource.loadJasm(resourceName, name)

        if (hasStub) throw NoClassDefFoundError("Could not find JASM file to fill stub for class $name")
        return super.findClass(name)
    }

    private fun InputStream.loadJasm(fileName: String, className: String): Class<*> {
        val bytes = assembleJasm(fileName)
        return defineClass(className, bytes, 0, bytes.size)
    }

    private fun InputStream.assembleJasm(className: String): ByteArray = use { input ->
        val errorCollector = StandardErrorCollector()
        val listener = CollectingErrorListener(className, errorCollector)

        val stream = CharStreams.fromStream(input)
        val lexer = JasmLexer(stream).apply {
            removeErrorListeners()
            addErrorListener(listener)
        }

        val parser = JasmParser(CommonTokenStream(lexer)).apply {
            removeErrorListeners()
            addErrorListener(listener)
        }

        val classWriter = ClassWriter(classWriterOpts)
        val assembler = JasmAssemblingVisitor(classWriter, className, classFileMajorVersion, errorCollector)

        parser.class_().accept(assembler)

        if (errorCollector.hasErrors()) {
            throw NoClassDefFoundError(buildString {
                appendLine("Assembling JASM file on-demand failed for class $className")
                appendLine("The following errors occurred:")
                appendLine()
                errorCollector.getErrors().forEach { err -> appendLine(err.toString()) }
            })
        }

        classWriter.toByteArray()
    }

    private val visitorsPool = Pool<JASMStubVisitor>(10, MethodHandles.lookup().findConstructor(
        JASMStubVisitor::class.java,
        MethodType.methodType(Void::class.javaPrimitiveType)
    ))

    private class DoneVisiting : Exception()

    private class JASMStubVisitor : ClassVisitor(Opcodes.ASM9) {
        var seen = false

        override fun visit(
            version: Int,
            access: Int,
            name: String?,
            signature: String?,
            superName: String?,
            interfaces: Array<out String?>?
        ) {
            seen = false
            super.visit(version, access, name, signature, superName, interfaces)
        }

        override fun visitAnnotation(
            descriptor: String?,
            visible: Boolean
        ): AnnotationVisitor? {
            if (descriptor == "Lcom/grappenmaker/jasmruntime/JasmStub;") {
                seen = true
                throw DoneVisiting()
            }

            return null
        }

        override fun visitNestMember(nestMember: String?) {
            throw DoneVisiting()
        }

        override fun visitPermittedSubclass(permittedSubclass: String?) {
            throw DoneVisiting()
        }

        override fun visitInnerClass(
            name: String?,
            outerName: String?,
            innerName: String?,
            access: Int
        ) {
            throw DoneVisiting()
        }

        override fun visitRecordComponent(
            name: String?,
            descriptor: String?,
            signature: String?
        ): RecordComponentVisitor? {
            throw DoneVisiting()
        }

        override fun visitField(
            access: Int,
            name: String?,
            descriptor: String?,
            signature: String?,
            value: Any?
        ): FieldVisitor? {
            throw DoneVisiting()
        }

        override fun visitMethod(
            access: Int,
            name: String?,
            descriptor: String?,
            signature: String?,
            exceptions: Array<out String?>?
        ): MethodVisitor? {
            throw DoneVisiting()
        }

        override fun visitEnd() {
            throw DoneVisiting()
        }
    }

    private fun classIsJASMStub(bytes: ByteArray): Boolean = visitorsPool.use { visitor ->
        try {
            ClassReader(bytes).accept(visitor, 7)
        } catch (e: DoneVisiting) {
        }

        visitor.seen
    }
}