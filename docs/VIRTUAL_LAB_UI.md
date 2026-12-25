# Virtual Lab screen layout (owner's order, 2026-12-25)

This replaces the layout in VIRTUAL_LAB_PLAN.md section 4. Keep the app theme and circuit-board look. Change UI only: keep every working feature and the engine.
The layout idea follows common phone circuit simulators (Proto style). Draw our own icons; copy no assets.

## Main screen: the board fills everything
Only these float over it:
- **Top left:** one round button that opens the components drawer.
- **Bottom right:** round **+** button (opens the same drawer) and a **Settings** button beside it.
- **Bottom left:** round **Run/Pause** button (large) with **Reset** above it.
Remove the top toolbar row (Scope, Export, Labs, Files, Import, PNG) and the large "+ Add" button. Nothing else is permanently on screen.

## Components drawer (slides from the left, about 60% width)
- Every component, grouped with headings and a thin accent underline: Sources, Linear, Diodes, Transistors, Switches, Integrated circuits, Sensors, In/Out, Dependent sources, Other, Gates, Digital, 7400, 4000.
- Two columns: large symbol, name below. Long names wrap on whole words.
- Floating search button at the bottom of the drawer.
- Tap a part: it is placed at the centre of the view and the drawer closes.
- Close by tapping outside, swiping, or Back.
- Show only parts that really simulate; hide empty groups.

## Settings panel (slides from the right, about 65% width)
- Top: circuit name with a rename pencil.
- Switches: show voltage, current, labels, values, coloured labels, description, IEC symbols, wire resistance.
- Time step, simulation speed, current speed, each adjustable.
- Bottom: one wide **Actions** button: Scope, Labs (ready experiments), Files (save/open), Import, Export, PNG.
Hide any switch that does nothing yet.

## Oscilloscope
- Opens from Actions or by selecting a part. Slim panel at the top, at most 35% of the height, no big card.
- Trace, then one row: RMS, P-P, Min, Max, Avg.
- Small gear (channels, V/div, T/div, probe pin), hide and close icons. Channel and part chips live inside the gear.

## Selection bar
- A small floating bar near the selected part (rotate, edit, duplicate, delete). It must not cover the bottom buttons or the part.

## Also fix
- Part names and values must not overlap pins, wires or symbols.
- A part with an unconnected pin shows that pin highlighted.
- Board stays full screen under the notch; buttons respect insets.

## Done when
On a phone, the idle lab shows only the board, the circuit, the top-left button and the bottom buttons. Do not add automatic workflow triggers.
