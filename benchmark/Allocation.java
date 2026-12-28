package bench;

import java.io.*;
import java.lang.management.ManagementFactory;
import java.util.*;
import java.util.zip.*;
import org.apache.bcel.classfile.ClassParser;
public class Allocation {
    static volatile Object sink;
    public static void main(String[] args) throws Exception {
        for (String jar : args) {
            List<byte[]> classes = new ArrayList<>();
            try (ZipFile zip = new ZipFile(jar)) {
                for (ZipEntry e : Collections.list(zip.entries())) {
                    if (e.getName().endsWith(".class") && !e.getName().startsWith("META-INF") && !e.getName().endsWith("module-info.class")) {
                        try (DataInputStream in = new DataInputStream(zip.getInputStream(e))) { byte[] b = new byte[(int) e.getSize()]; in.readFully(b); classes.add(b); }
                    }
                }
            }
            com.sun.management.ThreadMXBean mx = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
            long last = 0;
            for (int r = 0; r < 8; r++) {
                long a = mx.getThreadAllocatedBytes(Thread.currentThread().getId());
                for (byte[] b : classes) sink = new ClassParser(new DataInputStream(new ByteArrayInputStream(b)), "x").parse();
                last = mx.getThreadAllocatedBytes(Thread.currentThread().getId()) - a;
            }
            System.out.printf("%s %d%n", new File(jar).getName(), last);
        }
    }
}
