package com.revanth.insurance.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.envers.Audited;

@Entity
@Table(name = "policy_types")
@Audited
@Getter
@Setter
@NoArgsConstructor
public class PolicyType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** MOTOR or HEALTH */
    @Column(nullable = false, unique = true, length = 30)
    private String name;

    private String description;

    public PolicyType(String name, String description) {
        this.name = name;
        this.description = description;
    }
}
