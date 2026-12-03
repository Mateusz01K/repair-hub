package com.repairhub.seed;

import com.repairhub.customer.Customer;
import com.repairhub.customer.CustomerRepository;
import com.repairhub.device.Device;
import com.repairhub.device.DeviceRepository;
import com.repairhub.device.DeviceType;
import com.repairhub.diagnostic.DiagnosticReport;
import com.repairhub.diagnostic.DiagnosticReportRepository;
import com.repairhub.diagnostic.DiagnosticResult;
import com.repairhub.diagnostic.DiagnosticSource;
import com.repairhub.issue.Issue;
import com.repairhub.issue.IssueRepository;
import com.repairhub.issue.IssueStatus;
import com.repairhub.part.Part;
import com.repairhub.part.PartRepository;
import com.repairhub.part.PartUsage;
import com.repairhub.part.PartUsageRepository;
import com.repairhub.technician.Specialization;
import com.repairhub.technician.Technician;
import com.repairhub.technician.TechnicianRepository;
import com.repairhub.technician.TechnicianRole;
import com.repairhub.workorder.OrderAssignment;
import com.repairhub.workorder.OrderAssignmentRepository;
import com.repairhub.workorder.Priority;
import com.repairhub.workorder.StatusHistoryEntry;
import com.repairhub.workorder.StatusHistoryRepository;
import com.repairhub.workorder.WorkOrder;
import com.repairhub.workorder.WorkOrderKind;
import com.repairhub.workorder.WorkOrderRepository;
import com.repairhub.workorder.WorkOrderStatus;
import com.repairhub.worklog.WorkLogEntry;
import com.repairhub.worklog.WorkLogRepository;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Demo data for the "dev" profile. Runs only when the database has no technicians yet. */
@Component
@Profile("dev")
public class DevDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private final TechnicianRepository technicians;
    private final CustomerRepository customers;
    private final DeviceRepository devices;
    private final PartRepository parts;
    private final WorkOrderRepository orders;
    private final OrderAssignmentRepository assignments;
    private final StatusHistoryRepository history;
    private final WorkLogRepository workLog;
    private final PartUsageRepository partUsages;
    private final DiagnosticReportRepository diagnostics;
    private final IssueRepository issues;
    private final PasswordEncoder passwordEncoder;

    private final OffsetDateTime now = OffsetDateTime.now();

    public DevDataSeeder(TechnicianRepository technicians, CustomerRepository customers, DeviceRepository devices,
                         PartRepository parts, WorkOrderRepository orders, OrderAssignmentRepository assignments,
                         StatusHistoryRepository history, WorkLogRepository workLog,
                         PartUsageRepository partUsages, DiagnosticReportRepository diagnostics,
                         IssueRepository issues, PasswordEncoder passwordEncoder) {
        this.technicians = technicians;
        this.customers = customers;
        this.devices = devices;
        this.parts = parts;
        this.orders = orders;
        this.assignments = assignments;
        this.history = history;
        this.workLog = workLog;
        this.partUsages = partUsages;
        this.diagnostics = diagnostics;
        this.issues = issues;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (technicians.count() > 0) {
            log.info("Seed skipped: data already present");
            return;
        }

        Technician admin = technician("Marta Zielinska", "admin@repairhub.local", "admin123",
                Specialization.HARDWARE_SERVICE, TechnicianRole.ADMIN);
        Technician piotr = technician("Piotr Kowalski", "piotr@repairhub.local", "tech123",
                Specialization.ELECTRONICS, TechnicianRole.TECHNICIAN);
        Technician kasia = technician("Katarzyna Wisniewska", "kasia@repairhub.local", "tech123",
                Specialization.SOFTWARE, TechnicianRole.TECHNICIAN);
        Technician tomek = technician("Tomasz Lewandowski", "tomek@repairhub.local", "tech123",
                Specialization.HARDWARE_SERVICE, TechnicianRole.TECHNICIAN);
        Technician ola = technician("Aleksandra Dabrowska", "ola@repairhub.local", "tech123",
                Specialization.ELECTRONICS, TechnicianRole.TECHNICIAN);

        List<Customer> c = List.of(
                customer("Jan Malinowski", "jan.malinowski@example.com", "+48 501 200 300", null),
                customer("Ewa Kaczmarek", "ewa.k@example.com", "+48 602 111 222", null),
                customer("Adam Wojcik", "adam.wojcik@example.com", "+48 700 800 900", "Wojcik Studio"),
                customer("Monika Szymanska", "monika@example.com", "+48 512 345 678", null),
                customer("Krzysztof Mazur", "k.mazur@example.com", "+48 690 456 123", "Mazur Logistics"),
                customer("Natalia Krawczyk", "natalia.k@example.com", "+48 530 909 808", null),
                customer("Pawel Zajac", "pawel.zajac@example.com", "+48 601 707 606", "MakerSpace Praga"),
                customer("Agnieszka Pawlak", "a.pawlak@example.com", "+48 511 222 333", null));

        List<Device> d = List.of(
                device(c.get(0), DeviceType.LAPTOP, "Dell", "Latitude 5420", "DL5420-88K1"),
                device(c.get(1), DeviceType.PHONE, "Samsung", "Galaxy S21", "R58R3-1120"),
                device(c.get(2), DeviceType.DESKTOP, "Custom", "Ryzen 7 workstation", "WS-0042"),
                device(c.get(3), DeviceType.CONSOLE, "Sony", "PlayStation 5", "CFI-1216A-01"),
                device(c.get(4), DeviceType.LAPTOP, "Lenovo", "ThinkPad T14 Gen 2", "PF3K9ZQ1"),
                device(c.get(4), DeviceType.PERIPHERAL, "HP", "LaserJet Pro M404", "PHBQ12345"),
                device(c.get(5), DeviceType.LAPTOP, "Apple", "MacBook Air M1", "C02FK1ZZQ6L4"),
                device(c.get(6), DeviceType.CUSTOM_ELECTRONICS, "Custom", "ESP32 greenhouse controller", "GH-01"),
                device(c.get(7), DeviceType.LAPTOP, "Asus", "VivoBook 15", "M1N0CV12345"),
                device(c.get(2), DeviceType.PERIPHERAL, "Logitech", "MX Master 3", "2104LZ0A1"),
                device(c.get(0), DeviceType.OTHER, "Dell", "130 W USB-C charger", "DA130PM170"),
                device(c.get(1), DeviceType.CONSOLE, "Nintendo", "Switch OLED", "XTW700123"));

        Map<String, Part> p = new java.util.HashMap<>();
        for (Part part : List.of(
                part("SSD-NVME-512", "NVMe SSD 512 GB", "Storage", 8, 3, "189.00"),
                part("SSD-SATA-1TB", "SATA SSD 1 TB", "Storage", 4, 2, "279.00"),
                part("RAM-DDR4-8", "DDR4 SO-DIMM 8 GB 3200", "Memory", 1, 4, "99.00"),
                part("PASTE-MX4", "Thermal paste MX-4 4 g", "Cooling", 12, 5, "29.00"),
                part("FAN-LAT5420", "CPU fan Dell Latitude 5420", "Cooling", 2, 1, "79.00"),
                part("BAT-T14G2", "Battery ThinkPad T14 Gen 2", "Power", 0, 2, "329.00"),
                part("CHG-USBC-65", "USB-C charger 65 W", "Power", 5, 2, "119.00"),
                part("CAP-ELEC-470", "Electrolytic capacitor 470 uF 25 V", "Electronics", 60, 20, "0.80"),
                part("MOSFET-IRLZ44N", "MOSFET IRLZ44N", "Electronics", 25, 10, "3.50"),
                part("ESP32-DEVKIT", "ESP32 DevKit V1", "Electronics", 6, 3, "32.00"),
                part("INA219-MOD", "INA219 current sensor module", "Electronics", 7, 3, "14.00"),
                part("HDMI-PS5", "HDMI port PS5 (replacement)", "Connectors", 3, 2, "35.00"))) {
            p.put(part.getSku(), parts.save(part));
        }

        // finished orders (for the repair-time report)
        WorkOrder o1 = order(c.get(0), d.get(0), WorkOrderKind.REPAIR, "Laptop overheats and shuts down",
                "Shuts down after 10 minutes of video calls. Fan is loud.", Priority.NORMAL, "250.00", 40, 5,
                WorkOrderStatus.CLOSED, "289.00", List.of(tomek), List.of("Lead technician"));
        log(o1, tomek, 45, "Disassembled, cleaned the heatsink, fan bearing worn out.");
        log(o1, tomek, 60, "Replaced the CPU fan and thermal paste. 30 min stress test: max 78 °C (was 99 °C).");
        use(o1, p.get("FAN-LAT5420"), 1);
        use(o1, p.get("PASTE-MX4"), 1);
        diag(o1, DiagnosticSource.PC_AGENT, DiagnosticResult.PASS, "All 7 checks passed. CPU temperature 61 °C idle.");

        WorkOrder o2 = order(c.get(3), d.get(3), WorkOrderKind.REPAIR, "No picture on TV",
                "Console turns on, no HDMI signal on two different TVs.", Priority.HIGH, "300.00", 35, 4,
                WorkOrderStatus.CLOSED, "320.00", List.of(piotr, ola), List.of("Microsoldering", "Testing"));
        log(o2, piotr, 120, "HDMI port pins 13-15 damaged. Replaced the port with hot air, checked continuity.");
        log(o2, ola, 30, "Tested 4K/120 Hz output on two TVs for 1 h, no dropouts.");
        use(o2, p.get("HDMI-PS5"), 1);

        WorkOrder o3 = order(c.get(4), d.get(5), WorkOrderKind.DIAGNOSTICS, "Printer paper jam every page",
                "Jams on every page since last week.", Priority.LOW, "80.00", 30, 7,
                WorkOrderStatus.CLOSED, "80.00", List.of(tomek), List.of("Lead technician"));
        log(o3, tomek, 40, "Torn piece of paper behind the fuser. Removed, cleaned the rollers.");

        WorkOrder o4 = order(c.get(7), d.get(8), WorkOrderKind.SOFTWARE, "Windows does not start",
                "Blue screen INACCESSIBLE_BOOT_DEVICE after an update.", Priority.NORMAL, "150.00", 25, 3,
                WorkOrderStatus.CLOSED, "349.00", List.of(kasia), List.of("Lead technician"));
        log(o4, kasia, 50, "SSD has 312 reallocated sectors. Cloned the data to a new SSD.");
        log(o4, kasia, 40, "Repaired the boot record, installed drivers, checked updates.");
        use(o4, p.get("SSD-NVME-512"), 1);
        diag(o4, DiagnosticSource.PC_AGENT, DiagnosticResult.PASS, "Disk C: 41 % used, RAM 38 %, all checks PASS.");

        // in progress
        WorkOrder o5 = order(c.get(4), d.get(4), WorkOrderKind.REPAIR, "Battery drains in 40 minutes",
                "Battery 100 % to 0 % in about 40 minutes. Laptop is 3 years old.", Priority.NORMAL, "380.00", 9,
                -2, WorkOrderStatus.WAITING_FOR_PARTS, null, List.of(tomek), List.of("Lead technician"));
        log(o5, tomek, 20, "Battery wear 71 % (design 52.5 Wh, full charge 15.2 Wh). Replacement needed.");
        diag(o5, DiagnosticSource.PC_AGENT, DiagnosticResult.FAIL,
                "Battery health 29 % — FAIL. Other 6 checks PASS.");
        issue(o5, tomek, "Battery BAT-T14G2 out of stock, supplier ships in 5 days.",
                "Order from the second supplier (2 days, +40 PLN) and ask the customer to accept the price.", false);

        WorkOrder o6 = order(c.get(6), d.get(7), WorkOrderKind.CUSTOM_BUILD, "Greenhouse controller v2",
                "Add soil moisture sensors, a 12 V pump driver and Wi-Fi reports to the existing ESP32 board.",
                Priority.NORMAL, "900.00", 14, 10, WorkOrderStatus.IN_PROGRESS, null,
                List.of(piotr, kasia, ola), List.of("Hardware design", "Firmware", "Assembly and tests"));
        log(o6, piotr, 180, "Schematic for the pump driver: IRLZ44N low-side switch, flyback diode, 10 k gate pull-down.");
        log(o6, kasia, 150, "Firmware: sensor reading every 60 s, MQTT reports, OTA update.");
        log(o6, ola, 90, "Soldered the driver board, measured 0.08 V drop on the MOSFET at 1.2 A.");
        use(o6, p.get("MOSFET-IRLZ44N"), 2);
        use(o6, p.get("CAP-ELEC-470"), 2);
        use(o6, p.get("ESP32-DEVKIT"), 1);
        issue(o6, kasia, "Wi-Fi drops when the pump starts (voltage dip on 3.3 V).",
                "Add a 470 uF capacitor near the ESP32 and a separate 3.3 V regulator.", true);

        WorkOrder o7 = order(c.get(0), d.get(10), WorkOrderKind.DIAGNOSTICS, "Charger gets hot, laptop not charging",
                "Charger 130 W makes a buzzing sound, laptop shows 'plugged in, not charging'.", Priority.HIGH,
                "60.00", 3, 2, WorkOrderStatus.TESTING, null, List.of(ola), List.of("Bench tests"));
        log(o7, ola, 35, "Opened the case, two bulging output capacitors. Replaced, now running the bench test.");
        use(o7, p.get("CAP-ELEC-470"), 2);
        diag(o7, DiagnosticSource.TEST_BENCH, DiagnosticResult.WARN,
                "Voltage 19.6 V OK, ripple 180 mV (limit 200 mV) — WARN, close to the limit.");

        WorkOrder o8 = order(c.get(2), d.get(2), WorkOrderKind.REPAIR, "Random restarts under load",
                "Workstation restarts while rendering. Started a month ago.", Priority.URGENT, "200.00", 6, -1,
                WorkOrderStatus.DIAGNOSING, null, List.of(tomek, kasia), List.of("Hardware", "Software logs"));
        diag(o8, DiagnosticSource.PC_AGENT, DiagnosticResult.WARN,
                "RAM use 93 % during render — WARN. Event log: Kernel-Power 41 three times.");

        WorkOrder o9 = order(c.get(5), d.get(6), WorkOrderKind.SOFTWARE, "Data recovery after accidental delete",
                "Deleted a folder with photos, emptied the trash.", Priority.HIGH, "400.00", 4, 3,
                WorkOrderStatus.WAITING_FOR_APPROVAL, null, List.of(kasia), List.of("Lead technician"));
        log(o9, kasia, 30, "APFS snapshot from 2 days ago found. Estimated 80 % of the files recoverable.");

        WorkOrder o10 = order(c.get(1), d.get(1), WorkOrderKind.REPAIR, "Cracked screen",
                "Screen cracked after a fall, touch works only at the bottom.", Priority.NORMAL, "650.00", 2, 5,
                WorkOrderStatus.NEW, null, List.of(), List.of());

        WorkOrder o11 = order(c.get(2), d.get(9), WorkOrderKind.REPAIR, "Mouse double clicks",
                "Left button registers double clicks.", Priority.LOW, "50.00", 1, 7,
                WorkOrderStatus.NEW, null, List.of(), List.of());

        WorkOrder o12 = order(c.get(1), d.get(11), WorkOrderKind.REPAIR, "Joy-Con drift",
                "Left Joy-Con drifts up.", Priority.LOW, "90.00", 12, 1,
                WorkOrderStatus.CANCELLED, null, List.of(tomek), List.of("Lead technician"));

        WorkOrder o13 = order(c.get(6), null, WorkOrderKind.CUSTOM_BUILD, "Battery tester for 18650 cells",
                "Bench device that measures capacity of 4 cells at once and sends results over USB.",
                Priority.NORMAL, "1200.00", 20, 15, WorkOrderStatus.IN_PROGRESS, null,
                List.of(ola, piotr), List.of("Hardware design", "Firmware"));
        log(o13, ola, 120, "Picked INA219 per channel, 4 ohm 10 W load resistors, MOSFET switches.");
        use(o13, p.get("INA219-MOD"), 4);

        WorkOrder o14 = order(c.get(5), d.get(6), WorkOrderKind.REPAIR, "Keyboard keys not working",
                "Keys E, R and T do not respond after a coffee spill.", Priority.NORMAL, "450.00", 8, 4,
                WorkOrderStatus.READY_FOR_PICKUP, "420.00", List.of(tomek), List.of("Lead technician"));
        log(o14, tomek, 90, "Cleaned the corrosion, top case replacement not needed. All keys tested.");

        log.info("Seeded {} technicians, {} customers, {} devices, {} parts, {} orders",
                technicians.count(), customers.count(), devices.count(), parts.count(), orders.count());
        log.info("Log in as admin@repairhub.local / admin123 (dev only)");
    }

    // ---- builders ----------------------------------------------------------------------------

    private Technician technician(String name, String email, String password, Specialization spec,
                                  TechnicianRole role) {
        Technician t = new Technician();
        t.setFullName(name);
        t.setEmail(email);
        t.setPasswordHash(passwordEncoder.encode(password));
        t.setSpecialization(spec);
        t.setRole(role);
        return technicians.save(t);
    }

    private Customer customer(String name, String email, String phone, String company) {
        Customer c = new Customer();
        c.setFullName(name);
        c.setEmail(email);
        c.setPhone(phone);
        c.setCompanyName(company);
        c.setCreatedAt(now.minusDays(60));
        return customers.save(c);
    }

    private Device device(Customer owner, DeviceType type, String brand, String model, String serial) {
        Device d = new Device();
        d.setCustomer(owner);
        d.setType(type);
        d.setBrand(brand);
        d.setModel(model);
        d.setSerialNumber(serial);
        return devices.save(d);
    }

    private static Part part(String sku, String name, String category, int stock, int min, String price) {
        Part p = new Part();
        p.setSku(sku);
        p.setName(name);
        p.setCategory(category);
        p.setStockQuantity(stock);
        p.setMinimumQuantity(min);
        p.setUnitPrice(new BigDecimal(price));
        return p;
    }

    private int sequence = 0;

    private WorkOrder order(Customer customer, Device device, WorkOrderKind kind, String title, String problem,
                            Priority priority, String estimate, int daysAgo, int dueInDays,
                            WorkOrderStatus target, String finalCost, List<Technician> team, List<String> roles) {
        OffsetDateTime created = now.minusDays(daysAgo).withHour(9).withMinute(30);
        WorkOrder o = new WorkOrder();
        o.setNumber("WO-" + Year.now().getValue() + "-" + String.format("%04d", ++sequence));
        o.setCustomer(customer);
        o.setDevice(device);
        o.setKind(kind);
        o.setTitle(title);
        o.setProblemDescription(problem);
        o.setPriority(priority);
        o.setEstimatedCost(new BigDecimal(estimate));
        o.setFinalCost(finalCost == null ? null : new BigDecimal(finalCost));
        o.setCreatedAt(created);
        o.setDueDate(LocalDate.now().plusDays(dueInDays - (target.isFinished() ? daysAgo : 0)));
        o.setStatus(target);
        orders.save(o);

        List<WorkOrderStatus> path = pathTo(target);
        Duration step = Duration.ofDays(Math.max(1, daysAgo)).dividedBy(path.size() + 1);
        OffsetDateTime at = created;
        WorkOrderStatus from = null;
        for (WorkOrderStatus to : path) {
            StatusHistoryEntry h = new StatusHistoryEntry();
            h.setOrder(o);
            h.setFromStatus(from);
            h.setToStatus(to);
            h.setChangedBy(from == null ? null : (team.isEmpty() ? null : team.get(0)));
            h.setComment(from == null ? "Order created" : null);
            h.setChangedAt(at);
            history.save(h);
            from = to;
            at = at.plus(step);
        }
        if (target.isFinished()) {
            o.setClosedAt(at.minus(step));
        }
        for (int i = 0; i < team.size(); i++) {
            OrderAssignment a = new OrderAssignment();
            a.setId(new OrderAssignment.Key(o.getId(), team.get(i).getId()));
            a.setOrder(o);
            a.setTechnician(team.get(i));
            a.setRoleInOrder(roles.get(i));
            a.setAssignedAt(created.plusHours(1));
            assignments.save(a);
        }
        return o;
    }

    private static List<WorkOrderStatus> pathTo(WorkOrderStatus target) {
        List<WorkOrderStatus> main = List.of(WorkOrderStatus.NEW, WorkOrderStatus.DIAGNOSING,
                WorkOrderStatus.WAITING_FOR_APPROVAL, WorkOrderStatus.IN_PROGRESS, WorkOrderStatus.TESTING,
                WorkOrderStatus.READY_FOR_PICKUP, WorkOrderStatus.CLOSED);
        List<WorkOrderStatus> path = new ArrayList<>();
        switch (target) {
            case WAITING_FOR_PARTS -> {
                path.addAll(main.subList(0, 4));
                path.add(WorkOrderStatus.WAITING_FOR_PARTS);
            }
            case CANCELLED -> {
                path.addAll(main.subList(0, 3));
                path.add(WorkOrderStatus.CANCELLED);
            }
            default -> path.addAll(main.subList(0, main.indexOf(target) + 1));
        }
        return path;
    }

    private void log(WorkOrder order, Technician technician, int minutes, String text) {
        WorkLogEntry e = new WorkLogEntry();
        e.setOrder(order);
        e.setTechnician(technician);
        e.setMinutesSpent(minutes);
        e.setDescription(text);
        long spread = 2L + workLog.count() % 5 * 7;
        // work on open orders happened in the last days, so the dashboard's "this month" has data
        e.setCreatedAt(order.getStatus().isFinished() ? order.getCreatedAt().plusHours(spread)
                : now.minusHours(spread));
        workLog.save(e);
    }

    private void use(WorkOrder order, Part part, int quantity) {
        part.setStockQuantity(Math.max(0, part.getStockQuantity() - quantity));
        PartUsage u = new PartUsage();
        u.setOrder(order);
        u.setPart(part);
        u.setQuantity(quantity);
        u.setUsedAt(order.getCreatedAt().plusDays(1));
        partUsages.save(u);
    }

    private void diag(WorkOrder order, DiagnosticSource source, DiagnosticResult result, String summary) {
        DiagnosticReport r = new DiagnosticReport();
        r.setOrder(order);
        r.setSource(source);
        r.setOverallResult(result);
        r.setSummary(summary);
        r.setPayload(Map.of("seed", true, "note", "Sample report created by the dev seed"));
        r.setCreatedAt(order.getCreatedAt().plusHours(3));
        diagnostics.save(r);
    }

    private void issue(WorkOrder order, Technician by, String text, String proposal, boolean resolved) {
        Issue i = new Issue();
        i.setOrder(order);
        i.setReportedBy(by);
        i.setDescription(text);
        i.setProposedSolution(proposal);
        i.setCreatedAt(order.getCreatedAt().plusDays(1));
        if (resolved) {
            i.setStatus(IssueStatus.RESOLVED);
            i.setResolutionNote("Done as proposed, tested for 24 h without drops.");
            i.setResolvedAt(order.getCreatedAt().plusDays(3));
        }
        issues.save(i);
    }
}
