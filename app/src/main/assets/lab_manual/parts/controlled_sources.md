# Controlled (Dependent) Sources

> Ideal four-terminal mathematical blocks whose output voltage or current scales proportionally with a sensed voltage or current elsewhere in the circuit. Covers VCVS, VCCS, CCVS, and CCCS on control pins C+, C- and output pins O+, O-.

## Abstraction blocks for modeling amplifiers and active devices

You cannot buy a bare "VCVS" in a plastic DIP package at an electronics shop. Controlled sources are **theoretical and SPICE modeling primitives**—the exact building blocks engineers use to turn complex transistors, op-amps, sensors, and feedback loops into clean linear equivalent circuits solvable by nodal analysis.

Each block carries four terminals divided into two isolated ports: a **control port (C+, C-)** that measures the governing variable, and an **output port (O+, O-)** that injects the resulting voltage or current.

- **VCVS (Voltage-Controlled Voltage Source):** $V_o = A\,V_c$. Input port draws zero current (infinite impedance); output port behaves as an ideal voltage source ($0\,\Omega$ impedance). Models an ideal op-amp, voltage buffer, or instrumentation amplifier.
- **VCCS (Voltage-Controlled Current Source):** $I_o = g_m\,V_c$ (transconductance $g_m$ in siemens, $\text{S} = \text{A/V}$). Input port draws zero current; output port behaves as an ideal current source (infinite impedance). Models a MOSFET in saturation, a small-signal BJT ($g_m = I_C/V_T$), or a transconductance amplifier (OTA).
- **CCVS (Current-Controlled Voltage Source):** $V_o = r_m\,I_c$ (transresistance $r_m$ in ohms, $\Omega = \text{V/A}$). Input port inserts an ideal 0 V short-circuit current sense branch—wire it **in series** with the sensed current. Models a transimpedance photodiode amplifier.
- **CCCS (Current-Controlled Current Source):** $I_o = \beta\,I_c$ (dimensionless current gain $\beta$). Input port is an ideal 0 V sense branch placed **in series** with the sensed current. Directly models a bipolar junction transistor's active-region relation $I_C = \beta I_B$.

## The governing equations and the SPICE sign trap

$$V_o = A\,V_c \qquad I_o = g_m\,V_c \qquad V_o = r_m\,I_c \qquad I_o = \beta\,I_c$$

where $V_c = V_{C+} - V_{C-}$ and $I_c$ is the conventional current entering C+ and leaving C-.

For a dependent current source, first identify the arrow direction. A positive calculated current flows in the arrow's direction; a negative result means the actual current flows the other way:

- For **voltage outputs (VCVS, CCVS)**, $V_{O+} - V_{O-} = V_o$ (positive O+ with respect to O-).
- For **current outputs (VCCS, CCCS)**, positive current $I_o$ flows **internally from O+ down to O-**—meaning current *leaves* O- and *enters* O+ from the external circuit! Consequently, if you ground O- and hang a load resistor $R_L$ from O+ to ground, current pulls *down* through O+, driving the O+ node **negative**:

$$V(O+) = -I_o\,R_L$$

(That exact sign matches an inverting common-emitter or common-source amplifier: a positive input $v_{be}$ or $v_{gs}$ increases collector/drain current pulled *downward* toward the grounded emitter/source, pulling the collector/drain node voltage *down*!)

Zero power-supply rails—ask for $A = 1000$ on $5\,\text{V}$ and it happily outputs $5000\,\text{V}$.
- Infinite bandwidth and zero phase lag—no slew rate, no Miller capacitance.
- Infinite input resistance for VCVS/VCCS, strictly 0 Ω sense branch for CCVS/CCCS.
- Zero output current limit and zero output impedance (VCVS/CCVS) or infinite output impedance (VCCS/CCCS).

Never wire the C+ and C- pins of a **CCVS or CCCS directly in parallel across a voltage source**: because the sense port is a zero-ohm wire, it creates a dead short and yields a singular matrix error or infinite current.

## Verifying polarity and gain on the circuit grid

1. Build a CCVS test: connect a $5.0\,\text{V}$ DC source in series with a $1.0\,\text{k}\Omega$ resistor into C+, and ground C-. That sets $I_c = 5.0\,\text{mA}$.
2. Ground O-, place a $1.0\,\text{k}\Omega$ load from O+ to ground, and set $r_m = 100\,\Omega$.
3. Probe O+: it reads **$+0.50\,\text{V}$** ($100\,\Omega \times 5.0\,\text{mA}$).
4. Swap to a VCCS with $g_m = 10\,\text{mS}$, apply $V_c = +1.0\,\text{V}$ across C+/C-, keep O- grounded and a $1.0\,\text{k}\Omega$ load from O+ to ground: O+ reads **$-10.0\,\text{V}$**, confirming the SPICE current-sink convention directly.

## Worked examples

### Ideal voltage buffer / amplifier (VCVS)

With gain $A = 2.0$ and $V_c = 3.0\,\text{V}$:

$$V_o = 2.0 \times 3.0 = 6.0\,\text{V}$$

independent of load resistor value.

### Common-source MOSFET equivalent (VCCS)

Represent a MOSFET biased at $g_m = 10\,\text{mS}$ driving drain resistor $R_D = 1.0\,\text{k}\Omega$ with small-signal gate input $v_{gs} = 1.0\,\text{V}$. Ground O- (source) and attach $R_D$ between O+ (drain) and ground:

$$I_o = 0.010\,\text{S} \times 1.0\,\text{V} = 10\,\text{mA} \qquad V_o = -I_o R_D = -10.0\,\text{V}$$

Matching the textbook inverting gain $A_v = -g_m R_D = -10$.

### Sizing a current mirror / BJT model (CCCS)

To produce $I_o = 10\,\text{mA}$ from a control base current of $I_c = 2.0\,\text{mA}$:

$$\beta = \frac{I_o}{I_c} = \frac{10\,\text{mA}}{2.0\,\text{mA}} = 5.0$$

## Check yourself

1. An ideal voltage-controlled voltage source has gain $A_v=4$ and differential control voltage $0.75\,\text{V}$. Find its output. **Answer:** $V_o=A_vV_c=3.0\,\text{V}$.
2. A dependent current source has a negative calculated current relative to its arrow. What does that mean? **Answer:** The actual current flows opposite to the arrow direction.
