# Smart charging

![Tonight's plan: on its own, the battery sits at 80% for almost 10 hours; with Smart charging it charges just in time to 65%](mockups/tonight.png)

In **Settings → Smart charging**, turn on the features you want. All three start off. Save a Home spot and allow Kilowatch to change charging settings first.

- **Ready just in time** delays charging only at Home. Choose a ready margin of 5–60 minutes in five-minute steps. The default is 30 minutes. This is the total time the battery should spend at target before departure. Actual times vary with charging speed, the car’s ten-minute slots and, in Learn mode, any earlier off-peak cutoff.
- **Just enough for tomorrow** uses the usual energy for the departure weekday plus a buffer of 10–90 percentage points. The target rounds up to a five-point step, with a 50% minimum and your AC limit as the ceiling. A full charge takes priority.
- **Warm the car before I leave** uses a free departure slot on cold nights at learned places. With Departure Schedule at Home, the car keeps control of both slots and climate.
- **Tonight’s plan** opens from Charging or Settings. While unplugged, you can preview a Home charge without changing the car.

## Choosing the departure

**Learn** is the default. It uses your history of plug-ins and departures. **Departure Schedule** uses the earliest enabled departure in either of the car’s two slots at Home, even if you leave in less than an hour. It needs a speed you enter or one measured Home AC session of at least one hour and 3 kWh. If the speed or schedule is unavailable, Kilowatch waits for data. Other places keep their learned behavior.

With **Departure Schedule**, turning on Ready just in time while connected at Home requests a fresh plan. Kilowatch also plans each time you plug in at Home. It temporarily replaces the vehicle’s off-peak window, so charging may happen outside your usual discounted hours.

If the vehicle’s hours change after Kilowatch sets them, **Using vehicle hours** appears in orange. Open **Tonight’s plan** to keep those hours or **Reapply Smart Charging**. Reapplying saves the newly selected vehicle hours for restoration when you unplug. Neither choice disables planning for future Home plug-ins.

Below the minimum, the car charges according to its own settings. **Continue Charge** lets it carry on. **Stop and Wait** asks the car to switch to the later off-peak window once the minimum is reached. Kilowatch needs to be awake to make that change. Once the car accepts the new hours, it can restart on its own.

## When there is no departure within 24 hours

- **Charge Now** temporarily switches off off-peak restrictions and leaves the limits alone.
- **Specific Profile** also applies the chosen preset’s limits and charging current until you unplug.
- **Hold and Wait** requires a later enabled departure and enough time to charge. It sets a ten-minute off-peak window. Each time the head unit wakes for a check, Kilowatch schedules the next check ten minutes earlier or sets the final charging window if departure is within 24 hours.

For a Monday 7 AM departure, plugging in Friday evening can give a Saturday 9 AM check, a Sunday 8:50 AM check, then a Monday 2 AM start if the battery needs 4½ hours and the margin is 30 minutes. The car can draw power during each check, even outside your usual hours. **If the head unit sleeps through the checks, the temporary window can repeat and the car may miss the target.** Verify wake behavior before relying on a hold.

## Restoring your settings

- **Your own settings come back** when you unplug or leave, or when you switch a part off. Anything you change by hand overnight stays as you set it.
- **Built not to leave you short:**
  - **Skip tonight**, on the Charging page while the car waits or has stopped at tonight's lower limit, puts your own schedule and limit back at once (leaving early, an unplanned trip).
  - Raise the limit after it planned (by hand, a preset, *100% once*) and it plans again for the new limit.
  - If a night ends well short of its plan (a charger that didn't start, slower charging than learned), *Ready just in time* pauses at that place until you resume it in Settings.
  - The warm-up is only set while plugged in, or at 50% or more, since unplugged it runs on the battery.

While the car waits, the Charging page shows the planned start or hold status.

![Smart charging waiting: starts 4:40 AM, ready by 7:10 AM, with Skip tonight](mockups/smart-waiting.png)

![Settings > Smart charging: tonight's plan, ready just in time and just enough for tomorrow](mockups/smart-charging.png)
