package bench;

import java.io.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipFile;
import org.apache.bcel.classfile.ClassParser;
import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;

/** Parses every class of a jar with BCEL; the bytes are read beforehand. */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
public class ParseBenchmark {
    @Param("x")
    public String jar;
    private final List<byte[]> classes = new ArrayList<>();

    @Setup
    public void load() throws IOException {
        try (ZipFile zip = new ZipFile(jar)) {
            for (java.util.zip.ZipEntry e : Collections.list(zip.entries())) {
                if (e.getName().endsWith(".class") && !e.getName().startsWith("META-INF") && !e.getName().endsWith("module-info.class")) {
                    try (DataInputStream in = new DataInputStream(zip.getInputStream(e))) { byte[] b = new byte[(int) e.getSize()]; in.readFully(b); classes.add(b); }
                }
            }
        }
    }

    @Benchmark
    public void parseAll(Blackhole hole) throws IOException {
        for (byte[] bytes : classes) {
            hole.consume(new ClassParser(new DataInputStream(new ByteArrayInputStream(bytes)), "x").parse());
        }
    }
}
