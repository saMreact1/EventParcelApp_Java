package com.samreact.eventparcel.domain.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "event_packages")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EventPackage extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id", nullable = false)
    private EventGroup group;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 2000)
    private String description;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(nullable = false)
    private BigDecimal price;

    @Builder.Default
    private Integer quantity = 0;

    @Column(name = "delivery_type", nullable = false, length = 30)
    @Builder.Default
    private String deliveryType = "PLATFORM";

    @Column(name = "package_size", length = 50)
    private String packageSize;
}
