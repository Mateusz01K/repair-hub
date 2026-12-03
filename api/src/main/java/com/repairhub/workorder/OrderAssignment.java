package com.repairhub.workorder;

import com.repairhub.technician.Technician;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.OffsetDateTime;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A technician picked for a given order, with the role they play in it. */
@Entity
@Table(name = "order_assignments")
@Getter
@Setter
public class OrderAssignment {

    @EmbeddedId
    private Key id = new Key();

    @MapsId("orderId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private WorkOrder order;

    @MapsId("technicianId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "technician_id")
    private Technician technician;

    @Column(nullable = false)
    private String roleInOrder;

    @Column(nullable = false)
    private OffsetDateTime assignedAt = OffsetDateTime.now();

    @Embeddable
    @Getter
    @Setter
    @NoArgsConstructor
    @EqualsAndHashCode
    public static class Key implements Serializable {
        private Long orderId;
        private Long technicianId;

        public Key(Long orderId, Long technicianId) {
            this.orderId = orderId;
            this.technicianId = technicianId;
        }
    }
}
