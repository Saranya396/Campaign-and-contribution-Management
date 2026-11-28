package com.ventureseed.campaign;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
import java.math.BigDecimal;
import java.time.Instant;

@Service
public class CampaignService {
	private final CampaignRepository repo;
	private final FundingReservationRepository reservations;

	public CampaignService(CampaignRepository r, FundingReservationRepository fr) {
		repo = r;
		reservations = fr;
	}

	public List<CampaignDtos.View> list(String status) {
		List<Campaign> rows = status.equals("ALL") ? repo.findAllByOrderByCreatedAtDesc()
				: repo.findByStatusOrderByCreatedAtDesc(status);
		return rows.stream().map(this::view).toList();
	}

	public CampaignDtos.View get(Long id) {
		return view(find(id));
	}

	public CampaignDtos.View create(CampaignDtos.Upsert in, Long owner) {
		return view(repo.save(new Campaign(in.title(), in.description(), in.benefit(), in.targetAmount(), owner)));
	}

	@Transactional
	public CampaignDtos.View update(Long id, CampaignDtos.Upsert in, Long user, boolean admin) {
		Campaign c = find(id);
		owner(c, user, admin);
		if (!c.status.equals("ONGOING"))
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Only ongoing campaigns can be updated");
		BigDecimal reserved = reservations.findByCampaignIdAndStatus(id, "RESERVED").stream().map(x -> x.amount)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		if (in.targetAmount().compareTo(c.collectedAmount.add(reserved)) < 0)
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Target cannot be below collected plus reserved amounts");
		c.update(in.title(), in.description(), in.benefit(), in.targetAmount());
		return view(repo.save(c));
	}

	@Transactional
	public void delete(Long id, Long user, boolean admin) {
		Campaign c = find(id);
		owner(c, user, admin);
		if (!c.status.equals("DELETED")) {
			c.status = "DELETED";
			c.updatedAt = Instant.now();
			repo.save(c);
		}
	}

	@Transactional
	public void reserve(Long id, CampaignDtos.Reservation req) {
		Campaign c = repo.lockById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found"));
		if (!c.status.equals("ONGOING"))
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Campaign is not ongoing");
		BigDecimal reserved = reservations.findByCampaignIdAndStatus(id, "RESERVED").stream().map(x -> x.amount)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		if (c.collectedAmount.add(reserved).add(req.amount()).compareTo(c.targetAmount) > 0)
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Contribution exceeds remaining campaign target");
		reservations.save(new FundingReservation(req.contributionId(), id, req.amount()));
	}

	@Transactional
	public void finalizeReservation(Long contribution, boolean success) {
		FundingReservation x = reservations.findByContributionId(contribution)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation not found"));
		if (!x.status.equals("RESERVED"))
			return;
		Campaign c = repo.lockById(x.campaignId).orElseThrow();
		if (success) {
			x.status = "CONFIRMED";
			c.collectedAmount = c.collectedAmount.add(x.amount);
			if (c.collectedAmount.compareTo(c.targetAmount) >= 0)
				c.status = "COMPLETED";
			c.updatedAt = Instant.now();
			repo.save(c);
		} else
			x.status = "RELEASED";
		reservations.save(x);
	}

	private Campaign find(Long id) {
		return repo.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Campaign not found"));
	}

	private void owner(Campaign c, Long u, boolean admin) {
		if (!admin && !c.creatorUserId.equals(u))
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only campaign owner or admin may do this");
	}

	private CampaignDtos.View view(Campaign c) {
		return new CampaignDtos.View(c.id, c.title, c.description, c.benefit, c.targetAmount, c.collectedAmount,
				c.status, c.creatorUserId, c.createdAt);
	}
}
