package org.yasmani.io.creditsimulator.credit.application.usecase;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.yasmani.io.creditsimulator.account.domain.model.Account;
import org.yasmani.io.creditsimulator.account.domain.model.AccountTransaction;
import org.yasmani.io.creditsimulator.account.domain.port.out.*;
import org.yasmani.io.creditsimulator.credit.domain.model.*;
import org.yasmani.io.creditsimulator.credit.domain.port.out.*;
import org.yasmani.io.creditsimulator.customer.domain.port.CustomerRepositoryPort;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Service
public class DesembolsarCreditoUseCase {
  private final CustomerRepositoryPort customers;
  private final CreditOfferRepositoryPort offers;
  private final CreditOfferSelectionRepositoryPort selections;
  private final AccountRepositoryPort accounts;
  private final CreditApplicationRepositoryPort applications;
  private final DisbursementRepositoryPort disbursements;
  private final AccountTransactionRepositoryPort transactions;

  public DesembolsarCreditoUseCase(CustomerRepositoryPort customers,
      CreditOfferRepositoryPort offers, CreditOfferSelectionRepositoryPort selections,
      AccountRepositoryPort accounts, CreditApplicationRepositoryPort applications,
      DisbursementRepositoryPort disbursements, AccountTransactionRepositoryPort transactions) {
    this.customers = customers;
    this.offers = offers;
    this.selections = selections;
    this.accounts = accounts;
    this.applications = applications;
    this.disbursements = disbursements;
    this.transactions = transactions;
  }

  @Transactional(transactionManager = "creditTransactionManager")
  public Result execute(UUID customerId, UUID destinationAccountId, boolean termsAccepted) {
    if (customerId == null || destinationAccountId == null || !termsAccepted) {
      throw new SolicitudInvalidaException();
    }
    var selection = selections.findByCustomerIdForUpdate(customerId)
        .orElseThrow(RecursoNoDisponibleException::new);
    if (!"SELECTED".equals(selection.status())) throw new ConflictoException();
    var now = OffsetDateTime.now(ZoneOffset.UTC);
    var offer = offers.findActiveByCustomerId(customerId, now).stream()
        .filter(o -> o.id().equals(selection.offerId()))
        .findFirst().orElseThrow(RecursoNoDisponibleException::new);
    var account = accounts.findById(destinationAccountId)
        .filter(a -> customerId.equals(a.customerId()) && "ACTIVE".equals(a.status())
            && offer.currency().equals(a.currency()))
        .orElseThrow(RecursoNoDisponibleException::new);
    var customer = customers.findById(customerId).orElseThrow(RecursoNoDisponibleException::new);
    var risk = customer.riskStatus();
    if (!"R".equals(risk) && !"N".equals(risk)) throw new IllegalStateException("Riesgo desconocido");
    boolean cancelled = "R".equals(risk);
    var application = applications.register(new CreditApplication(UUID.randomUUID(), customerId,
        offer.id(), account.id(), true, now, cancelled ? "CANCELLED" : "DISBURSED", now));
    if (cancelled) return new Result(application.id(), null, "CANCELLED");
    var disbursement = disbursements.register(new Disbursement(UUID.randomUUID(), application.id(),
        account.id(), offer.amount(), now));
    accounts.save(new Account(account.id(), account.customerId(), account.accountNumber(),
        account.currency(), account.balance().add(offer.amount()), account.status(), account.version()));
    transactions.register(new AccountTransaction(UUID.randomUUID(), account.id(), disbursement.id(),
        offer.amount(), "CREDIT", now));
    selections.save(new CreditOfferSelection(selection.id(), selection.customerId(), selection.offerId(),
        selection.selectedAt(), "DISBURSED"));
    return new Result(application.id(), disbursement.id(), "DISBURSED");
  }

  public record Result(UUID applicationId, UUID disbursementId, String status) {}
  public static class SolicitudInvalidaException extends RuntimeException {}
  public static class RecursoNoDisponibleException extends RuntimeException {}
  public static class ConflictoException extends RuntimeException {}
}
