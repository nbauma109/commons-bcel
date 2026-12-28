#!/bin/sh
# Usage: run.sh MASTER_JAR PATCHED_JAR OUT_DIR
# Alternates the two builds, so that drift of the runner hits both alike.
set -eu
master=$1 patched=$2 out=$3
lib=$PWD/lib
deps=$(find "$lib/deps" -name '*.jar' | tr '\n' ':')
jmh=$(find "$lib/jmh" -name '*.jar' | tr '\n' ':')
jars="$lib/guava.jar $lib/log4j-core.jar $lib/commons-collections4.jar"
mkdir -p "$out/classes"
javac -cp "$master:$jmh" -processor org.openjdk.jmh.generators.BenchmarkProcessor -d "$out/classes" \
    benchmark/ParseBenchmark.java benchmark/Allocation.java
for round in 1 2 3 4 5; do
    if [ $((round % 2)) = 1 ]; then order="master patched"; else order="patched master"; fi
    for variant in $order; do
        if [ "$variant" = master ]; then bcel=$master; else bcel=$patched; fi
        java -Xmx1g -cp "$out/classes:$bcel:$deps$jmh" org.openjdk.jmh.Main bench.ParseBenchmark \
            -p jar="$(echo $jars | tr ' ' ',')" -f 1 -wi 3 -w 1s -i 5 -r 1s -jvmArgs "-Xms512m -Xmx512m" \
            -foe true -rf json -rff "$out/time-$variant-$round.json"
    done
done
for variant in master patched; do
    if [ "$variant" = master ]; then bcel=$master; else bcel=$patched; fi
    java -Xmx512m -cp "$out/classes:$bcel:$deps" bench.Allocation $jars > "$out/alloc-$variant.txt"
done
