# Energy page: plan for 0.2.2

Agreed with Nick, 2026-12-28, from mockups. Steps 1 and 2 are built (not yet on a car); 3 and 4 come later.

## Build order

1. Smooth motion (improves the page people already have).
2. The graph's three views, the range warning, the design changes.
3. ccNC Energy widget.
4. Tap a row for its sheet.

## Layout (both looks)

- **Right side:** the big number is this drive's mi/kWh, titled "This drive" like "Using now". Under it: against the usual, driven (miles and kWh),
  Recovered, Range. "Climate used" moves to the Climate sheet; "In the battery" goes (it's on the Charging page).
- **Table:** units in the headings ("Now, kW", "Drive, kWh"), larger numbers, "Now" bolder than the drive. A part at zero is grey, the whole row.
- **Graph:** blue above the line (energy out), green below it (energy back). No gradient along its length.
- **Graph views:** a tap anywhere on it goes from the last 10 minutes to this drive to mi/kWh over distance (dotted line: the usual). Three small dots
  beside the title show which. Not three buttons: ccNC's look has about 40 px there.
- Kilowatch's own look: the graph uses the empty strip under it.
- Unchanged: the car, the ribbons, the rows' height, Losses with nothing under "Now".

## Range

The car's own figure, as a plain row. Ours only as a warning (Nick, 2026-12-28; first meant as the big number). Two long drives in owners' logs: the car
said 105 mi where the use came to 121, and 175 where it came to 159. So it's within 10 to 13 %, and steadier than ours from the level's half percents (90 to
112 mi on the first). Only the second kind can leave someone short. So the row turns amber, "158 mi · 140 at this rate", when what's in the battery at the
rate of the last 24 km (`core/Ride`, the car's energy totals with the losses) is under 90 % of the car's, until it's over 94 % again; never before 24 km.

## Motion

- Ribbon thickness: 0.7 s, ease in and out, no overshoot; done before the next reading, a second later.
- Ease the thickness with its sign, not the kW: it's each part's share of the power, and easing the kW through zero would make the others swell.
  Regen then narrows to nothing and grows back in green.
- On and off: from and to the thin line. The battery cells fade between blue and green.
- Graph: the scale and the newest point glide the same way.
- **Numbers don't animate.** They change with each reading, as before, the big one too (Nick: counting was distracting, 2026-12-28).
- Paths are made once per reading today. While something eases they're made per frame: only then, and only the ones that move. Look at it on a car in
  the first beta; if it stutters, ease only the drivetrain's.

## Sheets

- Climate: its kWh and share of this drive, the range it cost, the usual, its power over the drive.
- Losses: one line on what it is and where the figure comes from.
- The others the same way.

## ccNC widget

Exists already (kW, efficiency, climate). With the car off: the last drive, in place of "Shows while the car is on".

## Left out

A parked page with the last 7 days (Nick, 2026-12-28), a live figure for losses, scores or tips while driving, more rows.
