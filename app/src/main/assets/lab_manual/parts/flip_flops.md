# Latches, Flip-Flops, Counters, and Shift Registers

> Sequential building blocks that retain binary state through feedback. Covers the SR latch (`latch_sr`, `ic_4043`), edge-triggered flip-flops (`ff_d`, `ff_jk`, `ff_t`, `ic_4013`), binary/decade counters (`counter_4`, `ic_7493`, `ic_4017`), and 4-bit shift registers (`sipo_4`, `piso_4`).

## Memory built from cross-coupled feedback

Combinational gates forget an input the instant it changes. Sequential circuits remember by looping gate outputs back to their own inputs: two cross-coupled NOR or NAND gates lock into one of two stable voltage pairs—either $(Q=1, \overline{Q}=0)$ or $(Q=0, \overline{Q}=1)$—and stay parked there indefinitely as long as power remains on.

The crucial divide in sequential design is **level-sensitive vs. edge-triggered**:

- A **latch** (`latch_sr`, `ic_4043`) responds continuously whenever its control inputs are active. That simplicity makes it useful for contact debouncing or simple set/reset flags, but dangerous inside synchronous feedback loops where changes race around before inputs settle.
- A **flip-flop** (`ff_d`, `ff_jk`, `ff_t`, `ic_4013`) pairs two latches in a master–slave (or edge-detector) arrangement so `Q` updates strictly on a sharp clock transition—here, the **rising edge** of `CLK`.

## Characteristic equations for each memory element

Writing $Q$ for the stored bit and $Q^+$ for the value adopted on the next rising clock edge:

$$\text{D:}\; Q^+ = D \qquad \text{T:}\; Q^+ = T \oplus Q \qquad \text{JK:}\; Q^+ = J\overline{Q} + \overline{K}Q$$

- **D flip-flop (`ff_d`, `ic_4013`):** the workhorse data register. Whatever logic level sits at `D` when `CLK` rises is captured onto `Q` (with opposite `Q'`). Connecting `Q'` back to `D` turns it into a divide-by-2 toggle.
- **JK flip-flop (`ff_jk`):** the universal flip-flop. `J=0, K=0` holds state; `J=1, K=0` sets `Q=1`; `J=0, K=1` resets `Q=0`; and **`J=1, K=1` toggles `Q`** on every rising clock edge.
- **T flip-flop (`ff_t`):** dedicated toggle stage (`T=0` holds, `T=1` flips). Equivalent to a JK flip-flop with `J` and `K` tied together.
- **SR latch (`latch_sr`, `ic_4043`):** unclocked storage. `S=1, R=0` sets `Q=1`; `S=0, R=1` resets `Q=0`; `S=0, R=0` holds the previous state.

## Counters and shift registers

Chaining toggle flip-flops creates **frequency dividers and binary counters**. With $N$ stages clocked at frequency $f$, stage $k$ (starting at `Q0` as the least significant bit) divides by $2^{k+1}$:

$$f_k = \frac{f}{2^{k+1}}$$

- **4-bit binary counter (`counter_4`, `ic_7493`):** steps `0` through `15` (`0000` to `1111`), wrapping back to `0` on the 16th rising clock edge. Driving `RST` HIGH clears all outputs to `0`.
- **Decade Johnson/ring counter (`ic_4017`):** outputs ten decoded *one-hot* lines (`Q0` through `Q9`). Only one output is HIGH at a time, stepping from `Q0` to `Q9` on rising `CLK` edges and wrapping back to `Q0`—ideal for LED chasers, sequential step timers, and divide-by-10 clocks.
- **SIPO 4-bit shift register (`sipo_4`):** Serial-In, Parallel-Out. On each rising `CLK` edge, existing bits shift one stage deeper and the value at `DATA` enters `Q0`. After four clocks, four serial bits appear simultaneously across `Q0..Q3`.
- **PISO 4-bit shift register (`piso_4`):** Parallel-In, Serial-Out. When `LD` is HIGH, the four parallel inputs `D0..D3` load directly into the register; once `LD` goes LOW, rising `CLK` edges shift those bits out sequentially on `OUT`.

## Timing hazards in real hardware vs. the simulator

Real flip-flops fail silently if you violate two timing windows around every clock edge: **[[setup time]]** ($t_{su}$, how long data must be stable *before* the rising edge) and **[[hold time]]** ($t_h$, how long data must remain steady *after* the edge). Violating either can trap an internal latch halfway between `0` and `1`—a condition called **[[metastability]]**, where `Q` hovers unpredictably before settling randomly many nanoseconds later. On a breadboard, an unconditioned push button bounces mechanically dozens of times in a few milliseconds, clocking a counter 5–30 steps on a single press unless debounced with an RC + Schmitt trigger or SR latch.

In this lab's `LogicDevices.kt` and `IcDevices.kt`, **all flip-flops, counters, and shift registers share these exact model traits**:

- Every clocked device updates on the **rising edge** of `CLK` (crossing upward past `2.5 V`), with `0 V` LOW, `5 V` HIGH, `50 Ω` output resistance, and a 1-step commit delay.
- All stored states initialize cleanly to `0` at simulation reset.
- **`latch_sr` and `ic_4043` hold their previous state when `S = R = 1`**—whereas real NOR-based SR latches drive both `Q` and `Q'` to `0` simultaneously (the "forbidden" state) and race unpredictably if both inputs release together.
- There is no setup/hold window, no metastability, no ripple-clock skew between counter bits, and no switch bounce unless injected by an external signal.

## Observing frequency division on the scope

1. Place a `square_source` set to amplitude **$2.5\,\text{V}$**, offset **$2.5\,\text{V}$** (so it swings strictly between $0\,\text{V}$ and $+5\,\text{V}$—never feed a negative sine wave straight into logic pins), frequency $1\,\text{kHz}$.
2. Wire `+` to `CLK` on a `counter_4`, ground `-`, and tie `RST` to a `logic_in` held at `0`.
3. Put CH1 on `CLK` and CH2 on `Q0` ($2\,\text{V/div}$, $500\,\mu\text{s/div}$). CH2 toggles once per rising edge of CH1, showing a clean $500\,\text{Hz}$ square wave.
4. Move CH2 to `Q1` ($250\,\text{Hz}$), `Q2` ($125\,\text{Hz}$), and `Q3` ($62.5\,\text{Hz}$).

## Numerical examples

### Modulo wrap-around

A `counter_4` starts at `0` and receives $19$ rising clock pulses:

$$19 \bmod 16 = 3 = 0011_2 \implies Q_3=0,\; Q_2=0,\; Q_1=1,\; Q_0=1$$

Send the same $19$ pulses into an `ic_4017` decade counter instead: $19 \bmod 10 = 9$, so **only `Q9`** is HIGH while `Q0..Q8` are LOW.

### Selecting a clock-divider tap

To derive $125\,\text{Hz}$ from a $1\,\text{kHz}$ clock:

$$\frac{1000}{125} = 8 = 2^3 = 2^{2+1} \implies \text{use } Q_2$$

### Serial shift sequence

Starting from `0000`, clock the serial stream `1, 0, 1, 1` (leftmost bit first) into `sipo_4` (`DATA` sampled on rising `CLK`). Stepping through the four clocks shifts earlier bits from `Q0` toward `Q3`: after pulse 1 `0001`, pulse 2 `0010`, pulse 3 `0101`, pulse 4 **`Q3=1, Q2=0, Q1=1, Q0=1`**. The most recently clocked bit always sits at `Q0`.
