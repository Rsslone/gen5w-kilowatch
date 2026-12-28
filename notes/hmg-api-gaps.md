# HMG-API: gaps in vehicle readings and commands

*As of December 28, 2026, checked against HMG-API commit `70be689`.*

HMG-API covers general car state well: gear, doors, speed, seats, buttons and preconditioning. **Its main gap is charging.** A mod can read the battery level and whether the car is charging, but not the charge limit, charging power, time left or plug type. It also can't change any charge setting.

[Kilowatch](https://github.com/zpoon/gen5w-kilowatch), an EV charging app, is used here as the measure because it needs most of these:

| | Kilowatch uses | In HMG-API | Coverage |
|---|---:|---:|---:|
| Status values | 55 | 11 | 20% |
| Car service calls that change something | 12 | 4 | 33% |

New hook points are paused until HMG-API 2.0 finishes remapping every car. Most of the additions below need new points, so for now this is a list to agree on, not code to submit.

## What's already there

- **41 readings:** gear, speed, doors, power state, steering, pedals, 12V level, battery level and health, battery conditioning, odometer, outside temperature, and seat and wheel heat.
- **9 commands:** charge door, seat heat, seat ventilation, wheel heat, battery conditioning, ambient light, guide lines, rear camera and startup notice.
- **4 car events:** `parked`, `unparked`, `shutdown` and `wake`.
- **Safeguards:** a mod declares what it needs, the owner is asked before a mod sends commands, and every command has its own checks.

The gaps below fit into this design. None of them needs a new one.

## Missing readings

Unless noted, these come from the EV service HMG-API already uses for `hv.soc` (`IHEVService.getHEVStatus`). Each one mostly needs a new flag mapped, not a new connection to the car. The names in the first column are suggestions.

### Charging (do these first)

| Suggested name | What it is | Stock source | Confidence |
|---|---|---|---|
| `charge.limit_ac`, `charge.limit_dc` | Charge limits, % | `TARGET_SOC_SLOW`, `TARGET_SOC_QUICK` (0.5% steps) | Confirmed on a car |
| `charge.power_ac` | AC charging power, kW | `OBC_ACPWRDIS` (0.1 kW steps) | Confirmed on a car |
| `charge.plug` | Plugged in, AC or DC | `STD_CHA`, `FAST_CHARGING` | AC confirmed, DC not |
| `charge.time_left` | Minutes left | `CHARGING_INTEGRATED_REM_TIME` | Needs a check on DC |
| `charge.current_setting` | Charging speed: 100, 90 or 60% | `VCMS_CHGINCURRMODSTA` | Confirmed on a car |
| `charge.port_open` | Charge port door | Body control listener, `onCDMChanged` | Confirmed on a car |
| `charge.power_dc` | DC charging power, kW | Telematics CAN service | Unit not confirmed |

The EV service has no live DC power reading. `VCRM_QCKCHRGPWR_CUSTOM` looks like one, but it didn't follow a real charge.

### Range and battery size

| Suggested name | What it is | Stock source |
|---|---|---|
| `range` | Range now | `ELECTRIC_DTE` |
| `range.at_limit_ac`, `range.at_limit_dc` | Range at each charge limit | `DTE_SLOW_CHARGER_SOC`, `DTE_QUICK_CHARGER_SOC` |
| `hv.capacity` | Battery size when new | `BMS_EVENERGYCAPA` |

Two things to handle:

- `ELECTRIC_DTE` can read 0 for a moment as the car goes on or off.
- `BMS_EVENERGYCAPA` doesn't drop as the battery ages. Usable size needs `hv.health` as well.

### Schedules

| Suggested name | What it is | Stock source |
|---|---|---|
| `schedule.offpeak` | Off-peak hours and mode | `getLastEconomicChargeTime` |
| `schedule.departure` | Departure times, days and climate | `getLastDepartTimeNClimateSet` |

Both return a list of numbers, while HMG-API readings are single values. They would need either several names each or a new kind of reading. Both can also read as all zeros while the car is asleep, which shouldn't be taken for a real schedule.

### Energy use

| Suggested name | What it is | Stock source |
|---|---|---|
| `power.motor` | Drive power, negative while braking | `MCU_MG1PWRAVNKWVAL`, `MCU_MG2PWRAVNKWVAL` |
| `power.climate` | Climate power | `DATC_CLMTPWRCNSMPTN_W` (20 W steps) |
| `power.electronics` | Electronics power | `PWR_OTHER_ECU` (10 W steps) |
| `power.battery_care` | Heating and cooling the battery | `XEV_BATHEATPWRMONCON_W`, `DATC_BATTERYCOMPPWRCON_W` |
| `energy.regen` | Energy recovered this drive | `MCU_MG1GENPOWER_WH`, `MCU_MG2GENPOWER_WH` |

These scales are for cars with `HEV_CANDB_GEN` 2 or later. Older cars use other readings, so HMG-API should check the generation and return `-` instead of a wrong number.

### V2L, Utility Mode and 12V

| Suggested name | What it is | Stock source |
|---|---|---|
| `v2l.limit` | Level V2L stops at | `CHRG_V2XDISCHRGLIMSOCVAL_SYNC` (0.5% steps) |
| `v2l.time_left` | V2L time left | `VCMS_V2L_EST_DISCHG_RMNTIME` |
| `utility_mode` | Utility Mode on | `VCU_UTILMODUSMSTA` (1 off, 2 on) |
| `battery12v.charging` | Car is charging the 12V battery | `CF_LDC_12VCHARGE` |

The V2L time can be filled in even when V2L is off, so it shouldn't be used to tell whether V2L is running.

## Missing commands

Each of these is a call to one of the car's own services, not a raw CAN message. HMG-API would still review each one separately.

| Command | Stock call | Tried on a car | Main risk | Suggested checks |
|---|---|---|---|---|
| Charge limits | `setTargetSOC` | Yes | A low limit left behind | 50–100% only, read back afterwards |
| Charging speed | `setVCMSCurrent` | Yes | Slower charge than expected | Only the car's three settings |
| Stop or start AC charging | `requestImmediatelyCharging` | Yes | A stop that is never released could block charging | Always release, even after a crash. Start only in Park and below the limit |
| Conditioning setting | `setBatteryConditioning` | Not confirmed | Two mods undoing each other | On or off only, one mod at a time |
| Off-peak hours | `setEconomicChargeTime` | Not confirmed | The car not charging overnight | Keep the owner's schedule and put it back |
| Departure times and climate | `setDepartTimeNClimateSet` | Not confirmed | Overwriting the owner's departure | Change one slot, keep the rest as read |
| V2L limit | `setV2XDischrgLimSocVal` | Not confirmed | Draining the battery further than expected | 20–80% in steps of 10 |
| Utility Mode | `setUtilModeSet` | Not confirmed | It drains the battery, and only the power button ends it | READY and Park, on the owner's tap only |

`setVCMSCurrent` only applies to cars that report `VCMS_CHGINCURRMODSTA`. Others use `setOBCCurrent`.

### Checks worth adding to existing commands

- **`charge_door close`** only checks for Park. Kilowatch also requires that nothing is plugged in and that the door reads open.
- **`conditioning start`** checks READY, the owner's setting and battery temperature. Kilowatch also requires at least 20% charge and Utility Mode to be off.

## Gaps for mod authors

- **No charging events.** Mods can't be told about a plug-in, an unplug, or a charge starting or ending. They have to keep asking.
- **No change notifications.** A mod's app asks for readings with `HmgApi.vehicle(...)`. The API plan describes subscribers getting changes, but the client library has no way to subscribe.
- **No shared "put it back" rule for charge settings.** Ambient light and guide lines already restore the owner's setting when a mod lets go. Charge limits and schedules would need the same.
- **Little detail on raw values.** `charging`, `hv.health` and `hv.ready` are listed as raw, without saying what each number means.
- **12V sensor flags may never be filled in.** `battery12v.sensor_state`, `sensor_invalid` and `sensor_error` were always 0 in the Battery Watchdog logs checked so far. The documentation should say that 0 doesn't prove the sensor is healthy.

## Suggested order

1. **Agree on names and units.** This can happen during the 2.0 pause. HMG-API already has two related open issues: #45 (readings for EV routing and charging) and #505 (seat belts and climate state).
2. **Add the confirmed charging readings:** limits, AC power, plug, charging speed and port door. They're read-only and useful to the most mods.
3. **Add range, battery size and time left.**
4. **Add plug and charge events,** so mods can stop polling.
5. **Add charge limits and charging speed as commands.** Both are confirmed on a car and easy to read back.
6. **Add stop and start,** once releasing a stop is guaranteed after a crash or restart.
7. **Add energy use, V2L and 12V readings.**
8. **Leave schedules for last.** They're the most complicated and can stop a car from charging overnight.

## What to leave out

- **Anything that identifies the car or owner:** VIN, serial numbers and Plug & Charge contract IDs.
- **Raw CAN messages.** HMG-API's own rules already exclude these.
- **DC power limits** (`setQckChrgCustom`, `setMaxPowerModVal`). No stock app in the firmware checked uses them, so what their values mean is a guess.

## Open questions

- Will 2.0 change how readings are added, or only how cars are mapped?
- Should schedules be split into single values, or should HMG-API support lists?
- Should charge commands need a separate owner switch, like the startup notice does?
- Who can test on cars other than the Ioniq 5? Most of the results above come from US Ioniq 5s.

## How this was checked

- **Coverage** was counted from the reading and command lists in both projects' source code. "Status values" are the stock signals Kilowatch decodes. Vehicle speed isn't included, and both projects have it.
- **"Confirmed on a car"** means it was seen working in Kilowatch on at least one car. It doesn't mean every model works the same way.
- **Issues #45 and #505** are listed by title. Their discussions weren't reviewed for this document.
