package com.repairhub.device;

import com.repairhub.customer.Customer;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "devices")
@Getter
@Setter
public class Device {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @Enumerated(EnumType.STRING)
    private DeviceType type;

    private String brand;
    private String model;
    private String serialNumber;
    private String notes;

    /** Short label used in lists and reports, e.g. "Dell Latitude 5420". */
    public String label() {
        String text = ((brand == null ? "" : brand) + " " + (model == null ? "" : model)).trim();
        return text.isEmpty() ? type.name() : text;
    }
}
