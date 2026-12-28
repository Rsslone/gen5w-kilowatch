# Smart charging

![Tonight's plan: on its own, the battery sits at 80% for almost 10 hours; with Smart charging it charges just in time to 65%](mockups/tonight.png)

- **Ready just in time** delays charging until you're ready to leave, resulting in less high SoC (State of Charge) strain on your battery. Can be learned between your saved places, or use your vehicles on-board schedules.
- **Just enough for tomorrow** uses the usual energy for the departure weekday plus a buffer of 10–90 percent, never above your maximum target.
- **Warm the car before I leave** uses a free departure slot on cold nights at learned places to warm your car while in Learned mode.

## Choosing the departure source

**Learn** It uses your history of plug-ins and departures of your saved places to estimate your departure times. 

**Departure Schedule** uses the departure schedule in your cars on-board settings while at home.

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
