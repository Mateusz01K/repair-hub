# Use cases

Mermaid has no native use-case diagram, so actors are drawn as rounded nodes and use cases as stadiums.

```mermaid
flowchart LR
    admin([Admin])
    tech([Technician])
    customer([Customer])
    agent([PC agent - Python])
    bench([Test bench - C++ / ESP32])

    subgraph RepairHub
        uc1([Register customer and device])
        uc2([Open work order])
        uc3([Build the team for an order])
        uc4([Change order status])
        uc5([Document work in the work log])
        uc6([Report a problem and propose a solution])
        uc7([Use parts from stock])
        uc8([Send diagnostic report])
        uc9([Print repair report])
        uc10([Manage parts and technicians])
        uc11([Check dashboard])
    end

    customer -. brings device .-> uc1
    tech --> uc1 & uc2 & uc3 & uc4 & uc5 & uc6 & uc7 & uc9 & uc11
    admin --> uc10
    admin --> uc11
    agent --> uc8
    bench --> uc8
    uc9 -. given to .-> customer
```

Admin can do everything a technician can, plus manage parts stock and accounts.
