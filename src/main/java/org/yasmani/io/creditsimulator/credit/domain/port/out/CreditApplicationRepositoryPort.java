package org.yasmani.io.creditsimulator.credit.domain.port.out;

import org.yasmani.io.creditsimulator.credit.domain.model.CreditApplication;

public interface CreditApplicationRepositoryPort {
  CreditApplication register(CreditApplication value);
}
