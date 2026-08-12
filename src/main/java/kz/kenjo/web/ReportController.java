package kz.kenjo.web;

import java.time.Instant;
import kz.kenjo.web.dto.Views;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/clubs/{clubId}/reports")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class ReportController {

  private final ViewQueries views;

  @GetMapping("/revenue")
  public Views.RevenueView revenue(
      @PathVariable Long clubId,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
    return views.revenue(clubId, from, to);
  }

  @GetMapping("/occupancy")
  public Views.OccupancyView occupancy(@PathVariable Long clubId) {
    return views.occupancy(clubId);
  }
}
