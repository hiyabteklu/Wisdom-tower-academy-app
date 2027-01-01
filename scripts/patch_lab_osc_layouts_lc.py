import sys

PATH = "app/src/main/java/com/wisdomtower/academy/ui/lab/LabExperimentsOscillator.kt"

REL_P = ("opamp_railed U1 10 0 0;rail VP 10 -4 0 v=12;rail VN 10 4 180 v=-12;"
         "resistor R3 12 7 0 r=10000;capacitor C1 4 4 90 c=1e-7;resistor R1 15 -7 180 r=10000;"
         "resistor R2 5 -4 270 r=10000;noise_source N 5 -10 180 amp=0.001;"
         "ground G 4 8 0;ground G2 5 -15 180;junction JO 16 0 0;probe P1 18 -3 0")
REL_W = ("VP.0-U1.3 VN.0-U1.4 U1.2-JO.0 JO.0-R1.0 R1.1-U1.0 U1.0-R2.0 R2.1-N.0 N.1-G2.0 "
         "JO.0-R3.1 R3.0-U1.1 U1.1-C1.0 C1.1-G.0 JO.0-P1.0")

def lc(r1, rf, rl, a, b, mid):
    parts = ("opamp_railed U1 16 0 0;rail VP 16 -4 0 v=12;rail VN 16 4 180 v=-12;"
             "noise_source N 11 -6 180 amp=0.001;ground G3 11 -11 180;"
             "resistor R1 8 1 0 r=%s;resistor RF 18 7 0 r=%s;resistor RL 25 0 0 r=%s;"
             "%s A 34 4 90 %s;%s B 28 4 90 %s;%s X 31 0 180 %s;"
             "ground G 28 8 0;ground G2 34 8 0;junction JO 20 0 0;junction JP 36 0 0;"
             "junction JQ 36 12 0;junction JR 3 12 0;junction JS 3 1 0;probe P1 27 -3 0"
             % (r1, rf, rl, a[0], a[1], a[0], b, mid[0], mid[1]))
    wires = ("VP.0-U1.3 VN.0-U1.4 N.1-G3.0 U1.0-N.0 U1.2-JO.0 JO.0-RL.0 JO.0-RF.1 "
             "U1.1-RF.0 U1.1-R1.1 RL.1-X.1 RL.1-B.0 B.1-G.0 X.0-A.0 A.1-G2.0 "
             "X.0-JP.0 JP.0-JQ.0 JQ.0-JR.0 JR.0-JS.0 JS.0-R1.0 RL.1-P1.0")
    return parts, wires

COL_P, COL_W = lc(1000, 12000, 10000, ("capacitor", "c=1e-8"), "c=1.27e-9", ("inductor", "l=0.001"))
HAR_P, HAR_W = lc(10000, 22000, 1000, ("inductor", "l=0.0001"), "l=0.0001", ("capacitor", "c=1e-9"))

JOBS = [
    ('"Op-Amp Relaxation Oscillator", 5e-6,', REL_P, REL_W),
    ('"Colpitts Oscillator", 2e-8,', COL_P, COL_W),
    ('"Hartley Oscillator", 1e-8,', HAR_P, HAR_W),
]

with open(PATH, encoding="utf-8") as f:
    src = f.read()

done = 0
for head, parts, wires in JOBS:
    a = src.find(head)
    if a < 0:
        print("Marker not found:", head)
        sys.exit(1)
    b = src.find("\n            )", a)
    if b < 0:
        print("End not found for", head)
        sys.exit(1)
    new = head + '\n                "' + parts + '",\n                "' + wires + '"'
    src = src[:a] + new + src[b:]
    done += 1

with open(PATH, "w", encoding="utf-8") as f:
    f.write(src)

print("Patched", done, "oscillator layouts.")
