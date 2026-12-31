# Suggestions: Kilowatch gets to know its owner

A long-term goal (Nick, 2026-12-27), not a feature for one release. Nothing here is built yet.

**The goal:** Kilowatch learns how the owner drives, charges and leaves, and says the one thing worth doing now.
For the owner it's one line and a tap. Nothing to set up, no scores, no AI: rules, worked out in the car.

## Two rules that come before everything

1. **Never leave the owner short of charge.**
2. **Never cost the owner more.**

In that order: a cheaper night is never worth a car that isn't ready. Battery health comes third. When the data
doesn't settle it, Kilowatch says nothing, and the car charges as it would have without us.

**The two sides aren't equal.** "Plug in tonight" said once too often is a small nuisance. "No need to charge" said once
wrongly strands someone. So each suggestion needs proof in proportion to what it costs if it's wrong:

| Level | If it's wrong | Examples | Needs |
|---|---|---|---|
| **1. Charge more or sooner** | A needless plug-in | Plug in tonight; leave earlier for a charge | 3 like it |
| **2. Same charge, other time** | A higher bill, or not full in time | Wait for the cheap hours | The place's prices, its measured speed, a usual departure |
| **3. Charge less** | Short of charge | No need tonight; a lower limit would do | 8 like it, the worst of them still covered, and a good record in the silent run |

## How it can go wrong, and the guard for each

### Short of charge

| What goes wrong | Guard |
|---|---|
| A day that isn't like the others (a trip, an errand) | Says "usually", with what it's based on. Level 3 keeps at least 30 % after the **worst** day seen, not the usual one |
| The usual figures hide the bad days: `Habits.dayNeed` is the upper quarter and `Trips.next` covers four of five | Fine for level 1. Level 3 uses the highest of the last 60 days |
| Cold: more use, slower charging | Compare only with days about as cold (within 8 °C). None: add 25 %, and no level 3 below 0 °C |
| The charge doesn't start, or stops (plug, charger, power cut) | Waiting always ends with 2 h to spare. The head unit can be off, so we can't watch: the car's own schedule does the waiting, never us |
| Less current than when the speed was learned | Use the slowest of the last five charges there |
| Leaves earlier than usual | Ready by the earliest usual time, less 30 min (as Smart charging does) |
| Charges missing from the log | A gap in the odometer or the level within the last two weeks: no level 3 |
| New car, new job, holidays | Nothing until there's enough. If the last 5 days don't look like the pattern, back to nothing |
| Already low | Under 30 %: only "charge now". Never suggest waiting |

### Costing more

| What goes wrong | Guard |
|---|---|
| Waiting for hours that aren't cheaper | Only with prices the owner typed for that place. Never guess a tariff, and say the saving in money |
| The cheap hours are too short for the charge | Work out both ways. If it doesn't fit, say what does, or nothing |
| Prices out of date | Older than 6 months: ask if they're still right before using them |
| Idle fees: finished at a public charger and still plugged in | Away from home and work, never suggest waiting or a lower limit. On DC, say when it's nearly done ("Done in about 5 min"), as a toast |
| Paying for fast charging for nothing | "You have enough to get home, where it's $0.14" only when the level at home would be 20 % or more on the worst trip |
| Losses left out | Prices are for what comes from the wall (`Wall`) |
| A saving too small to matter | Under $0.50 a night: say nothing |

Kilowatch doesn't know a charger's idle fee or its grace time. It can't promise there won't be one: it can only say early
that the charge is about to end.

## What the owner sees

- **One line** on the Charging page, at most one a day, and only when it changes something.
- A tap opens it: what, why in one sentence ("Your last 8 Mondays used 28 to 35 %"), and **Do it**, **Not now**, **Don't suggest this**.
- "Not now" twice in a row: that one is quiet for a month.
- Nothing is sent without a tap, except by features the owner turned on.
- One switch, in Settings.
- When there's nothing to say, there's no line. "Still learning" is said only in Settings.

It speaks when the owner is there: arriving, plugging in, getting in. Not in the middle of the night: the head unit is often
off while parked and during a charge (seen in logs, 2026-12-27).

## What it uses

All of it is there already, and stays in the car.

| Data | Where | For |
|---|---|---|
| Plug-ins and unplugs, with place and level | `trips.csv`, `Habits` | When they leave, what a day out takes |
| Drives | `drives.csv`, `Drives`, `Trips` | Regular trips, and what they take when cold |
| Charges | `sessions.csv`, `Sessions`, `Wall` | Speed and cost at each place |
| Places and prices | `Plans`, `TimeOfUse` | Where they are, and the cheap hours |
| Time above 90 % | `Care` | Battery health, last in line |
| Outside temperature | Drives and sessions | Cold days |
| What they said to earlier suggestions | New, small | What not to say again |

Not used: the position itself, the speed, anyone's calendar, anything from the internet.

## Milestones

Each one has to hold before the next begins. No dates.

1. **Replay.** A tool, off the car: takes an owner's backup, walks through it day by day knowing only what was known then, and
   prints what it would have said and what happened. Counts: days it would have left them short (must be **0**), and money
   saved or lost.
2. **Silent.** The rules run in the car and only write to `suggestions.log`: what they'd have said, and the next day whether it
   was right. At least 4 weeks, on several cars.
3. **Help finding what's there.** The first line owners see offers Kilowatch's own features when their history fits:
   "You leave around 7:40 on weekdays. Have it ready by then?" (Smart charging, the plug-in reminder.)
4. **Level 1.** "Plug in tonight."
5. **Level 2.** "Wait for the cheap hours", with the saving.
6. **Level 3.** "No need tonight", "a lower limit would do". Only if the silent run has none that would have left anyone short.
   It may never be good enough; then it stays out.

After any suggestion that turned out wrong on the side of too little charge: that level is off for that car until its owner
turns it on again, and it's logged so it can be sent in.

## Open questions

- Does "Smart charging" become part of this, or stay a feature it offers?
- Is 30 % the right floor for everyone, or should it follow how far home is from a charger?
- Two drivers in one car: one pattern, or one for each of the car's profiles?
- How to ask owners for history to replay without their places (`Redact` hides the names; the times still say a lot).
- **Utility rates loaded per place** (Nick, 2026-12-27). Possible for US homes, as a starting point the owner checks, never as the price itself.
  - Source: OpenEI's Utility Rate Database (URDB): free with a key, by utility or by place, with time-of-use hours. Not covered: most other countries.
  - The hours are the useful part. The prices can be old, and may leave out part of the bill (supply or delivery; one user of the data found his filed rate was
    about half of what he paid). A wrong price breaks rule 2, so: hours from the plan, price typed from the bill, "check this against your bill" before it's used.
  - By utility and plan name, picked by the owner. The car's position never leaves it.
  - Not from the head unit: its old HTTPS may not reach the site, and the key can't ship in the app. A page on the phone or our own list of plans in the repo, then into the car.
  - Seasons are there (`core/Winter`, summer and winter hours and prices) and holidays (`core/Holidays`); tiers (price by the month's use) stay out.
  - Plans that change by the hour (day-ahead prices) are another feature. Public chargers: what the owner paid there last time.
