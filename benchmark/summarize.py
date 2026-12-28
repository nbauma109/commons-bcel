import glob
import json
import math
import os
import statistics as st

# Two-sided 95% quantile of Student's t with 8 degrees of freedom: 5 forks per build.
T = 2.306


def load(directory):
    times, alloc = {}, {}
    for variant in ("master", "patched"):
        for path in glob.glob(f"{directory}/time-{variant}-*.json"):
            for result in json.load(open(path)):
                jar = os.path.basename(result["params"]["jar"])
                for fork in result["primaryMetric"]["rawData"]:
                    times.setdefault((jar, variant), []).append(st.mean(fork))
        for line in open(f"{directory}/alloc-{variant}.txt"):
            jar, size = line.split()
            alloc[jar, variant] = int(size)
    return times, alloc


print("## BCEL: parsing every class of a jar, master against the Attribute message change")
print()
print("Time is the mean of 5 fresh JVMs per build, the builds alternating, with JMH 1.37. The interval is the 95% confidence")
print("interval of the difference. Allocation is counted on the parsing thread.")
print()
print("| Java | Jar | Allocation per pass | | Time per pass | | Verdict |")
print("|---|---|---|---|---|---|---|")
for directory in sorted(glob.glob("results/result-*"), key=lambda d: int(d.rsplit("-", 1)[1])):
    java = directory.rsplit("-", 1)[1]
    times, alloc = load(directory)
    for jar in ("guava.jar", "log4j-core.jar", "commons-collections4.jar"):
        m, p = times[jar, "master"], times[jar, "patched"]
        mm, pm = st.mean(m), st.mean(p)
        half = T * math.sqrt(st.variance(m) / len(m) + st.variance(p) / len(p))
        change, margin = 100 * (pm - mm) / mm, 100 * half / mm
        verdict = "faster" if change + margin < 0 else "slower" if change - margin > 0 else "within noise"
        am, ap = alloc[jar, "master"], alloc[jar, "patched"]
        print(f"| {java} | {jar[:-4]} | {am / 1e6:.1f} → {ap / 1e6:.1f} MB | **{100 * (ap - am) / am:+.0f}%** "
              f"| {mm:.1f} → {pm:.1f} ms | **{change:+.0f}%** ± {margin:.0f} | {verdict} |")
