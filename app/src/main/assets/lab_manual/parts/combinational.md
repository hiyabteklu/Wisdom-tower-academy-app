# Combinational Logic Blocks

> Outputs depend only on the present inputs.

## What they are

- **MUX 2:1:** SEL picks D0 or D1.
- **DEMUX 1:2:** SEL sends IN to Y0 or Y1.
- **Full adder:** adds A, B and Cin.
- **7485:** compares two 4-bit numbers.
- **BCD to 7-segment and 4511:** drive segments a to g. D0 is the lowest bit.

## The equations

$$Y = \overline{S}D_0 + SD_1$$

$$Sum = A \oplus B \oplus C_{in}$$

$$C_{out} = AB + C_{in}(A \oplus B)$$

## Real parts and our model

Inputs above $2.5\,\text{V}$ count as $1$. Outputs are $0$ or $5\,\text{V}$, one simulation step later. Our decoders also show A to F for values above $9$, and have no latch or blanking pins, unlike a real 4511.

## Measure it here

1. Connect three Logic Inputs to A, B and Cin of the full adder.
2. Put Logic Probes on Sum and Cout.
3. Toggle through all eight cases.

## Worked examples

### 1. Basic

$A=1$, $B=1$, $C_{in}=0$ gives Sum $0$, Cout $1$.

### 2. Exam style

7485 with $A = 1001$ and $B = 0111$: only GT is high.

### 3. Design

A 4:1 MUX needs three 2:1 MUXes.

## Mistakes to watch for

- **Reversing bit order.** Bit $0$ is the least significant.
- **Floating inputs.** They read as $0$.

## Check yourself

1. Does combinational logic have memory? **Answer:** No.
2. Outputs of a full adder? **Answer:** Sum and Cout.
3. Segments lit for $1$? **Answer:** b and c.
