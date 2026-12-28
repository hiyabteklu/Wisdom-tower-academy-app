# Combinational Logic Blocks

> Memoryless multi-input digital circuits whose outputs follow the present input combination directly. Covers the 2:1 multiplexer (mux_2), 1:2 demultiplexer (demux_2), full adder (full_adder), 4-bit magnitude comparator (ic_7485), and 7-segment BCD decoders (bcd_7seg, ic_4511).

## Steering, adding, comparing, and decoding without a clock

Once logic gates are grouped into reusable subsystems, four combinational primitives carry most of the routing and arithmetic work inside processors, instruments, and control boards—all operating without clocks or internal memory:

### Data routing: mux_2 and demux_2

A **2:1 multiplexer** (mux_2, inputs D0, D1, SEL; output Y) acts as a solid-state rotary switch selecting which of two signals reaches a single line:

$$Y = \overline{\text{SEL}}\,D_0 + \text{SEL}\,D_1$$

When SEL = 0, Y tracks D0; when SEL = 1, Y tracks D1. Multiplexers also double as arbitrary Boolean function generators: wiring the desired truth-table values directly into the data inputs lets SEL look up the output. The **1:2 demultiplexer** (demux_2, inputs IN, SEL; outputs Y0, Y1) performs the exact inverse, steering IN to Y0 when SEL = 0 or to Y1 when SEL = 1 while keeping the unselected output LOW:

$$Y_0 = \overline{\text{SEL}}\cdot\text{IN} \qquad Y_1 = \text{SEL}\cdot\text{IN}$$

### Binary arithmetic: full_adder

A single **full adder** sums two operand bits (A, B) plus an incoming carry bit (Cin) from the previous column, producing a Sum bit and an outgoing carry Cout:

$$\text{Sum} = A \oplus B \oplus C_{in} \qquad C_{out} = AB + C_{in}(A \oplus B)$$

Connecting Cout of one full adder to Cin of the next chains any word width (four stages make a 4-bit ripple-carry adder). Because each carry must propagate through the preceding stage before the upper sum stabilizes, ripple-carry speed scales linearly with bit width—the reason high-speed CPUs add carry-lookahead logic.

### Magnitude comparison: ic_7485

The **ic_7485** compares two unsigned 4-bit binary words—A = (A3 A2 A1 A0) and B = (B3 B2 B1 B0), where index 0 is the least significant bit ($2^0$) and index 3 is the most significant ($2^3$). It asserts exactly one of its three active-high outputs: GT ($A > B$), EQ ($A = B$), or LT ($A < B$). Internally it compares from the most significant bit downward: the highest bit position where $A_i \neq B_i$ settles the comparison immediately.

### Display decoding: bcd_7seg and ic_4511

To drive a numeric readout without seven separate microcontroller pins, a decoder translates a 4-bit input (D3 D2 D1 D0, with D0 as the LSB) into seven active-high segment lines **a through g**, arranged clockwise around the top/right/bottom/left perimeter (a top, b top-right, c bottom-right, d bottom, e bottom-left, f top-left, g center bar). Digit 0 lights a, b, c, d, e, f; digit 1 lights b, c; digit 8 lights all seven.

zards (glitches)**: when several inputs change simultaneously across unequal gate delays, combinational outputs (like a multiplexer switching between two 1 inputs) can emit a brief nanosecond spike to 0. Always register combinational outputs with a flip-flop before clocking another stage.

## Practical observation in the Virtual Lab

1. Place a full_adder, wire three logic_in switches to A, B, Cin, and attach logic_out probes to Sum and Cout.
2. Step through all eight input triples (000 through 111). Verify that Sum tracks odd parity (high for one or three 1s) while Cout acts as a majority vote (high for two or three 1s).
3. Wire D0..D3 of a bcd_7seg directly to Q0..Q3 of a counter_4, and connect a..g straight to a seven_seg display. Clocking the counter counts cleanly through 0..9 and continues through hex A..F.

## Worked walkthroughs

### Full adder check and chaining

For $A = 1$, $B = 1$, $C_{in} = 0$:

$$\text{Sum} = 1 \oplus 1 \oplus 0 = 0 \qquad C_{out} = (1)(1) + 0(0) = 1$$

Representing binary $10_2 = 2$. With $A = 1$, $B = 1$, $C_{in} = 1$: Sum = 1, Cout = 1 ($11_2 = 3$).

### 4-bit magnitude comparison

On ic_7485, set $A = 1001_2$ (A3=1, A2=0, A1=0, A0=1, decimal $9$) and $B = 0111_2$ (B3=0, B2=1, B1=1, B0=1, decimal $7$). Bit 3 already decides the comparison ($A_3=1 > B_3=0$), so GT = 1, EQ = 0, LT = 0.

### Building a 4:1 multiplexer tree

To choose among four signals (D0..D3) using two select bits (S1 MSB, S0 LSB) from mux_2 blocks alone: wire D0, D1 into the first mux_2 controlled by S0; wire D2, D3 into the second mux_2 also controlled by S0; then feed both outputs into a third mux_2 controlled by S1. Total count: **three** 2:1 multiplexers.

## Check yourself

1. A full adder receives $A=1$, $B=1$ and $C_{in}=1$. Find Sum and Carry. **Answer:** Sum is $1$ and Carry is $1$ because the total is binary $11$.
2. What does a multiplexer do? **Answer:** It connects one selected data input to a single output according to its select inputs.
