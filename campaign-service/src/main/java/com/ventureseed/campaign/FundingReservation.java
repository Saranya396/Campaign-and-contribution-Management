package com.ventureseed.campaign;
import jakarta.persistence.*; import java.math.BigDecimal; import java.time.Instant;
@Entity @Table(name="funding_reservations") public class FundingReservation {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
 @Column(nullable=false) Long campaignId; @Column(nullable=false,unique=true) Long contributionId;
 @Column(nullable=false,precision=14,scale=2) BigDecimal amount; @Column(nullable=false) String status="RESERVED";
 @Column(nullable=false) Instant expiresAt=Instant.now().plusSeconds(900);
 protected FundingReservation(){} public FundingReservation(Long contribution,Long campaign,BigDecimal amount){contributionId=contribution;campaignId=campaign;this.amount=amount;}
}
