# Test bench wiring

ESP32 DevKit + INA219 current/voltage sensor + a MOSFET-switched power resistor as the load.
The device under test (a laptop charger or an 18650 cell) is connected to `DUT+` / `DUT-`.

```mermaid
flowchart LR
    subgraph DUT[Device under test]
        dutp[DUT +]
        dutn[DUT -]
    end
    subgraph INA[INA219 module, external 0.01 Ω shunt]
        vinp[VIN+]
        vinn[VIN-]
        sda[SDA]
        scl[SCL]
        vcc[VCC]
        gnd1[GND]
    end
    subgraph ESP[ESP32 DevKit V1]
        g21[GPIO21 SDA]
        g22[GPIO22 SCL]
        g25[GPIO25]
        v33[3V3]
        gnd2[GND]
        usb[USB to PC]
    end
    subgraph LOAD[Electronic load]
        r[Load resistor<br/>10 Ω 50 W for 19 V<br/>or 3.3 Ω 10 W for 18650]
        q[IRLZ44N MOSFET<br/>low-side switch]
        rg[100 Ω gate resistor]
        rpd[10 kΩ pull-down]
    end

    dutp --> vinp
    vinn --> r --> q
    q -->|source| dutn
    dutn --- gnd1
    gnd1 --- gnd2
    g25 --> rg --> q
    rpd --- q
    g21 --- sda
    g22 --- scl
    v33 --- vcc
    usb -. JSON lines .-> pc[PC: bench_bridge.py]
```

| From | To | Notes |
|---|---|---|
| DUT + | INA219 VIN+ | high side current measurement |
| INA219 VIN- | load resistor | |
| load resistor | MOSFET drain | |
| MOSFET source | DUT - and common GND | |
| ESP32 GPIO25 | MOSFET gate through 100 Ω | 10 kΩ gate pull-down keeps the load off during boot |
| ESP32 GPIO21 / GPIO22 | INA219 SDA / SCL | I²C, address 0x40 |
| ESP32 3V3 / GND | INA219 VCC / GND | |

Safety notes:
- The load resistor gets hot: 19.5 V on 10 Ω is ~38 W (≈2 A, the `load_current_a` of the charger profile), so the charger test runs only 10 s
  (`duration_s` in the profile) and the resistor sits on a heatsink.
- The firmware opens the MOSFET when the current goes over `max_current_a` or the cell reaches
  `cutoff_voltage_v`, and on the `stop` command.
- The INA219 bus input is limited to 26 V; do not test supplies above 24 V with this bench.
