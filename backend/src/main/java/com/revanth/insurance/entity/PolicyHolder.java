package com.revanth.insurance.entity;

import java.time.LocalDate;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.envers.Audited;

@Entity
@Table(name = "policy_holders")
@Audited
@Getter
@Setter
@NoArgsConstructor
public class PolicyHolder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    /** Sensitive - always masked in API responses and logs. */
    @Column(unique = true, length = 20)
    private String nationalId;

    /** Sensitive - always masked in API responses and logs. */
    @Column(nullable = false, length = 15)
    private String phone;

    private String address;

    private LocalDate dateOfBirth;
}
