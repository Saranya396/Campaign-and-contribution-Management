package com.ventureseed.contribution;
import jakarta.persistence.*; import java.math.BigDecimal; import java.time.Instant;
@Entity @Table(name="contributions") public class Contribution {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
 @Column(nullable=false) Long userId; @Column(nullable=false) Long campaignId;
 @Column(nullable=false,precision=14,scale=2) BigDecimal amount; @Column(nullable=false) String status="PENDING";
 Long paymentId; Instant createdAt=Instant.now(); Instant updatedAt=Instant.now();
 protected Contribution(){} public Contribution(Long u,Long c,BigDecimal a){userId=u;campaignId=c;amount=a;}
}
