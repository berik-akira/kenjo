package kz.kenjo.web;

import jakarta.validation.Valid;
import java.util.List;
import kz.kenjo.service.TariffService;
import kz.kenjo.web.dto.Requests;
import kz.kenjo.web.dto.Views;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class TariffController {

  private final TariffService tariffs;
  private final ViewQueries views;

  @PostMapping("/api/clubs/{clubId}/tariffs")
  @ResponseStatus(HttpStatus.CREATED)
  @PreAuthorize("hasRole('ADMIN')")
  public Views.TariffView create(
      @PathVariable Long clubId, @Valid @RequestBody Requests.CreateTariff request) {
    return Views.TariffView.of(
        tariffs.create(
            clubId,
            request.name(),
            request.type(),
            request.zone(),
            request.priceMinorPerHour(),
            request.packageMinutes(),
            request.packagePriceMinor(),
            request.activeFrom(),
            request.activeTo()));
  }

  @GetMapping("/api/clubs/{clubId}/tariffs")
  public List<Views.TariffView> list(@PathVariable Long clubId) {
    return views.tariffs(clubId);
  }

  /** Не удаляет, а деактивирует: на тариф ссылаются прошедшие сессии. */
  @DeleteMapping("/api/tariffs/{tariffId}")
  @PreAuthorize("hasRole('ADMIN')")
  public Views.TariffView deactivate(@PathVariable Long tariffId) {
    return Views.TariffView.of(tariffs.deactivate(tariffId));
  }
}
